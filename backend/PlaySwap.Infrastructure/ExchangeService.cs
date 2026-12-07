using System.Data;
using Microsoft.EntityFrameworkCore;
using PlaySwap.Application;
using PlaySwap.Domain;

namespace PlaySwap.Infrastructure;

public sealed class ExchangeService(SwapDb db, IPushDelivery? push = null) : IExchangeService
{
    private IQueryable<CopyDto> AvailableCopies =>
        from copy in db.Set<GameCopy>()
        join user in db.Set<User>() on copy.UserId equals user.Id
        join game in db.Set<Game>() on copy.GameId equals game.Id
        join console in db.Set<Domain.Console>() on copy.ConsoleId equals console.Id
        where user.IsActive && copy.ListingStatus == "Available"
        select new CopyDto { Id = copy.Id, OwnerId = user.Id, OwnerName = user.Name + " " + user.Lastname,
            GameId = game.Id, Title = game.Name, Console = console.Name };

    private static int Offset(int page, int size)
    {
        if (page < 1 || size is < 1 or > 50 || (long)(page - 1) * size > int.MaxValue)
            throw new RuleException(400, "Invalid pagination.");
        return (page - 1) * size;
    }

    public async Task<Page<CopyDto>> Copies(uint actor, string scope, string? q, int page, int size, string? console = null)
    {
        var offset = Offset(page, size);
        if (scope is not ("mine" or "others" or "matches")) throw new RuleException(400, "Invalid scope.");
        var query = AvailableCopies.Where(c => scope == "mine" ? c.OwnerId == actor : c.OwnerId != actor);
        if (scope == "matches")
        {
            query = query.Where(c => db.Set<UserWishlist>().Any(w => w.UserId == actor && w.GameId == c.GameId));
        }
        if (!string.IsNullOrWhiteSpace(console)) query = query.Where(c => c.Console == console);
        if (!string.IsNullOrWhiteSpace(q)) query = query.Where(c => c.Title.Contains(q.Trim()));
        var total = await query.CountAsync();
        if (scope == "matches")
        {
            var matched = await query
                .Select(c => new
                {
                    Copy = c,
                    IsTotal = db.Set<GameCopy>().Any(myCopy =>
                        myCopy.UserId == actor && myCopy.ListingStatus == "Available" &&
                        db.Set<UserWishlist>().Any(pw => pw.UserId == c.OwnerId && pw.GameId == myCopy.GameId))
                })
                .OrderByDescending(x => x.IsTotal)
                .ThenBy(x => x.Copy.Id)
                .Skip(offset).Take(size)
                .ToListAsync();
            var items = matched.Select(x => new CopyDto
            {
                Id = x.Copy.Id,
                OwnerId = x.Copy.OwnerId,
                OwnerName = x.Copy.OwnerName,
                GameId = x.Copy.GameId,
                Title = x.Copy.Title,
                Console = x.Copy.Console,
                MatchType = x.IsTotal ? "Total" : "Partial"
            }).ToList();
            return new(items, page, size, total);
        }
        return new(await query.OrderBy(c => c.Id).Skip(offset).Take(size).ToListAsync(), page, size, total);
    }

    public async Task<CopyDto> Copy(uint id) => await AvailableCopies.SingleOrDefaultAsync(c => c.Id == id)
        ?? throw new RuleException(404, "Available copy not found.");

    public async Task<ComparisonDto> Comparison(uint actor, uint id)
    {
        var target = await Copy(id);
        if (target.OwnerId == actor) throw new RuleException(400, "Choose another participant.");
        var peer = target.OwnerId;
        var theirCopies = await AvailableCopies.Where(c => c.OwnerId == peer).OrderBy(c => c.Id).ToArrayAsync();
        var wishes = await (from w in db.Set<UserWishlist>()
                            join g in db.Set<Game>() on w.GameId equals g.Id
                            where w.UserId == actor || w.UserId == peer
                            orderby g.Name, g.Id
                            select new { w.UserId, w.GameId, g.Name }).ToListAsync();
        var matches = await (from c in db.Set<GameCopy>()
                             join uc in db.Set<UserConsoles>() on c.ConsoleId equals uc.ConsoleId
                             where c.ListingStatus == "Available" && ((c.UserId == peer && uc.UserId == actor)
                                 || (c.UserId == actor && uc.UserId == peer))
                             select new { uc.UserId, c.GameId }).Distinct().ToListAsync();
        var eligible = matches.Select(m => (m.UserId, m.GameId)).ToHashSet();
        var count = wishes.Count(w => eligible.Contains((w.UserId, w.GameId)));
        var percent = wishes.Count == 0 ? 0 : (int)Math.Round(100.0 * count / wishes.Count, MidpointRounding.AwayFromZero);
        return new(target, theirCopies, wishes.Where(w => w.UserId == actor).Select(w => w.Name).ToArray(),
            wishes.Where(w => w.UserId == peer).Select(w => w.Name).ToArray(), percent);
    }

