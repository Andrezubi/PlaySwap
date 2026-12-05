using Microsoft.AspNetCore.Identity;
using Microsoft.EntityFrameworkCore;
using MySql.Data.MySqlClient;
using PlaySwap.Domain;
using PlaySwap.Infrastructure;

internal static class DemoUsers
{
    public static async Task Seed(IServiceProvider services, string passwordA, string passwordB)
    {
        var db = services.GetRequiredService<SwapDb>();
        var target = new MySqlConnectionStringBuilder(db.Database.GetConnectionString());
        if (target.Server is not ("127.0.0.1" or "localhost") || target.Port != 3309 || target.Database != "SwapPlayDB")
            throw new InvalidOperationException("Demo seed requires the isolated development instance on loopback port 3309.");
        await db.Database.OpenConnectionAsync();
        if (!db.Database.GetDbConnection().ServerVersion.StartsWith("9."))
            throw new InvalidOperationException("Demo seed requires MySQL 9.");
        if (passwordA.Length < 12 || passwordB.Length < 12 || passwordA == passwordB)
            throw new InvalidOperationException("Provide two distinct demo passwords of at least 12 characters.");
        var hasher = services.GetRequiredService<IPasswordHasher<User>>();
        await using var tx = await db.Database.BeginTransactionAsync();
        foreach (var (username, name, lastname, game, password) in new[] {
            ("demo.mateo", "Mateo", "Claros", 1u, passwordA), ("demo.sofia", "Sofía", "Valenzuela", 2u, passwordB) })
        {
            var email = username + "@example.test";
            if (await db.Set<User>().AnyAsync(u => u.Email == email)) continue;
            var user = new User { Username = username, Email = email, Name = name, Lastname = lastname, IsActive = true };
            user.PasswordHash = hasher.HashPassword(user, password);
            db.Add(user);
            await db.SaveChangesAsync();
            db.Add(new GameCopy { UserId = user.Id, GameId = game, ConsoleId = 1, Condition = "Good", ListingStatus = "Available" });
            db.Add(new UserWishlist { UserId = user.Id, GameId = game == 1 ? 2u : 1u });
            db.Add(new UserConsoles { UserId = user.Id, ConsoleId = 1, IsPrimary = true });
            await db.SaveChangesAsync();
        }
        await tx.CommitAsync();
    }
}
