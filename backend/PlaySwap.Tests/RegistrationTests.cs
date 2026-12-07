using System.Globalization;
using System.Net;
using System.Net.Http.Json;
using System.Text.Json;
using Microsoft.EntityFrameworkCore;
using PlaySwap.Application;
using PlaySwap.Domain;
using PlaySwap.Infrastructure;
using Testcontainers.MySql;
using Xunit;

namespace PlaySwap.Tests;

public class RegistrationTests
{
    // =========================================
    // VALID REGISTRATION DATA
    // =========================================

    private static RegisterRequest ValidRequest()
    {
        return new RegisterRequest(
            Username: "newplayer",
            Name: "Mateo",
            Lastname: "Claros",
            Email: "newplayer@example.test",
            Password: "ExamplePassword123!",
            Biography: "I like RPG games.",
            Latitude: -17.3895000m,
            Longitude: -66.1568000m,
            ConsoleIds: [1, 2]
        );
    }

    // =========================================
    // INVALID COORDINATES
    // =========================================

    [Theory]
    [InlineData(null, "0")]
    [InlineData("0", null)]
    [InlineData("91", "0")]
    [InlineData("-91", "0")]
    [InlineData("0", "181")]
    [InlineData("0", "-181")]
    public async Task RegisterRejectsInvalidCoordinates(
        string? latitude,
        string? longitude)
    {
        static decimal? Parse(string? value)
        {
            return value == null
                ? null
                : decimal.Parse(
                    value,
                    CultureInfo.InvariantCulture);
        }

        await using var host = new ApiTests.Host();

        using var client = host.CreateClient();

        var request = ValidRequest() with
        {
            Latitude = Parse(latitude),
            Longitude = Parse(longitude)
        };

        using var response =
            await client.PostAsJsonAsync(
                "/auth/register",
                request);

        Assert.Equal(
            HttpStatusCode.BadRequest,
            response.StatusCode);
    }

    // =========================================
    // INVALID USERNAME
    // =========================================

    [Theory]
    [InlineData("")]
    [InlineData(" ")]
    [InlineData("ab")]
    public async Task RegisterRejectsInvalidUsername(
        string username)
    {
        await using var host = new ApiTests.Host();

        using var client = host.CreateClient();

        var request = ValidRequest() with
        {
            Username = username
        };

        using var response =
            await client.PostAsJsonAsync(
                "/auth/register",
                request);

        Assert.Equal(
            HttpStatusCode.BadRequest,
            response.StatusCode);
    }

    // =========================================
    // INVALID EMAIL
    // =========================================

    [Theory]
    [InlineData("")]
    [InlineData("invalid-email")]
    [InlineData("player@")]
    public async Task RegisterRejectsInvalidEmail(
        string email)
    {
        await using var host = new ApiTests.Host();

        using var client = host.CreateClient();

        var request = ValidRequest() with
        {
            Email = email
        };

        using var response =
            await client.PostAsJsonAsync(
                "/auth/register",
                request);

        Assert.Equal(
            HttpStatusCode.BadRequest,
            response.StatusCode);
    }

    // =========================================
    // INVALID PASSWORD
    // =========================================

    [Theory]
    [InlineData("")]
    [InlineData("123")]
    [InlineData("1234567")]
    public async Task RegisterRejectsInvalidPassword(
        string password)
    {
        await using var host = new ApiTests.Host();

        using var client = host.CreateClient();

        var request = ValidRequest() with
        {
            Password = password
        };

        using var response =
            await client.PostAsJsonAsync(
                "/auth/register",
                request);

        Assert.Equal(
            HttpStatusCode.BadRequest,
            response.StatusCode);
    }

    // =========================================
    // INVALID CONSOLE IDENTIFIER
    // =========================================

    [Fact]
    public async Task RegisterRejectsZeroConsoleId()
    {
        await using var host = new ApiTests.Host();

        using var client = host.CreateClient();

        var request = ValidRequest() with
        {
            ConsoleIds = [0]
        };

        using var response =
            await client.PostAsJsonAsync(
                "/auth/register",
                request);

        Assert.Equal(
            HttpStatusCode.BadRequest,
            response.StatusCode);
    }

    // =========================================
    // SWAGGER DOCUMENTATION
    // =========================================

    [Fact]
    public async Task SwaggerDocumentsRegistrationEndpoints()
    {
        await using var host = new ApiTests.Host();

        using var client = host.CreateClient();

        using var json = JsonDocument.Parse(
            await client.GetStringAsync(
                "/swagger/v1/swagger.json"));

        var paths = json.RootElement
            .GetProperty("paths");

        Assert.True(
            paths.TryGetProperty(
                "/auth/register",
                out var register));

        Assert.True(
            register.TryGetProperty(
                "post",
                out _));

        Assert.True(
            paths.TryGetProperty(
                "/auth/consoles",
                out var consoles));

        Assert.True(
            consoles.TryGetProperty(
                "get",
                out _));
    }

    // =========================================
    // MYSQL INTEGRATION TEST
    // =========================================

