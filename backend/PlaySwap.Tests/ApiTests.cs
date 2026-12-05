using System.Net;
using System.Security.Cryptography;
using System.Text.Json;
using Microsoft.AspNetCore.Hosting;
using Microsoft.AspNetCore.Mvc.Testing;
using Xunit;

namespace PlaySwap.Tests;

public class ApiTests
{
    private sealed class Host : WebApplicationFactory<Program>
    {
        protected override void ConfigureWebHost(IWebHostBuilder builder)
        {
            builder.UseEnvironment("Development");
            builder.UseSetting("ConnectionStrings:SwapPlay", "server=127.0.0.1;port=1;database=unused");
            builder.UseSetting("Jwt:Issuer", "test-issuer");
            builder.UseSetting("Jwt:Audience", "test-app");
            builder.UseSetting("Jwt:Key", Convert.ToBase64String(RandomNumberGenerator.GetBytes(32)));
            builder.UseSetting("Jwt:Minutes", "15");
        }
    }

    [Theory]
    [InlineData("/copies", "GET")]
    [InlineData("/exchanges", "GET")]
    [InlineData("/exchanges/1/accept", "POST")]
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
        foreach (var path in new[] { "/auth/login", "/auth/me", "/copies", "/copies/{id}", "/copies/{id}/comparison", "/exchanges", "/exchanges/{id}/accept" })
            Assert.True(paths.TryGetProperty(path, out _), path);
    }
}
