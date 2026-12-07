using Microsoft.Extensions.DependencyInjection;
using PlaySwap.Application;
using System.Net;
using System.Security.Cryptography;
using System.Text.Json;
using Microsoft.AspNetCore.Hosting;
using Microsoft.AspNetCore.Mvc.Testing;
using Xunit;

namespace PlaySwap.Tests;

public class ApiTests
{
    internal sealed class Host(string connection = "server=127.0.0.1;port=1;database=unused", IPushDelivery? push = null) : WebApplicationFactory<Program>
    {
        protected override void ConfigureWebHost(IWebHostBuilder builder)
        {
            if (push != null) builder.ConfigureServices(services => services.AddSingleton(push));
            builder.UseEnvironment("Development");
            builder.UseSetting("ConnectionStrings:SwapPlay", connection);
            builder.UseSetting("Jwt:Issuer", "test-issuer");
            builder.UseSetting("Jwt:Audience", "test-app");
            builder.UseSetting("Jwt:Key", Convert.ToBase64String(RandomNumberGenerator.GetBytes(32)));
            builder.UseSetting("Jwt:Minutes", "15");
        }
    }

    [Theory]
    [InlineData("/conversations", "GET")]
    [InlineData("/conversations/1", "GET")]
    [InlineData("/conversations/direct", "POST")]
    [InlineData("/conversations/1/messages", "GET")]
    [InlineData("/conversations/1/messages", "POST")]
    [InlineData("/conversations/1/read", "POST")]
    [InlineData("/profile", "GET")]
    [InlineData("/copies", "GET")]
    [InlineData("/exchanges", "GET")]
    [InlineData("/exchanges/1/reject", "POST")]
    [InlineData("/exchanges/1/confirm-return", "POST")]
    [InlineData("/exchanges/1/accept", "POST")]
    [InlineData("/notifications", "GET")]
    [InlineData("/notifications/1/read", "POST")]
    [InlineData("/notifications/unread-count", "GET")]
    [InlineData("/devices/push", "PUT")]
    [InlineData("/devices/push/unregister", "POST")]
    [InlineData("/consoles", "GET")]
    [InlineData("/games", "GET")]
    [InlineData("/library/copies", "GET")]
    [InlineData("/library/copies", "POST")]
    [InlineData("/library/copies/1", "DELETE")]
    [InlineData("/wishlist", "GET")]
    [InlineData("/wishlist", "POST")]
    [InlineData("/wishlist/1", "DELETE")]
    public async Task ProtectedEndpointRequiresLoginBeforeDatabaseAccess(string path, string method)
    {
        await using var host = new Host();
        using var client = host.CreateClient();
        using var response = await client.SendAsync(new HttpRequestMessage(new HttpMethod(method), path));
        Assert.Equal(HttpStatusCode.Unauthorized, response.StatusCode);
    }

    [Fact]
    public async Task SwaggerDocumentsMilestone()
    {
        await using var host = new Host();
        using var client = host.CreateClient();
        using var json = JsonDocument.Parse(await client.GetStringAsync("/swagger/v1/swagger.json"));
        var paths = json.RootElement.GetProperty("paths");
        foreach (var path in new[] { "/auth/login", "/auth/me", "/profile", "/copies", "/copies/{id}", "/copies/{id}/comparison",
            "/exchanges", "/exchanges/{id}/accept", "/exchanges/{id}/reject", "/exchanges/{id}/confirm-return", "/notifications", "/notifications/{id}/read",
            "/conversations", "/conversations/{id}", "/conversations/direct", "/conversations/{id}/messages", "/conversations/{id}/read",
            "/consoles", "/games", "/library/copies", "/library/copies/{id}", "/wishlist", "/wishlist/{gameId}" })
            Assert.True(paths.TryGetProperty(path, out _), path);
    }
}