    [Fact]
    [Trait("Category", "MySQL9")]
    public async Task RegistrationPersistsProfileAndCoordinates()
    {
        var schemaPath = Path.Combine(
            AppContext.BaseDirectory,
            "DATABASE.txt");

        var schema = await File.ReadAllBytesAsync(
            schemaPath);

        await using var mysql =
            new MySqlBuilder("mysql:9")
                .WithDatabase("SwapPlayDB")
                .WithResourceMapping(
                    schema,
                    "/docker-entrypoint-initdb.d/01-schema.sql")
                .Build();

        await mysql.StartAsync();

        var connection = mysql.GetConnectionString();

        var options =
            new DbContextOptionsBuilder<SwapDb>()
                .UseMySQL(connection)
                .Options;

        await using var db = new SwapDb(options);

        // Insert test consoles.

        await db.Database.ExecuteSqlRawAsync(
            """
            INSERT INTO Console
                (Id, Name, Manufacturer)
            VALUES
                (1, 'PlayStation 5', 'Sony'),
                (2, 'PlayStation 4', 'Sony')
            """);

        await using var host =
            new ApiTests.Host(connection);

        using var client = host.CreateClient();

        var request = ValidRequest();

        // =====================================
        // PUBLIC CONSOLE CATALOG
        // =====================================

        using var catalog =
            await client.GetAsync("/auth/consoles");

        Assert.Equal(
            HttpStatusCode.OK,
            catalog.StatusCode);

        // =====================================
        // REJECT NONEXISTENT CONSOLE
        // =====================================

        using var invalidConsoleResponse =
            await client.PostAsJsonAsync(
                "/auth/register",
                request with
                {
                    ConsoleIds = [999]
                });

        Assert.Equal(
            HttpStatusCode.BadRequest,
            invalidConsoleResponse.StatusCode);

        Assert.Empty(
            await db.Set<User>().ToListAsync());

        // =====================================
        // SUCCESSFUL REGISTRATION
        // =====================================

        using var registerResponse =
            await client.PostAsJsonAsync(
                "/auth/register",
                request);

        Assert.Equal(
            HttpStatusCode.Created,
            registerResponse.StatusCode);

        var result = await registerResponse
            .Content
            .ReadFromJsonAsync<RegisteredUserDto>();

        Assert.NotNull(result);

        Assert.True(result!.UserId > 0);

        // =====================================
        // VERIFY STORED USER
        // =====================================

        var user = await db.Set<User>()
            .AsNoTracking()
            .SingleAsync(
                u => u.Id == result.UserId);

        Assert.Equal(
            request.Username,
            user.Username);

        Assert.Equal(
            request.Name,
            user.Name);

        Assert.Equal(
            request.Lastname,
            user.Lastname);

        Assert.Equal(
            request.Email,
            user.Email);

        Assert.Equal(
            request.Biography,
            user.Biography);

        Assert.Equal(
            request.Latitude,
            user.Latitude);

        Assert.Equal(
            request.Longitude,
            user.Longitude);

        Assert.True(user.IsActive);

        Assert.Equal(0m, user.Rating);

        // =====================================
        // VERIFY PASSWORD HASH
        // =====================================

        Assert.False(
            string.IsNullOrWhiteSpace(
                user.PasswordHash));

        Assert.NotEqual(
            request.Password,
            user.PasswordHash);

        // =====================================
        // VERIFY SELECTED CONSOLES
        // =====================================

        var consoles = await db.Set<UserConsoles>()
            .AsNoTracking()
            .Where(c => c.UserId == user.Id)
            .OrderBy(c => c.ConsoleId)
            .ToListAsync();

        Assert.Equal(2, consoles.Count);

        Assert.Equal(
            new uint[] { 1, 2 },
            consoles
                .Select(c => c.ConsoleId)
                .ToArray());

        Assert.True(consoles[0].IsPrimary);

        Assert.False(consoles[1].IsPrimary);

        Assert.Single(consoles, c => c.IsPrimary);

        // =====================================
        // REJECT DUPLICATE EMAIL
        // =====================================

        using var duplicateEmailResponse =
            await client.PostAsJsonAsync(
                "/auth/register",
                request with
                {
                    Username = "anotherplayer"
                });

        Assert.Equal(
            HttpStatusCode.Conflict,
            duplicateEmailResponse.StatusCode);

        // =====================================
        // REJECT DUPLICATE USERNAME
        // =====================================

        using var duplicateUsernameResponse =
            await client.PostAsJsonAsync(
                "/auth/register",
                request with
                {
                    Email = "another@example.test"
                });

        Assert.Equal(
            HttpStatusCode.Conflict,
            duplicateUsernameResponse.StatusCode);

        // =====================================
        // VERIFY LOGIN AFTER REGISTRATION
        // =====================================

        using var loginResponse =
            await client.PostAsJsonAsync(
                "/auth/login",
                new
                {
                    request.Email,
                    request.Password
                });

        Assert.Equal(
            HttpStatusCode.OK,
            loginResponse.StatusCode);

        // =====================================
        // REGISTRATION WITHOUT LOCATION
        // =====================================

        var noLocationRequest = request with
        {
            Username = "nolocationplayer",
            Email = "nolocation@example.test",
            Latitude = null,
            Longitude = null,
            ConsoleIds = []
        };

        using var noLocationResponse =
            await client.PostAsJsonAsync(
                "/auth/register",
                noLocationRequest);

        Assert.Equal(
            HttpStatusCode.Created,
            noLocationResponse.StatusCode);

        var noLocationResult =
            await noLocationResponse.Content
                .ReadFromJsonAsync<RegisteredUserDto>();

        Assert.NotNull(noLocationResult);

        var noLocationUser = await db.Set<User>()
            .AsNoTracking()
            .SingleAsync(
                u => u.Id == noLocationResult!.UserId);

        Assert.Null(noLocationUser.Latitude);

        Assert.Null(noLocationUser.Longitude);

        // =====================================
        // VERIFY TOTAL USERS
        // =====================================

        Assert.Equal(
            2,
            await db.Set<User>().CountAsync());
    }
}