    // Acquire physical copy locks in the same order for overlapping proposals.
    private async Task<GameCopy> LockCopy(uint id)
    {
        var rows = await db.Set<GameCopy>().FromSqlInterpolated(
            $"SELECT * FROM GameCopy WHERE Id = {id} FOR UPDATE").ToListAsync();
        return rows.SingleOrDefault() ?? throw new RuleException(404, "Copy not found.");
    }

    public async Task<CreatedExchange> Propose(uint actor, Proposal request)
    {
        ExchangeRules.ValidateProposal(actor, request.ReceiverUserId, request.OfferedCopyIds,
            request.RequestedCopyIds, request.StartDate, request.DueDate, request.Message);
        await using var tx = await db.Database.BeginTransactionAsync(IsolationLevel.ReadCommitted);
        var offered = request.OfferedCopyIds.ToHashSet();
        var items = new List<ExchangeItems>();
        foreach (var id in offered.Concat(request.RequestedCopyIds).Order())
        {
            var copy = await LockCopy(id);
            if (copy.UserId != (offered.Contains(id) ? actor : request.ReceiverUserId))
                throw new RuleException(404, "Copy not found for participant.");
            ExchangeRules.RequireAvailable(copy);
            items.Add(new() { GameCopyId = id, OfferedByUserId = copy.UserId });
        }
        await ChatService.FindOrCreatePair(db, actor, request.ReceiverUserId);
        var exchange = new Exchange { ProposerUserId = actor, ReceiverUserId = request.ReceiverUserId,
            StartDate = request.StartDate?.UtcDateTime, DueDate = request.DueDate?.UtcDateTime,
            Status = "Pending", Message = request.Message };
        db.Add(exchange);
        await db.SaveChangesAsync();
        foreach (var item in items) item.ExchangeId = exchange.Id;
        db.AddRange(items);
        Notify(request.ReceiverUserId, exchange.Id, "ExchangeProposed");
        await db.SaveChangesAsync();
        await tx.CommitAsync();
        if (push is not null) await push.Notify(request.ReceiverUserId, "ExchangeProposed");
        return new(exchange.Id);
    }

    private async Task<Exchange> LockExchange(uint id)
    {
        var rows = await db.Set<Exchange>().FromSqlInterpolated(
            $"SELECT * FROM `Exchange` WHERE Id = {id} FOR UPDATE").ToListAsync();
        return rows.SingleOrDefault() ?? throw new RuleException(404, "Exchange not found.");
    }

    private Task<List<uint>> CopyIds(uint id) => db.Set<ExchangeItems>().Where(i => i.ExchangeId == id)
        .OrderBy(i => i.GameCopyId).Select(i => i.GameCopyId).ToListAsync();

    public async Task Accept(uint actor, uint id)
    {
        await using var tx = await db.Database.BeginTransactionAsync(IsolationLevel.ReadCommitted);
        var exchange = await LockExchange(id);
        ExchangeRules.RequirePendingReceiver(exchange, actor);
        var copies = await CopyIds(id);
        foreach (var copyId in copies)
        {
            var copy = await LockCopy(copyId);
            ExchangeRules.RequireAvailable(copy);
            copy.ListingStatus = "Reserved";
        }
        exchange.Status = "Accepted";
        Notify(exchange.ProposerUserId, id, "ExchangeAccepted");
        await db.SaveChangesAsync();
        await tx.CommitAsync();
        if (push is not null) await push.Notify(exchange.ProposerUserId, "ExchangeAccepted");
    }

