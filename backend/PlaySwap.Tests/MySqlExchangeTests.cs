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

    private sealed class RecordedPush : IPushDelivery
    {
        public List<(uint Recipient, string Type)> Calls { get; } = [];
        public Task Notify(uint recipient, string type)
        {
            Calls.Add((recipient, type));
            return Task.CompletedTask;
        }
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
        var directIds = await Task.WhenAll(Enumerable.Range(0, 4).Select(async i => {
            await using var context = new SwapDb(options);
            var direct = await new ChatService(context).Direct(i % 2 == 0 ? 1u : 2u, i % 2 == 0 ? 2u : 1u);
            Assert.Null(direct.ExchangeId);
            return direct.Id;
        }));
        Assert.Single(directIds.Distinct());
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
        Assert.Equal(1, await fresh.Set<Conversation>().CountAsync());
        Assert.Equal(1, await fresh.Set<Notification>().CountAsync(n => n.Type == "ExchangeAccepted"));

        // Exercise the inbox routes with real participants against the same committed exchange.
        var push = new RecordedPush();
        await using var host = new ApiTests.Host(connectionString, push);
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
        await VerifyChat(options, fresh, host, proposer, receiver, active.Id);
        Assert.Equal(55, push.Calls.Count(call => call == (2u, "NewMessage")));
        Assert.Contains((1u, "NewMessage"), push.Calls);

        var pending = a.Id == active.Id ? b.Id : a.Id;
        await VerifyReturns(fresh, proposer, receiver, proposal, active.Id, pending);
    }

    private sealed record Unread(int Count);

    private static async Task VerifyReturns(SwapDb db, HttpClient proposer, HttpClient receiver,
        Proposal proposal, uint active, uint pending)
    {
        async Task Post(HttpClient client, uint id, string action, HttpStatusCode status = HttpStatusCode.NoContent)
        {
            using var response = await client.PostAsync($"/exchanges/{id}/{action}", null);
            Assert.Equal(status, response.StatusCode);
        }
        async Task<string[]> Statuses() => await db.Set<GameCopy>().OrderBy(c => c.Id)
            .Select(c => c.ListingStatus).ToArrayAsync();
        async Task<ExchangeDto[]> Rows(HttpClient client, string tab) =>
            (await client.GetFromJsonAsync<Page<ExchangeDto>>($"/exchanges?tab={tab}"))!.Items.ToArray();

        Assert.Empty((await receiver.GetFromJsonAsync<Page<CopyDto>>("/copies?scope=others"))!.Items);
        using var stale = await proposer.PostAsJsonAsync("/exchanges", proposal);
        Assert.Equal(HttpStatusCode.Conflict, stale.StatusCode);
        await Post(proposer, pending, "reject", HttpStatusCode.Forbidden);
        await Post(receiver, pending, "reject");
        await Post(receiver, pending, "reject", HttpStatusCode.Conflict);
        await Post(receiver, pending, "confirm-return", HttpStatusCode.Conflict);
        Assert.Equal(new[] { "Reserved", "Reserved" }, await Statuses());
        foreach (var client in new[] { proposer, receiver }) {
            Assert.Empty(await Rows(client, "pending"));
            Assert.Equal("Rejected", Assert.Single(await Rows(client, "history")).Status);
        }

        await Task.WhenAll(Post(proposer, active, "confirm-return"), Post(proposer, active, "confirm-return"));
        Assert.Equal(new[] { "Exchanged", "Reserved" }, await Statuses());
        Assert.True(Assert.Single(await Rows(proposer, "active")).ReturnConfirmedByMe);
        Assert.False(Assert.Single(await Rows(receiver, "active")).ReturnConfirmedByMe);
        using var removeMine = await proposer.DeleteAsync("/library/copies/1");
        using var removeTheirs = await receiver.DeleteAsync("/library/copies/2");
        Assert.Equal(HttpStatusCode.Conflict, removeMine.StatusCode);
        Assert.Equal(HttpStatusCode.Conflict, removeTheirs.StatusCode);
        await Post(receiver, active, "confirm-return");
        var completed = await db.Set<Exchange>().AsNoTracking().SingleAsync(e => e.Id == active);
        Assert.NotNull(completed.CompletedAt);
        await Post(proposer, active, "confirm-return");
        Assert.Equal(completed.CompletedAt, await db.Set<Exchange>().Where(e => e.Id == active).Select(e => e.CompletedAt).SingleAsync());
        Assert.Equal(new[] { "Available", "Available" }, await Statuses());
        foreach (var client in new[] { proposer, receiver }) {
            Assert.Empty(await Rows(client, "active"));
            Assert.Contains(await Rows(client, "history"), e => e.Id == active && e.Status == "Completed");
        }

        // Another exchange reuses the same physical copies, with two copies on one side.
        await db.Database.ExecuteSqlRawAsync("INSERT INTO GameCopy (Id,UserId,GameId,ConsoleId) VALUES (3,1,1,1)");
        using var request = await proposer.PostAsJsonAsync("/exchanges", proposal with { OfferedCopyIds = [1,3] });
        var next = (await request.Content.ReadFromJsonAsync<CreatedExchange>())!.Id;
        var inbox = await proposer.GetFromJsonAsync<Page<ConversationDto>>("/conversations");
        Assert.Equal(1, inbox!.TotalCount);
        var pair = Assert.Single(inbox.Items);
        Assert.Equal("reply", pair.LastMessage);
        Assert.Equal(pair.Id, Assert.Single((await proposer.GetFromJsonAsync<Page<ConversationDto>>($"/conversations?exchangeId={next}"))!.Items).Id);
        Assert.Equal(2, await db.Set<Conversation>().CountAsync()); // canonical + legacy fixture
        var history = await receiver.GetFromJsonAsync<Page<ExchangeDto>>("/exchanges?tab=history&counterpartId=1");
        Assert.Equal(2, history!.TotalCount);
        Assert.Empty((await receiver.GetFromJsonAsync<Page<ExchangeDto>>("/exchanges?tab=history&counterpartId=3"))!.Items);
        await Post(receiver, next, "accept");
        await Post(receiver, next, "confirm-return");
        await Post(proposer, active, "confirm-return");
        Assert.Equal(new[] { "Reserved", "Exchanged", "Reserved" }, await Statuses());
        await Task.WhenAll(Post(receiver, next, "confirm-return"), Post(proposer, next, "confirm-return"));
        Assert.Equal(new[] { "Available", "Available", "Available" }, await Statuses());
    }

    private static async Task VerifyChat(DbContextOptions<SwapDb> options, SwapDb db, ApiTests.Host host,
        HttpClient proposer, HttpClient receiver, uint exchangeId)
    {
        var linked = Assert.Single((await proposer.GetFromJsonAsync<Page<ConversationDto>>($"/conversations?exchangeId={exchangeId}"))!.Items);
        Assert.Equal(exchangeId, linked.ExchangeId);
        Assert.Equal(new[] { "Game A" }, linked.MyTitles);
        Assert.Equal(new[] { "Game B" }, linked.OtherTitles);
        var opposite = (await receiver.GetFromJsonAsync<ConversationDto>($"/conversations/{linked.Id}"))!;
        Assert.Equal(linked.MyTitles, opposite.OtherTitles);
        Assert.Equal(linked.OtherTitles, opposite.MyTitles);
        Assert.Null(linked.LastMessage);
        // Independent contexts exercise the actual database locks, in both pair directions.
        var ids = await Task.WhenAll(Enumerable.Range(0, 8).Select(async i => {
            await using var context = new SwapDb(options);
            var item = await new ChatService(context).Direct(i % 2 == 0 ? 1u : 2u, i % 2 == 0 ? 2u : 1u);
            return item.Id;
        }));
        var id = Assert.Single(ids.Distinct());
        Assert.Equal(linked.Id, id);
        Assert.Equal(1, await db.Set<Conversation>().CountAsync(c => c.ExchangeId == null));
        using var reopened = await receiver.PostAsJsonAsync("/conversations/direct", new DirectConversationRequest(1));
        Assert.Equal(id, (await reopened.Content.ReadFromJsonAsync<ConversationDto>())!.Id);
        using var self = await proposer.PostAsJsonAsync("/conversations/direct", new DirectConversationRequest(1));
        Assert.Equal(HttpStatusCode.BadRequest, self.StatusCode);
        using var missing = await proposer.PostAsJsonAsync("/conversations/direct", new DirectConversationRequest(999));
        Assert.Equal(HttpStatusCode.NotFound, missing.StatusCode);
        using var empty = await proposer.PostAsJsonAsync($"/conversations/{id}/messages", new SendMessageRequest("  "));
        Assert.Equal(HttpStatusCode.BadRequest, empty.StatusCode);
        using var longMessage = await proposer.PostAsJsonAsync($"/conversations/{id}/messages", new SendMessageRequest(new string('x', 4001)));
        Assert.Equal(HttpStatusCode.BadRequest, longMessage.StatusCode);
        var sent = new List<MessageDto>();
        for (var i = 0; i < 55; i++)
        {
            using var response = await proposer.PostAsJsonAsync($"/conversations/{id}/messages", new SendMessageRequest($" message {i} "));
            Assert.Equal(HttpStatusCode.Created, response.StatusCode);
            sent.Add((await response.Content.ReadFromJsonAsync<MessageDto>())!);
        }
        // Simulate records from an earlier APK: keep the linked row, message ID and notification reference.
        var legacy = new Conversation { Participant1UserId = 2, Participant2UserId = 1, ExchangeId = exchangeId };
        db.Add(legacy);
        await db.SaveChangesAsync();
        await db.Database.ExecuteSqlInterpolatedAsync($"UPDATE Message SET ConversationId = {legacy.Id} WHERE Id = {sent[0].Id}");
        await db.Database.ExecuteSqlInterpolatedAsync($"UPDATE Notification SET ReferenceId = {legacy.Id} WHERE UserId = 2 AND Type = 'NewMessage' ORDER BY Id LIMIT 1");
        var alias = await receiver.GetFromJsonAsync<ConversationDto>($"/conversations/{legacy.Id}");
        Assert.Equal(id, alias!.Id);
        var pairs = await receiver.GetFromJsonAsync<Page<ConversationDto>>("/conversations?pageSize=1");
        Assert.Equal(1, pairs!.TotalCount);
        Assert.Single(pairs.Items);
        Assert.Equal("message 0", sent[0].Content);
        Assert.True(sent[0].IsMine);
        Assert.Equal(DateTimeKind.Utc, sent[0].SentAt.Kind);
        Assert.Equal(55, (await receiver.GetFromJsonAsync<ConversationDto>($"/conversations/{id}"))!.UnreadCount);
        Assert.Equal(55, (await Inbox(receiver)).Count(n => n.Type == "NewMessage"));
        var page = (await receiver.GetFromJsonAsync<MessagePage>($"/conversations/{id}/messages?limit=50"))!;
        Assert.Equal(50, page.Items.Count);
        Assert.True(page.HasMore);
        Assert.All(page.Items, m => Assert.False(m.IsMine));
        var older = (await receiver.GetFromJsonAsync<MessagePage>($"/conversations/{id}/messages?limit=50&beforeMessageId={page.Items.Last().Id}"))!;
        Assert.Equal(5, older.Items.Count);
        Assert.All(older.Items, message => Assert.Equal(id, message.ConversationId));
        Assert.False(older.HasMore);
        Assert.Empty(page.Items.Select(m => m.Id).Intersect(older.Items.Select(m => m.Id)));
        using var partialRead = await receiver.PostAsJsonAsync($"/conversations/{legacy.Id}/read", new ReadConversationRequest(sent[49].Id));
        Assert.Equal(HttpStatusCode.NoContent, partialRead.StatusCode);
        Assert.Equal(5, (await receiver.GetFromJsonAsync<ConversationDto>($"/conversations/{id}"))!.UnreadCount);
        using var ownRead = await proposer.PostAsJsonAsync($"/conversations/{id}/read", new ReadConversationRequest(sent.Last().Id));
        Assert.False((await proposer.GetFromJsonAsync<MessagePage>($"/conversations/{id}/messages"))!.Items[0].IsRead);
        using var finalRead = await receiver.PostAsJsonAsync($"/conversations/{id}/read", new ReadConversationRequest(sent.Last().Id));
        Assert.Equal(0, (await receiver.GetFromJsonAsync<ConversationDto>($"/conversations/{id}"))!.UnreadCount);
        Assert.All((await Inbox(receiver)).Where(n => n.Type == "NewMessage"), n => Assert.True(n.IsRead));
        using var reply = await receiver.PostAsJsonAsync($"/conversations/{legacy.Id}/messages", new SendMessageRequest("reply"));
        Assert.Equal(HttpStatusCode.Created, reply.StatusCode);
        var ownPreview = (await receiver.GetFromJsonAsync<Page<ConversationDto>>("/conversations"))!.Items.Single(c => c.Id == id);
        Assert.Equal(new[] { "Game B" }, ownPreview.MyTitles);
        Assert.Equal("reply", ownPreview.LastMessage);
        Assert.True(ownPreview.LastMessageIsMine);
        var incoming = (await proposer.GetFromJsonAsync<ConversationDto>($"/conversations/{id}"))!;
        Assert.Equal("reply", incoming.LastMessage);
        Assert.False(incoming.LastMessageIsMine);
        Assert.Equal(1, (await proposer.GetFromJsonAsync<Unread>("/notifications/unread-count"))!.Count);
        var notice = Assert.Single(await Inbox(proposer), n => !n.IsRead);
        using var cleared = await proposer.PostAsync($"/notifications/{notice.Id}/read", null);
        Assert.Equal(0, (await proposer.GetFromJsonAsync<Unread>("/notifications/unread-count"))!.Count);
        Assert.Equal(1, (await proposer.GetFromJsonAsync<ConversationDto>($"/conversations/{id}"))!.UnreadCount);
        using var invalidCursor = await receiver.GetAsync($"/conversations/{id}/messages?limit=51");
        Assert.Equal(HttpStatusCode.BadRequest, invalidCursor.StatusCode);
        using var invalidPage = await receiver.GetAsync("/conversations?page=0");
        Assert.Equal(HttpStatusCode.BadRequest, invalidPage.StatusCode);
        // A real, authenticated third user must not read, send, or mark read.
        db.Add(new User { Id = 3, Username = "outsider", Name = "C", Lastname = "C", Email = "c@example.test", PasswordHash = "unused", IsActive = true });
        await db.SaveChangesAsync();
        using var outsider = host.CreateClient();
        await Login(outsider, db, 3);
        Assert.Empty((await outsider.GetFromJsonAsync<Page<ConversationDto>>("/conversations"))!.Items);
        using var deniedReturn = await outsider.PostAsync($"/exchanges/{exchangeId}/confirm-return", null);
        using var deniedReject = await outsider.PostAsync($"/exchanges/{exchangeId}/reject", null);
        Assert.Equal(HttpStatusCode.NotFound, deniedReturn.StatusCode);
        Assert.Equal(HttpStatusCode.NotFound, deniedReject.StatusCode);
        using var deniedGet = await outsider.GetAsync($"/conversations/{id}");
        using var deniedMessages = await outsider.GetAsync($"/conversations/{id}/messages");
        using var deniedSend = await outsider.PostAsJsonAsync($"/conversations/{id}/messages", new SendMessageRequest("forbidden"));
        using var deniedRead = await outsider.PostAsJsonAsync($"/conversations/{id}/read", new ReadConversationRequest(sent.Last().Id));
        foreach (var response in new[] { deniedGet, deniedMessages, deniedSend, deniedRead }) Assert.Equal(HttpStatusCode.NotFound, response.StatusCode);
    }

    private static async Task<IReadOnlyList<NotificationDto>> Inbox(HttpClient client)
    {
        var items = new List<NotificationDto>();
        for (var number = 1; ; number++)
        {
            var page = Assert.IsType<Page<NotificationDto>>(await client.GetFromJsonAsync<Page<NotificationDto>>($"/notifications?page={number}&pageSize=50"));
            items.AddRange(page.Items);
            if (items.Count >= page.TotalCount || page.Items.Count == 0) return items;
        }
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
