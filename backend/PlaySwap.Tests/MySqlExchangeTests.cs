using System.Net;
using MySql.Data.MySqlClient;
using System.Net.Http.Headers;
using System.Net.Http.Json;
using System.Security.Cryptography;
using Microsoft.AspNetCore.Identity;
using Microsoft.EntityFrameworkCore;
using PlaySwap.Application;
using PlaySwap.Domain;
using PlaySwap.Infrastructure;
using Testcontainers.MySql;
using Xunit;

namespace PlaySwap.Tests;

public class MySqlExchangeTests
{
    [Fact, Trait("Category", "MySQL9")]
    public async Task ConcurrentAcceptReservesBothCopiesOnceAndPersistsForBothParticipants()
    {
        var portable = Environment.GetEnvironmentVariable("PLAYSWAP_TEST_MYSQL_CONNECTION");
        if (!string.IsNullOrEmpty(portable))
        {
            await RequireDisposableInstance(portable);
            await VerifyExchange(portable);
            return;
        }

        await using var mysql = new MySqlBuilder("mysql:9").WithDatabase("SwapPlayDB")
            .WithResourceMapping(await File.ReadAllBytesAsync(Path.Combine(AppContext.BaseDirectory, "DATABASE.txt")),
                "/docker-entrypoint-initdb.d/01-schema.sql").Build();
        await mysql.StartAsync();
        await VerifyExchange(mysql.GetConnectionString());
    }

    // The Windows launcher owns this new, empty data directory. Reject a regular development DB.
    private static async Task RequireDisposableInstance(string connectionString)
    {
        var settings = new MySqlConnectionStringBuilder(connectionString);
        Assert.Equal("127.0.0.1", settings.Server);
        Assert.Equal(3309u, settings.Port);
        Assert.Equal("SwapPlayDB", settings.Database);
        await using var connection = new MySqlConnection(connectionString);
        await connection.OpenAsync();
        Assert.StartsWith("9.", connection.ServerVersion);
        using var query = connection.CreateCommand();
        query.CommandText = "SELECT @@datadir";
        var directory = new DirectoryInfo((string)(await query.ExecuteScalarAsync())!);
        Assert.Equal("data", directory.Name);
        Assert.Matches("^playswap-demo-[a-f0-9]{32}$", directory.Parent!.Name);
        Assert.Equal(Path.TrimEndingDirectorySeparator(Path.GetTempPath()), directory.Parent.Parent!.FullName,
            ignoreCase: true);
        query.CommandText = "SELECT (SELECT COUNT(*) FROM `User`) + (SELECT COUNT(*) FROM Console) + (SELECT COUNT(*) FROM Game)";
        Assert.Equal(0L, Convert.ToInt64(await query.ExecuteScalarAsync()));
    }

