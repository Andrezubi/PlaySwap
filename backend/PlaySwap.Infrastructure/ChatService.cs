using System.Data;
using Microsoft.EntityFrameworkCore;
using PlaySwap.Application;
using PlaySwap.Domain;

namespace PlaySwap.Infrastructure;

public sealed class ChatService(SwapDb db, IPushDelivery? push = null) : IChatService
{
    private IQueryable<Conversation> Visible(uint actor) => db.Set<Conversation>().AsNoTracking()
        .Where(c => c.Participant1UserId == actor || c.Participant2UserId == actor);

    private IQueryable<ConversationDto> Summaries(uint actor) =>
        from c in Visible(actor)
        join u in db.Set<User>() on (c.Participant1UserId == actor ? c.Participant2UserId : c.Participant1UserId) equals u.Id
        select new ConversationDto { Id = c.Id, CounterpartId = u.Id, CounterpartName = u.Name + " " + u.Lastname,
            ExchangeId = c.ExchangeId,
            LastMessage = db.Set<Message>().Where(m => m.ConversationId == c.Id)
                .OrderByDescending(m => m.Id).Select(m => m.Content).FirstOrDefault(),
            LastMessageIsMine = db.Set<Message>().Where(m => m.ConversationId == c.Id)
                .OrderByDescending(m => m.Id).Select(m => (uint?)m.SenderUserId).FirstOrDefault() == actor,
            UnreadCount = db.Set<Message>().Count(m => m.ConversationId == c.Id && m.SenderUserId != actor && !m.IsRead) };

    private async Task<Conversation> Require(uint actor, uint id) =>
        await Visible(actor).SingleOrDefaultAsync(c => c.Id == id)
        ?? throw new RuleException(404, "Conversation not found.");

    public async Task<Page<ConversationDto>> List(uint actor, int page, int size, uint? exchangeId)
    {
        if (page < 1 || size is < 1 or > 50 || (long)(page - 1) * size > int.MaxValue || exchangeId == 0)
            throw new RuleException(400, "Invalid pagination.");
        var query = Summaries(actor);
        if (exchangeId.HasValue) query = query.Where(c => c.ExchangeId == exchangeId);
        var rows = await query.OrderByDescending(c => c.Id).Skip((page - 1) * size).Take(size).ToArrayAsync();
        await AddTitles(rows, actor);
        return new(rows, page, size, await query.CountAsync());
    }

    private async Task AddTitles(ConversationDto[] rows, uint actor)
    {
        var ids = rows.Where(c => c.ExchangeId.HasValue).Select(c => c.ExchangeId!.Value).ToArray();
        if (ids.Length == 0) return;
        var titles = await (from i in db.Set<ExchangeItems>()
                            join c in db.Set<GameCopy>() on i.GameCopyId equals c.Id
                            join g in db.Set<Game>() on c.GameId equals g.Id
                            where ids.Contains(i.ExchangeId)
                            orderby i.Id
                            select new { i.ExchangeId, i.OfferedByUserId, g.Name }).ToListAsync();
        var grouped = titles.ToLookup(t => t.ExchangeId);
        for (int i = 0; i < rows.Length; i++)
        {
            var row = rows[i];
            if (row.ExchangeId is not uint exchange) continue;
            rows[i] = row with {
                MyTitles = grouped[exchange].Where(t => t.OfferedByUserId == actor).Select(t => t.Name).ToArray(),
                OtherTitles = grouped[exchange].Where(t => t.OfferedByUserId == row.CounterpartId).Select(t => t.Name).ToArray()
            };
        }
    }

    public async Task<ConversationDto> Get(uint actor, uint id)
    {
        var rows = await Summaries(actor).Where(c => c.Id == id).ToArrayAsync();
        await AddTitles(rows, actor);
        return rows.SingleOrDefault() ?? throw new RuleException(404, "Conversation not found.");
    }

