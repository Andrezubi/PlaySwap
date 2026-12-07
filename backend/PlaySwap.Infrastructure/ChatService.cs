using System.Data;
using Microsoft.EntityFrameworkCore;
using PlaySwap.Application;
using PlaySwap.Domain;

namespace PlaySwap.Infrastructure;

public sealed class ChatService(SwapDb db, IPushDelivery? push = null) : IChatService
{
    private IQueryable<Conversation> Visible(uint actor) => db.Set<Conversation>().AsNoTracking()
        .Where(c => c.Participant1UserId == actor || c.Participant2UserId == actor);

    private IQueryable<ConversationDto> Summaries(uint actor)
    {
        var visible = Visible(actor);
        var pairs = from c in visible
                    group c by (c.Participant1UserId == actor ? c.Participant2UserId : c.Participant1UserId) into pair
                    select new { Peer = pair.Key, Id = pair.Min(c => c.Id) };
        var messages = from m in db.Set<Message>()
                       join c in visible on m.ConversationId equals c.Id
                       select new { Message = m, Peer = c.Participant1UserId == actor ? c.Participant2UserId : c.Participant1UserId };
        return from p in pairs
               join u in db.Set<User>() on p.Peer equals u.Id
               select new ConversationDto {
                   Id = p.Id, CounterpartId = u.Id, CounterpartName = u.Name + " " + u.Lastname,
                   ExchangeId = db.Set<Exchange>().Where(e => (e.ProposerUserId == actor && e.ReceiverUserId == u.Id)
                       || (e.ProposerUserId == u.Id && e.ReceiverUserId == actor)).Max(e => (uint?)e.Id),
                   LastMessage = messages.Where(m => m.Peer == u.Id).OrderByDescending(m => m.Message.Id)
                       .Select(m => m.Message.Content).FirstOrDefault(),
                   LastMessageIsMine = messages.Where(m => m.Peer == u.Id).OrderByDescending(m => m.Message.Id)
                       .Select(m => (uint?)m.Message.SenderUserId).FirstOrDefault() == actor,
                   UnreadCount = messages.Count(m => m.Peer == u.Id && m.Message.SenderUserId != actor && !m.Message.IsRead)
               };
    }

    private async Task<Conversation> Resolve(uint actor, uint id)
    {
        var visible = Visible(actor);
        var thread = from alias in visible
                     join c in visible on (alias.Participant1UserId == actor ? alias.Participant2UserId : alias.Participant1UserId)
                         equals (c.Participant1UserId == actor ? c.Participant2UserId : c.Participant1UserId)
                     where alias.Id == id orderby c.Id
                     select c;
        return await thread.FirstOrDefaultAsync() ?? throw new RuleException(404, "Conversation not found.");
    }

    private static uint Counterpart(Conversation c, uint actor) =>
        c.Participant1UserId == actor ? c.Participant2UserId : c.Participant1UserId;

    public async Task<Page<ConversationDto>> List(uint actor, int page, int size, uint? exchangeId)
    {
        if (page < 1 || size is < 1 or > 50 || (long)(page - 1) * size > int.MaxValue || exchangeId == 0)
            throw new RuleException(400, "Invalid pagination.");
        var query = Summaries(actor);
        if (exchangeId.HasValue)
        {
            var peers = db.Set<Exchange>().Where(e => e.Id == exchangeId &&
                (e.ProposerUserId == actor || e.ReceiverUserId == actor))
                .Select(e => e.ProposerUserId == actor ? e.ReceiverUserId : e.ProposerUserId);
            query = query.Where(c => peers.Contains(c.CounterpartId));
        }
        var rows = await query.OrderByDescending(c => c.Id).Skip((page - 1) * size).Take(size).ToArrayAsync();
        if (exchangeId.HasValue && rows.Length == 1) rows[0] = rows[0] with { ExchangeId = exchangeId };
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
        var thread = await Resolve(actor, id);
        var peer = Counterpart(thread, actor);
        var rows = await Summaries(actor).Where(c => c.CounterpartId == peer).ToArrayAsync();
        await AddTitles(rows, actor);
        return rows.Single();
    }

    internal static IQueryable<Conversation> Pair(SwapDb db, uint actor, uint peer) =>
        db.Set<Conversation>().Where(c => (c.Participant1UserId == actor && c.Participant2UserId == peer)
            || (c.Participant1UserId == peer && c.Participant2UserId == actor));