    private static async Task VerifyExchange(string connectionString)
    {
        var options = new DbContextOptionsBuilder<SwapDb>().UseMySQL(connectionString).Options;
        await using var setup = new SwapDb(options);
        await setup.Database.ExecuteSqlRawAsync("INSERT INTO Console (Id,Name,Manufacturer) VALUES (1,'PS5','Sony')");
        await setup.Database.ExecuteSqlRawAsync("INSERT INTO Game (Id,Name) VALUES (1,'Game A'),(2,'Game B')");
        await setup.Database.ExecuteSqlRawAsync("INSERT INTO GameConsoleCompatibility (GameId,ConsoleId) VALUES (1,1),(2,1)");
        await setup.Database.ExecuteSqlRawAsync("INSERT INTO `User` (Id,Username,Name,Lastname,Email,PasswordHash) VALUES (1,'alice','A','A','a@example.test','unused'),(2,'bob','B','B','b@example.test','unused')");
        await setup.Database.ExecuteSqlRawAsync("INSERT INTO GameCopy (Id,UserId,GameId,ConsoleId) VALUES (1,1,1,1),(2,2,2,1)");
        var service = new ExchangeService(setup);
        var target = Assert.Single((await service.Copies(1, "others", "Game B", 1, 20)).Items);
        Assert.Equal(target.Id, (await service.Comparison(1, target.Id)).Target.Id);
        var proposal = new Proposal(target.OwnerId, [1], [target.Id], null, null, null);
        var a = await service.Propose(1, proposal);
        var b = await service.Propose(1, proposal);
        async Task<int> Accept(uint id)
        {
            await using var db = new SwapDb(options);
            try { await new ExchangeService(db).Accept(2, id); return 204; }
            catch (RuleException e) { return e.Status; }
        }
        Assert.Equal(new[] {204, 409}, (await Task.WhenAll(Accept(a.Id), Accept(b.Id))).Order().ToArray());
        await using var fresh = new SwapDb(options);
        var reader = new ExchangeService(fresh);
        var active = Assert.Single((await reader.List(1, "active", 1, 20)).Items);
        Assert.Equal(active.Id, Assert.Single((await reader.List(2, "active", 1, 20)).Items).Id);
        Assert.Empty((await reader.List(3, "active", 1, 20)).Items);
        Assert.Single((await reader.List(2, "pending", 1, 20)).Items);
        Assert.Equal(2, await fresh.Set<GameCopy>().CountAsync(c => c.ListingStatus == "Reserved"));
        Assert.Equal(2, await fresh.Set<Conversation>().CountAsync());
        Assert.Equal(1, await fresh.Set<Notification>().CountAsync(n => n.Type == "ExchangeAccepted"));

        // Exercise the inbox routes with real participants against the same committed exchange.
        await using var host = new ApiTests.Host(connectionString);
        using var proposer = host.CreateClient();
        using var receiver = host.CreateClient();
        await Login(proposer, fresh, 1);
        await Login(receiver, fresh, 2);
        var profile = await receiver.GetFromJsonAsync<ProfileDto>("/profile");
        Assert.Equal("B B", profile!.Name);
        Assert.Equal(0, profile.Available);
        var proposed = (await Inbox(receiver)).Single(n => n.ReferenceId == active.Id);
        Assert.Equal("ExchangeProposed", proposed.Type);
        Assert.False(proposed.IsRead);
        var accepted = Assert.Single(await Inbox(proposer));
        Assert.Equal("ExchangeAccepted", accepted.Type);
        Assert.Equal(active.Id, accepted.ReferenceId);
        var mark = $"/notifications/{proposed.Id}/read";
        using var denied = await proposer.PostAsync(mark, null);
        Assert.Equal(HttpStatusCode.NotFound, denied.StatusCode);
        using var marked = await receiver.PostAsync(mark, null);
        Assert.Equal(HttpStatusCode.NoContent, marked.StatusCode);
        Assert.True((await Inbox(receiver)).Single(n => n.Id == proposed.Id).IsRead);
        Assert.False(accepted.IsRead);
        using var acceptedRead = await proposer.PostAsync($"/notifications/{accepted.Id}/read", null);
        Assert.Equal(HttpStatusCode.NoContent, acceptedRead.StatusCode);
        Assert.True(Assert.Single(await Inbox(proposer)).IsRead);
    }

    private static async Task<IReadOnlyList<NotificationDto>> Inbox(HttpClient client)
    {
        var page = await client.GetFromJsonAsync<Page<NotificationDto>>("/notifications");
        return Assert.IsType<Page<NotificationDto>>(page).Items;
    }

    private static async Task Login(HttpClient client, SwapDb db, uint id)
    {
        var owner = await db.Set<User>().SingleAsync(u => u.Id == id);
        var password = Convert.ToHexString(RandomNumberGenerator.GetBytes(24));
        owner.PasswordHash = new PasswordHasher<User>().HashPassword(owner, password);
        await db.SaveChangesAsync();
        using var response = await client.PostAsJsonAsync("/auth/login", new LoginRequest(owner.Email, password));
        response.EnsureSuccessStatusCode();
        var session = await response.Content.ReadFromJsonAsync<SessionDto>();
        client.DefaultRequestHeaders.Authorization = new AuthenticationHeaderValue("Bearer", Assert.IsType<SessionDto>(session).Token);
    }
}