    public async Task<ConversationDto> Direct(uint actor, uint peer)
    {
        ChatRules.RequirePair(actor, peer);
        await using var transaction = await db.Database.BeginTransactionAsync(IsolationLevel.ReadCommitted);
        // Serialize pair creation across all API instances, including reversed requests.
        foreach (var userId in new[] { actor, peer }.Order())
        {
            var rows = await db.Set<User>().FromSqlInterpolated(
                $"SELECT * FROM `User` WHERE Id = {userId} FOR UPDATE").AsNoTracking().ToListAsync();
            if (rows.SingleOrDefault() is not { IsActive: true }) throw new RuleException(404, "Participant not found.");
        }
        var low = Math.Min(actor, peer);
        var high = Math.Max(actor, peer);
        var existing = await db.Set<Conversation>().AsNoTracking().Where(c => c.ExchangeId == null &&
            ((c.Participant1UserId == low && c.Participant2UserId == high) ||
             (c.Participant1UserId == high && c.Participant2UserId == low))).OrderBy(c => c.Id).FirstOrDefaultAsync();
        if (existing == null)
        {
            existing = new Conversation { Participant1UserId = low, Participant2UserId = high, CreatedAt = DateTime.UtcNow };
            db.Add(existing);
            await db.SaveChangesAsync();
        }
        await transaction.CommitAsync();
        return await Get(actor, existing.Id);
    }

    public async Task<MessagePage> Messages(uint actor, uint id, uint? before, int limit)
    {
        await Require(actor, id);
        if (limit is < 1 or > 50 || before == 0) throw new RuleException(400, "Invalid cursor or limit.");
        var query = db.Set<Message>().AsNoTracking().Where(m => m.ConversationId == id);
        if (before.HasValue) query = query.Where(m => m.Id < before.Value);
        var rows = await query.OrderByDescending(m => m.Id).Take(limit + 1).ToListAsync();
        return new(rows.Take(limit).Select(m => Dto(m, actor)).ToArray(), rows.Count > limit);
    }

    private async Task<Conversation> LockConversation(uint actor, uint id)
    {
        var rows = await db.Set<Conversation>().FromSqlInterpolated(
            $"SELECT * FROM Conversation WHERE Id = {id} AND (Participant1UserId = {actor} OR Participant2UserId = {actor}) FOR UPDATE")
            .AsNoTracking().ToListAsync();
        return rows.SingleOrDefault() ?? throw new RuleException(404, "Conversation not found.");
    }

    public async Task<MessageDto> Send(uint actor, uint id, string content)
    {
        await using var transaction = await db.Database.BeginTransactionAsync(IsolationLevel.ReadCommitted);
        var conversation = await LockConversation(actor, id);
        var message = new Message { ConversationId = id, SenderUserId = actor,
            Content = ChatRules.Content(content), SentAt = DateTime.UtcNow };
        var peer = conversation.Participant1UserId == actor ? conversation.Participant2UserId : conversation.Participant1UserId;
        db.Add(message);
        db.Add(new Notification { UserId = peer, Type = "NewMessage", ReferenceId = id,
            Title = "PlaySwap", Message = "NewMessage", CreatedAt = DateTime.UtcNow });
        await db.SaveChangesAsync();
        await transaction.CommitAsync();
        if (push is not null) await push.Notify(peer, "NewMessage");
        return Dto(message, actor);
    }

    public async Task Read(uint actor, uint id, uint through)
    {
        await using var transaction = await db.Database.BeginTransactionAsync(IsolationLevel.ReadCommitted);
        await LockConversation(actor, id);
        if (through == 0) throw new RuleException(400, "A message cursor is required.");
        if (!await db.Set<Message>().AnyAsync(m => m.Id == through && m.ConversationId == id))
            throw new RuleException(404, "Message not found.");
        await db.Database.ExecuteSqlInterpolatedAsync($"UPDATE Message SET IsRead = TRUE WHERE ConversationId = {id} AND SenderUserId <> {actor} AND Id <= {through} AND IsRead = FALSE");
        // A concurrent arrival always retains an unread message and its notification.
        await db.Database.ExecuteSqlInterpolatedAsync($"UPDATE Notification SET IsRead = TRUE WHERE UserId = {actor} AND Type = 'NewMessage' AND ReferenceId = {id} AND NOT EXISTS (SELECT 1 FROM Message WHERE ConversationId = {id} AND SenderUserId <> {actor} AND IsRead = FALSE)");
        await transaction.CommitAsync();
    }

    private static MessageDto Dto(Message m, uint actor) => new(m.Id, m.ConversationId, m.SenderUserId,
        m.Content, DateTime.SpecifyKind(m.SentAt, DateTimeKind.Utc), m.IsRead, m.SenderUserId == actor);
}