    public async Task Reject(uint actor, uint id)
    {
        await using var tx = await db.Database.BeginTransactionAsync(IsolationLevel.ReadCommitted);
        var exchange = await LockExchange(id);
        ExchangeRules.RequirePendingReceiver(exchange, actor);
        exchange.Status = "Rejected";
        await db.SaveChangesAsync();
        await tx.CommitAsync();
    }

    public async Task ConfirmReturn(uint actor, uint id)
    {
        await using var tx = await db.Database.BeginTransactionAsync(IsolationLevel.ReadCommitted);
        var exchange = await LockExchange(id);
        if (actor != exchange.ProposerUserId && actor != exchange.ReceiverUserId)
            throw new RuleException(404, "Exchange not found.");
        if (exchange.Status == "Completed") return;
        if (exchange.Status != "Accepted") throw new RuleException(409, "Exchange is not active.");

        var copies = new List<GameCopy>();
        foreach (var copyId in await CopyIds(id))
        {
            var copy = await LockCopy(copyId);
            if (copy.ListingStatus is not ("Reserved" or "Exchanged"))
                throw new RuleException(409, "Copy is not reserved for return.");
            copies.Add(copy);
            if (copy.UserId == actor) copy.ListingStatus = "Exchanged";
        }
        if (copies.All(c => c.ListingStatus == "Exchanged"))
        {
            foreach (var copy in copies) copy.ListingStatus = "Available";
            exchange.Status = "Completed";
            exchange.CompletedAt = DateTime.UtcNow;
        }
        await db.SaveChangesAsync();
        await tx.CommitAsync();
    }

    private void Notify(uint user, uint exchange, string type) => db.Add(new Notification {
        UserId = user, ReferenceId = exchange, Type = type, Title = "PlaySwap", Message = type
    });

    public async Task<Page<ExchangeDto>> List(uint actor, string tab, int page, int size, uint? counterpartId = null)
    {
        var offset = Offset(page, size);
        string[] statuses = tab switch { "pending" => ["Pending"], "active" => ["Accepted"],
            "history" => ["Rejected", "Cancelled", "Completed"], _ => throw new RuleException(400, "Invalid tab.") };
        var query = from e in db.Set<Exchange>()
                    join u in db.Set<User>() on (e.ProposerUserId == actor ? e.ReceiverUserId : e.ProposerUserId) equals u.Id
                    where (e.ProposerUserId == actor || e.ReceiverUserId == actor) && statuses.Contains(e.Status)
                        && (!counterpartId.HasValue || u.Id == counterpartId)
                    orderby e.Id descending
                    select new { Exchange = e, Counterpart = u.Name + " " + u.Lastname };
        var total = await query.CountAsync();
        var rows = await query.AsNoTracking().Skip(offset).Take(size).ToListAsync();
        var ids = rows.Select(r => r.Exchange.Id).ToArray();
        var items = await (from i in db.Set<ExchangeItems>()
                           join c in db.Set<GameCopy>() on i.GameCopyId equals c.Id
                           join g in db.Set<Game>() on c.GameId equals g.Id
                           where ids.Contains(i.ExchangeId) orderby i.Id
                           select new { i.ExchangeId, i.OfferedByUserId, g.Name, c.ListingStatus }).ToListAsync();
        return new(rows.Select(r => {
            var e = r.Exchange;
            string[] Titles(uint owner) => items.Where(i => i.ExchangeId == e.Id && i.OfferedByUserId == owner).Select(i => i.Name).ToArray();
            return new ExchangeDto(e.Id, e.Status, e.ProposerUserId, e.ReceiverUserId, r.Counterpart,
                Titles(e.ProposerUserId), Titles(e.ReceiverUserId), e.StartDate, e.DueDate, e.Status == "Pending" && e.ReceiverUserId == actor,
                e.Status == "Accepted" && items.Any(i => i.ExchangeId == e.Id && i.OfferedByUserId == actor && i.ListingStatus == "Exchanged"));
        }).ToArray(), page, size, total);
    }
}
