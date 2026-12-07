using Microsoft.EntityFrameworkCore;
using PlaySwap.Application;
using PlaySwap.Domain;
using Console = PlaySwap.Domain.Console;

namespace PlaySwap.Infrastructure;

public sealed class LibraryService(SwapDb db) : ILibraryService
{
    private static int Offset(int page, int size)
    {
        if (page < 1 || size is < 1 or > 50 || (long)(page - 1) * size > int.MaxValue)
            throw new RuleException(400, "Invalid pagination.");
        return (page - 1) * size;
    }

    public async Task<IReadOnlyList<ConsoleDto>> Consoles() =>
        await db.Set<Console>().AsNoTracking()
            .OrderBy(c => c.Id)
            .Select(c => new ConsoleDto(c.Id, c.Name, c.Manufacturer, c.Picture))
            .ToListAsync();

    public async Task<Page<CatalogGameDto>> Games(string? q, uint? consoleId, int page, int size)
    {
        var offset = Offset(page, size);
        var query = db.Set<Game>().AsNoTracking();
        if (!string.IsNullOrWhiteSpace(q))
        {
            var term = q.Trim();
            query = query.Where(g => g.Name.Contains(term));
        }
        if (consoleId.HasValue)
        {
            var cid = consoleId.Value;
            query = query.Where(g => db.Set<GameConsoleCompatibility>()
                .Any(c => c.GameId == g.Id && c.ConsoleId == cid));
        }

        var total = await query.CountAsync();
        var games = await query.OrderBy(g => g.Name).ThenBy(g => g.Id)
            .Skip(offset).Take(size)
            .Select(g => new { g.Id, g.Name, g.Picture, g.Publisher })
            .ToListAsync();

        var gameIds = games.Select(g => g.Id).ToArray();
        var compatibilities = await (from link in db.Set<GameConsoleCompatibility>().AsNoTracking()
                                     join console in db.Set<Console>().AsNoTracking() on link.ConsoleId equals console.Id
                                     where gameIds.Contains(link.GameId)
                                     orderby console.Id
                                     select new { link.GameId, Console = new ConsoleRefDto(console.Id, console.Name) })
            .ToListAsync();

        var items = games.Select(g => new CatalogGameDto(
            g.Id,
            g.Name,
            g.Picture,
            g.Publisher,
            compatibilities.Where(c => c.GameId == g.Id).Select(c => c.Console).ToArray()
        )).ToArray();

        return new Page<CatalogGameDto>(items, page, size, total);
    }

    public async Task<Page<OwnedCopyDto>> OwnedCopies(uint actor, int page, int size)
    {
        var offset = Offset(page, size);
        var query = from copy in db.Set<GameCopy>().AsNoTracking()
                    join game in db.Set<Game>().AsNoTracking() on copy.GameId equals game.Id
                    join console in db.Set<Console>().AsNoTracking() on copy.ConsoleId equals console.Id
                    where copy.UserId == actor && copy.ListingStatus != "Inactive"
                    orderby copy.Id descending
                    select new OwnedCopyDto(
                        copy.Id,
                        game.Id,
                        console.Id,
                        game.Name,
                        console.Name,
                        copy.Condition,
                        copy.ListingStatus,
                        copy.EditionName,
                        copy.Picture ?? game.Picture);

        var total = await query.CountAsync();
        var items = await query.Skip(offset).Take(size).ToListAsync();
        return new Page<OwnedCopyDto>(items, page, size, total);
    }

    public async Task<OwnedCopyDto> AddCopy(uint actor, CreateCopyRequest request)
    {
        if (request.GameId == 0 || request.ConsoleId == 0)
            throw new RuleException(400, "Game and console are required.");
        var condition = LibraryRules.NormalizeCondition(request.Condition);
        var edition = string.IsNullOrWhiteSpace(request.EditionName) ? null : request.EditionName.Trim();
        var description = string.IsNullOrWhiteSpace(request.Description) ? null : request.Description.Trim();
        LibraryRules.ValidateCopyMetadata(edition, description);

        var pair = await (from compat in db.Set<GameConsoleCompatibility>().AsNoTracking()
                          join game in db.Set<Game>().AsNoTracking() on compat.GameId equals game.Id
                          join console in db.Set<Console>().AsNoTracking() on compat.ConsoleId equals console.Id
                          where compat.GameId == request.GameId && compat.ConsoleId == request.ConsoleId
                          select new { GameName = game.Name, game.Picture, ConsoleName = console.Name })
            .SingleOrDefaultAsync()
            ?? throw new RuleException(400, "Game is not compatible with the selected console.");

        var copy = new GameCopy
        {
            UserId = actor,
            GameId = request.GameId,
            ConsoleId = request.ConsoleId,
            EditionName = edition,
            Condition = condition,
            Description = description,
            ListingStatus = "Available"
        };
        db.Add(copy);
        await db.SaveChangesAsync();

        return new OwnedCopyDto(
            copy.Id,
            copy.GameId,
            copy.ConsoleId,
            pair.GameName,
            pair.ConsoleName,
            copy.Condition,
            copy.ListingStatus,
            copy.EditionName,
            pair.Picture);
    }