    // Both entry points acquire the user locks in the same order before inserting a conversation.
    internal static async Task<Conversation> FindOrCreatePair(SwapDb db, uint actor, uint peer)
    {
        ChatRules.RequirePair(actor, peer);
        foreach (var userId in new[] { actor, peer }.Order())
        {
            var rows = await db.Set<User>().FromSqlInterpolated(
                $"SELECT * FROM `User` WHERE Id = {userId} FOR UPDATE").AsNoTracking().ToListAsync();
            if (rows.SingleOrDefault() is not { IsActive: true }) throw new RuleException(404, "Participant not found.");
        }
        var existing = await Pair(db, actor, peer).OrderBy(c => c.Id).FirstOrDefaultAsync();
        if (existing != null) return existing;
        var conversation = new Conversation { Participant1UserId = Math.Min(actor, peer),
            Participant2UserId = Math.Max(actor, peer), CreatedAt = DateTime.UtcNow };
        db.Add(conversation);
        return conversation;
    }

    public async Task<ConversationDto> Direct(uint actor, uint peer)
    {
        await using var transaction = await db.Database.BeginTransactionAsync(IsolationLevel.ReadCommitted);
        var conversation = await FindOrCreatePair(db, actor, peer);
        await db.SaveChangesAsync();
        await transaction.CommitAsync();
        return await Get(actor, conversation.Id);
    }

    private IQueryable<Message> PairMessages(uint actor, uint peer)
    {
        var ids = Pair(db, actor, peer).Select(c => c.Id);
        return db.Set<Message>().Where(m => ids.Contains(m.ConversationId));
    }

    public async Task<MessagePage> Messages(uint actor, uint id, uint? before, int limit)
    {
        var thread = await Resolve(actor, id);
        var peer = Counterpart(thread, actor);
        if (limit is < 1 or > 50 || before == 0) throw new RuleException(400, "Invalid cursor or limit.");
        var query = PairMessages(actor, peer).AsNoTracking();
        if (before.HasValue) query = query.Where(m => m.Id < before.Value);
        var rows = await query.OrderByDescending(m => m.Id).Take(limit + 1).ToListAsync();
        return new(rows.Take(limit).Select(m => Dto(m, actor, thread.Id)).ToArray(), rows.Count > limit);
    }

    private async Task<Conversation> LockConversation(uint actor, uint id)
    {
        var canonical = await Resolve(actor, id);
        var rows = await db.Set<Conversation>().FromSqlInterpolated(
            $"SELECT * FROM Conversation WHERE Id = {canonical.Id} FOR UPDATE").AsNoTracking().ToListAsync();
        return rows.Single();
    }

    public async Task<MessageDto> Send(uint actor, uint id, string content)
    {
        await using var transaction = await db.Database.BeginTransactionAsync(IsolationLevel.ReadCommitted);
        var conversation = await LockConversation(actor, id);
        var message = new Message { ConversationId = conversation.Id, SenderUserId = actor,
            Content = ChatRules.Content(content), SentAt = DateTime.UtcNow };
        var peer = Counterpart(conversation, actor);
        db.Add(message);
        db.Add(new Notification { UserId = peer, Type = "NewMessage", ReferenceId = conversation.Id,
            Title = "PlaySwap", Message = "NewMessage", CreatedAt = DateTime.UtcNow });
        await db.SaveChangesAsync();
        await transaction.CommitAsync();
        if (push is not null) await push.Notify(peer, "NewMessage");
        return Dto(message, actor, conversation.Id);
    }

    public async Task Read(uint actor, uint id, uint through)
    {
        await using var transaction = await db.Database.BeginTransactionAsync(IsolationLevel.ReadCommitted);
        var conversation = await LockConversation(actor, id);
        var peer = Counterpart(conversation, actor);
        var messages = PairMessages(actor, peer);
        if (through == 0) throw new RuleException(400, "A message cursor is required.");
        if (!await messages.AnyAsync(m => m.Id == through))
            throw new RuleException(404, "Message not found.");
        var unread = messages.Where(m => m.SenderUserId != actor && !m.IsRead);
        await unread.Where(m => m.Id <= through).ExecuteUpdateAsync(s => s.SetProperty(m => m.IsRead, true));
        if (!await unread.AnyAsync())
        {
            var ids = Pair(db, actor, peer).Select(c => (uint?)c.Id);
            await db.Set<Notification>().Where(n => n.UserId == actor && n.Type == "NewMessage" &&
                !n.IsRead && ids.Contains(n.ReferenceId)).ExecuteUpdateAsync(s => s.SetProperty(n => n.IsRead, true));
        }
        await transaction.CommitAsync();
    }

    private static MessageDto Dto(Message m, uint actor, uint conversationId) => new(m.Id, conversationId, m.SenderUserId,
        m.Content, DateTime.SpecifyKind(m.SentAt, DateTimeKind.Utc), m.IsRead, m.SenderUserId == actor);
}