    public async Task RemoveCopy(uint actor, uint copyId)
    {
        await using var tx = await db.Database.BeginTransactionAsync(System.Data.IsolationLevel.ReadCommitted);
        var rows = await db.Set<GameCopy>().FromSqlInterpolated(
            $"SELECT * FROM GameCopy WHERE Id = {copyId} AND UserId = {actor} FOR UPDATE").ToListAsync();
        var copy = rows.SingleOrDefault()
            ?? throw new RuleException(404, "Copy not found.");

        var inAccepted = await (from item in db.Set<ExchangeItems>()
                                join exchange in db.Set<Exchange>() on item.ExchangeId equals exchange.Id
                                where item.GameCopyId == copyId && exchange.Status == "Accepted"
                                select item.Id).AnyAsync();
        LibraryRules.RequireNotReserved(copy, inAccepted);

        var hasHistory = await db.Set<ExchangeItems>().AnyAsync(i => i.GameCopyId == copyId);
        if (hasHistory)
        {
            copy.ListingStatus = "Inactive";
        }
        else
        {
            db.Remove(copy);
        }
        await db.SaveChangesAsync();
        await tx.CommitAsync();
    }

    public async Task<Page<WishlistItemDto>> Wishlist(uint actor, int page, int size)
    {
        var offset = Offset(page, size);
        var query = from wish in db.Set<UserWishlist>().AsNoTracking()
                    join game in db.Set<Game>().AsNoTracking() on wish.GameId equals game.Id
                    where wish.UserId == actor
                    orderby wish.Id descending
                    select new { wish.Id, wish.GameId, game.Name, game.Picture, wish.CreatedAt };

        var total = await query.CountAsync();
        var rows = await query.Skip(offset).Take(size).ToListAsync();
        var gameIds = rows.Select(r => r.GameId).ToArray();
        var consoles = await (from link in db.Set<GameConsoleCompatibility>().AsNoTracking()
                              join console in db.Set<Console>().AsNoTracking() on link.ConsoleId equals console.Id
                              where gameIds.Contains(link.GameId)
                              orderby console.Id
                              select new { link.GameId, console.Name }).ToListAsync();

        var items = rows.Select(r => new WishlistItemDto(
            r.Id,
            r.GameId,
            r.Name,
            r.Picture,
            consoles.Where(c => c.GameId == r.GameId).Select(c => c.Name).ToArray(),
            r.CreatedAt)).ToArray();

        return new Page<WishlistItemDto>(items, page, size, total);
    }

    public async Task<WishlistItemDto> AddWishlist(uint actor, uint gameId)
    {
        if (gameId == 0)
            throw new RuleException(400, "Game is required.");

        var game = await db.Set<Game>().AsNoTracking()
            .Where(g => g.Id == gameId)
            .Select(g => new { g.Id, g.Name, g.Picture })
            .SingleOrDefaultAsync()
            ?? throw new RuleException(404, "Game not found.");

        if (await db.Set<UserWishlist>().AnyAsync(w => w.UserId == actor && w.GameId == gameId))
            throw new RuleException(409, "Game is already in your wishlist.");

        var wish = new UserWishlist { UserId = actor, GameId = gameId };
        db.Add(wish);
        await db.SaveChangesAsync();

        var consoles = await (from link in db.Set<GameConsoleCompatibility>().AsNoTracking()
                              join console in db.Set<Console>().AsNoTracking() on link.ConsoleId equals console.Id
                              where link.GameId == gameId
                              orderby console.Id
                              select console.Name).ToArrayAsync();

        return new WishlistItemDto(wish.Id, game.Id, game.Name, game.Picture, consoles, wish.CreatedAt);
    }

    public async Task RemoveWishlist(uint actor, uint gameId)
    {
        var wish = await db.Set<UserWishlist>().SingleOrDefaultAsync(w => w.UserId == actor && w.GameId == gameId)
            ?? throw new RuleException(404, "Wishlist item not found.");
        db.Remove(wish);
        await db.SaveChangesAsync();
    }
}
