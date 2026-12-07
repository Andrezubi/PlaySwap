using System.IdentityModel.Tokens.Jwt;
using System.Net.Mail;
using System.Security.Claims;
using System.Text;
using System.Threading.RateLimiting;
using Microsoft.AspNetCore.Authentication.JwtBearer;
using Microsoft.AspNetCore.Identity;
using Microsoft.EntityFrameworkCore;
using Microsoft.IdentityModel.Tokens;
using Microsoft.OpenApi.Models;
using MySql.Data.MySqlClient;
using PlaySwap.Application;
using PlaySwap.Domain;
using PlaySwap.Infrastructure;

var builder = WebApplication.CreateBuilder(args);

string Required(string key) =>
    builder.Configuration[key]
    ?? throw new InvalidOperationException($"Configure {key}.");

var connection = Required("ConnectionStrings:SwapPlay");

builder.Services.AddDbContext<SwapDb>(
    o => o.UseMySQL(connection));

builder.Services.AddScoped<IExchangeService, ExchangeService>();
builder.Services.AddScoped<ILibraryService, LibraryService>();
builder.Services.AddScoped<IChatService, ChatService>();
builder.Services.AddScoped<
    IPasswordHasher<User>,
    PasswordHasher<User>>();
var issuer = Required("Jwt:Issuer");
var audience = Required("Jwt:Audience");

var secret = Encoding.UTF8.GetBytes(
    Required("Jwt:Key"));

if (secret.Length < 32 ||
    !int.TryParse(Required("Jwt:Minutes"), out var minutes) ||
    minutes is < 1 or > 1440)
{
    throw new InvalidOperationException(
        "Invalid JWT configuration.");
}

var key = new SymmetricSecurityKey(secret);

builder.Services
    .AddAuthentication(
        JwtBearerDefaults.AuthenticationScheme)
    .AddJwtBearer(o =>
    {
        o.MapInboundClaims = false;

        o.TokenValidationParameters = new()
        {
            ValidateIssuerSigningKey = true,
            IssuerSigningKey = key,

            ValidateIssuer = true,
            ValidIssuer = issuer,

            ValidateAudience = true,
            ValidAudience = audience,

            ValidateLifetime = true,
            ClockSkew = TimeSpan.Zero,

            ValidAlgorithms =
                [SecurityAlgorithms.HmacSha256]
        };
    });

builder.Services.AddAuthorization();
builder.Services.AddProblemDetails();

builder.Services.AddRateLimiter(o =>
{
    o.RejectionStatusCode = 429;

    o.AddPolicy("login", ctx =>
        RateLimitPartition.GetFixedWindowLimiter(
            ctx.Connection.RemoteIpAddress?.ToString()
            ?? "local",
            _ => new FixedWindowRateLimiterOptions
            {
                PermitLimit = 20,
                Window = TimeSpan.FromMinutes(1)
            }));

    o.AddPolicy("register", ctx =>
        RateLimitPartition.GetFixedWindowLimiter(
            ctx.Connection.RemoteIpAddress?.ToString()
            ?? "local",
            _ => new FixedWindowRateLimiterOptions
            {
                PermitLimit = 10,
                Window = TimeSpan.FromMinutes(1)
            }));
});

builder.Services.AddEndpointsApiExplorer();

builder.Services.AddSwaggerGen(o =>
{
    o.AddSecurityDefinition(
        "Bearer",
        new OpenApiSecurityScheme
        {
            Type = SecuritySchemeType.Http,
            Scheme = "bearer",
            BearerFormat = "JWT"
        });
});
var pushProject = builder.Configuration["Push:ProjectId"];
var pushEnvironment = builder.Configuration["Push:Environment"];
if (!string.IsNullOrWhiteSpace(pushProject) && !string.IsNullOrWhiteSpace(pushEnvironment))
{
    builder.Services.AddSingleton(provider =>
    {
        var firebase = new Lazy<(Google.Cloud.Firestore.FirestoreDb Store, FirebaseAdmin.Messaging.FirebaseMessaging Messaging)>(() =>
        {
            var credential = Google.Apis.Auth.OAuth2.GoogleCredential.GetApplicationDefault();
            var store = new Google.Cloud.Firestore.FirestoreDbBuilder
            {
                ProjectId = pushProject,
                Credential = credential
            }.Build();
            var app = FirebaseAdmin.FirebaseApp.Create(new FirebaseAdmin.AppOptions
            {
                ProjectId = pushProject,
                Credential = credential
            }, $"playswap-push-{Guid.NewGuid():N}");
            return (store, FirebaseAdmin.Messaging.FirebaseMessaging.GetMessaging(app));
        });
        return new FirebasePush(firebase, pushEnvironment, provider.GetRequiredService<ILogger<FirebasePush>>());
    });
    builder.Services.AddSingleton<IPushDelivery>(provider => provider.GetRequiredService<FirebasePush>());
}
var app = builder.Build();

// =========================================
// DEMO DATA
// =========================================

if (args.Contains("--seed-demo"))
{
    if (!app.Environment.IsDevelopment())
    {
        throw new InvalidOperationException(
            "Development environment required.");
    }

    using var scope = app.Services.CreateScope();

    await DemoUsers.Seed(
        scope.ServiceProvider,
        Required("Demo:PasswordA"),
        Required("Demo:PasswordB"));

    return;
}

// =========================================
// MIDDLEWARE
// =========================================

app.UseExceptionHandler();
app.UseStatusCodePages();

if (app.Environment.IsDevelopment())
{
    app.UseSwagger();
    app.UseSwaggerUI();
}

app.UseRateLimiter();
app.UseAuthentication();
app.UseAuthorization();

app.Use(async (ctx, next) =>
{
    try
    {
        await next();
    }
    catch (RuleException ex)
    {
        await Results.Problem(
            statusCode: ex.Status,
            title: ex.Message
        ).ExecuteAsync(ctx);
    }
});

// =========================================
// LOGIN
// =========================================

app.MapPost("/auth/login", async (
    LoginRequest request,
    SwapDb db,
    IPasswordHasher<User> hasher) =>
{
    if (string.IsNullOrWhiteSpace(request.Email) ||
        request.Email.Length > 150 ||
        string.IsNullOrEmpty(request.Password) ||
        request.Password.Length > 512)
    {
        return Results.BadRequest();
    }

    var email = request.Email.Trim();

    var user = await db.Set<User>()
        .AsNoTracking()
        .SingleOrDefaultAsync(
            u => u.Email == email && u.IsActive);

    if (user == null ||
        hasher.VerifyHashedPassword(
            user,
            user.PasswordHash,
            request.Password
        ) == PasswordVerificationResult.Failed)
    {
        return Results.Unauthorized();
    }

    var jwt = new JwtSecurityToken(
        issuer,
        audience,
        [new Claim("sub", user.Id.ToString())],
        expires: DateTime.UtcNow.AddMinutes(minutes),
        signingCredentials: new SigningCredentials(
            key,
            SecurityAlgorithms.HmacSha256));

    return Results.Ok(
        new SessionDto(
            new JwtSecurityTokenHandler().WriteToken(jwt),
            user.Id));

})
.RequireRateLimiting("login")
.Produces<SessionDto>()
.ProducesProblem(401);

// =========================================
// REGISTRATION
// =========================================

app.MapPost("/auth/register", async (
    RegisterRequest request,
    SwapDb db,
    IPasswordHasher<User> hasher) =>
{
    // Normalize profile data.

    var username = request.Username?.Trim() ?? "";
    var name = request.Name?.Trim() ?? "";
    var lastname = request.Lastname?.Trim() ?? "";
    var email = request.Email?.Trim() ?? "";
    var biography = request.Biography?.Trim();

    // Validate required profile fields.

    if (username.Length is < 3 or > 30 ||
        name.Length is < 1 or > 60 ||
        lastname.Length is < 1 or > 60 ||
        email.Length is < 1 or > 150)
    {
        return Results.Problem(
            statusCode: 400,
            title: "Invalid profile data.");
    }

    // Validate email.

    if (!MailAddress.TryCreate(email, out var address) ||
        address.Address != email)
    {
        return Results.Problem(
            statusCode: 400,
            title: "Invalid email address.");
    }

    // Validate password.

    if (string.IsNullOrWhiteSpace(request.Password) ||
        request.Password.Length is < 8 or > 512)
    {
        return Results.Problem(
            statusCode: 400,
            title: "Password must contain between 8 and 512 characters.");
    }

    // Validate biography.

    if (biography?.Length > 500)
    {
        return Results.Problem(
            statusCode: 400,
            title: "Biography must not exceed 500 characters.");
    }

    // Coordinates are optional, but both must be present
    // when a location is selected.

    if (request.Latitude.HasValue !=
        request.Longitude.HasValue)
    {
        return Results.Problem(
            statusCode: 400,
            title: "Latitude and longitude must be provided together.");
    }

    // Validate geographic coordinate ranges.

    if (request.Latitude is < -90 or > 90 ||
        request.Longitude is < -180 or > 180)
    {
        return Results.Problem(
            statusCode: 400,
            title: "Invalid geographic coordinates.");
    }

    // Validate selected consoles.

    var selectedConsoleIds =
        request.ConsoleIds ?? Array.Empty<uint>();

    if (selectedConsoleIds.Length > 100 ||
        selectedConsoleIds.Any(id => id == 0))
    {
        return Results.Problem(
            statusCode: 400,
            title: "Invalid console selection.");
    }

    var consoleIds = selectedConsoleIds
        .Distinct()
        .ToArray();

    // Verify that all selected consoles exist.

    if (consoleIds.Length > 0)
    {
        var existingConsoles = await db
            .Set<PlaySwap.Domain.Console>()
            .CountAsync(c => consoleIds.Contains(c.Id));

        if (existingConsoles != consoleIds.Length)
        {
            return Results.Problem(
                statusCode: 400,
                title: "Unknown console.");
        }
    }

    // Check for duplicate usernames and emails.

    if (await db.Set<User>().AnyAsync(
        u => u.Email == email ||
             u.Username == username))
    {
        return Results.Problem(
            statusCode: 409,
            title: "Email or username already registered.");
    }

    var now = DateTime.UtcNow;

    // Create the new user.

    var user = new User
    {
        Username = username,
        Name = name,
        Lastname = lastname,
        Email = email,

        Biography = string.IsNullOrWhiteSpace(biography)
            ? null
            : biography,

        Latitude = request.Latitude.HasValue
            ? decimal.Round(request.Latitude.Value, 7)
            : null,

        Longitude = request.Longitude.HasValue
            ? decimal.Round(request.Longitude.Value, 7)
            : null,

        Rating = 0,
        CreatedAt = now,
        IsActive = true
    };

    // Store a password hash, never the original password.

    user.PasswordHash = hasher.HashPassword(
        user,
        request.Password);

    // Save user and consoles in a single transaction.

    await using var transaction =
        await db.Database.BeginTransactionAsync();

    try
    {
        db.Set<User>().Add(user);

        await db.SaveChangesAsync();

        // The first selected console becomes primary.

        if (consoleIds.Length > 0)
        {
            var userConsoles = consoleIds
                .Select((consoleId, index) =>
                    new UserConsoles
                    {
                        UserId = user.Id,
                        ConsoleId = consoleId,
                        IsPrimary = index == 0,
                        CreatedAt = now
                    })
                .ToArray();

            db.Set<UserConsoles>()
                .AddRange(userConsoles);

            await db.SaveChangesAsync();
        }

        await transaction.CommitAsync();
    }
    catch (DbUpdateException ex)
        when (ex.InnerException is MySqlException
        {
            Number: 1062
        })
    {
        await transaction.RollbackAsync();

        return Results.Problem(
            statusCode: 409,
            title: "Email or username already registered.");
    }

    return Results.Json(
        new RegisteredUserDto(user.Id),
        statusCode: 201);

})
.AllowAnonymous()
.RequireRateLimiting("register")
.Produces<RegisteredUserDto>(201)
.ProducesProblem(400)
.ProducesProblem(409)
.ProducesProblem(429);

// =========================================
// PUBLIC CONSOLE CATALOG FOR REGISTRATION
// =========================================

app.MapGet("/auth/consoles",
    (ILibraryService service) => service.Consoles())
    .AllowAnonymous()
    .Produces<IReadOnlyList<ConsoleDto>>();

// =========================================
// AUTHENTICATED USER
// =========================================

static uint Actor(ClaimsPrincipal user) =>
    uint.TryParse(
        user.FindFirstValue("sub"),
        out var id) && id > 0
            ? id
            : throw new RuleException(
                401,
                "Invalid identity.");

var api = app.MapGroup("").RequireAuthorization();

// =========================================
// AUTH ME
// =========================================

api.MapGet("/auth/me", async (
    ClaimsPrincipal principal,
    SwapDb db) =>
{
    var actor = Actor(principal);

    var me = await db.Set<User>()
        .Where(u => u.Id == actor && u.IsActive)
        .Select(u => new
        {
            Name = u.Name + " " + u.Lastname
        })
        .SingleOrDefaultAsync();

    return me == null
        ? Results.Unauthorized()
        : Results.Ok(me);
});

// =========================================
// PROFILE
// =========================================

api.MapGet("/profile", async (
    ClaimsPrincipal principal,
    SwapDb db) =>
{
    var actor = Actor(principal);

    var profile = await db.Set<User>()
        .Where(u => u.Id == actor && u.IsActive)
        .Select(u => new
        {
            Name = u.Name + " " + u.Lastname,

            u.Rating,

            Reviews = db.Set<Review>().Count(
                r => r.ReviewedUserId == actor),

            Available = db.Set<GameCopy>().Count(
                c => c.UserId == actor &&
                     c.ListingStatus == "Available"),

            Wished = db.Set<UserWishlist>().Count(
                w => w.UserId == actor),

            Completed = db.Set<Exchange>().Count(
                e => e.Status == "Completed" &&
                     (e.ProposerUserId == actor ||
                      e.ReceiverUserId == actor))
        })
        .SingleOrDefaultAsync();

    if (profile == null)
    {
        return Results.Unauthorized();
    }

    var consoles = await (
        from link in db.Set<UserConsoles>()

        join console in db.Set<PlaySwap.Domain.Console>()
            on link.ConsoleId equals console.Id

        where link.UserId == actor

        orderby link.IsPrimary descending,
                console.Name

        select console.Name

    ).ToArrayAsync();

    return Results.Ok(
        new ProfileDto(
            profile.Name,
            profile.Rating,
            profile.Reviews,
            profile.Available,
            profile.Wished,
            profile.Completed,
            consoles));

}).Produces<ProfileDto>();
// =========================================
// GAME COPIES
// =========================================

api.MapGet("/copies/{id:long}/comparison", (uint id, ClaimsPrincipal user, IExchangeService service) =>
    service.Comparison(Actor(user), id));
api.MapGet("/copies", (IExchangeService service, ClaimsPrincipal user, string? scope, string? q, string? console, int? page, int? pageSize) =>
    service.Copies(Actor(user), scope ?? "others", q, page ?? 1, pageSize ?? 20, console));
api.MapGet("/copies/{id:long}", (uint id, IExchangeService service) => service.Copy(id));

// =========================================
// EXCHANGES
// =========================================

api.MapPost("/exchanges", async (Proposal request, ClaimsPrincipal user, IExchangeService service) =>
    Results.Json(await service.Propose(Actor(user), request), statusCode: 201)).Produces<CreatedExchange>(201);
api.MapGet("/exchanges", (IExchangeService service, ClaimsPrincipal user, string? tab, int? page, int? pageSize, uint? counterpartId) =>
    service.List(Actor(user), tab ?? "pending", page ?? 1, pageSize ?? 20, counterpartId));
api.MapPost("/exchanges/{id:long}/accept", async (uint id, IExchangeService service, ClaimsPrincipal user) => {
    await service.Accept(Actor(user), id);

    return Results.NoContent();
});
api.MapPost("/exchanges/{id:long}/reject", async (uint id, IExchangeService service, ClaimsPrincipal user) => {
    await service.Reject(Actor(user), id);
    return Results.NoContent();
});
api.MapPost("/exchanges/{id:long}/confirm-return", async (uint id, IExchangeService service, ClaimsPrincipal user) => {
    await service.ConfirmReturn(Actor(user), id);
    return Results.NoContent();
});

// =========================================
// NOTIFICATIONS
// =========================================

api.MapGet("/notifications/unread-count", async (ClaimsPrincipal user, SwapDb db) =>
{
    var actor = Actor(user);
    var count = await db.Set<Notification>().CountAsync(item => item.UserId == actor && !item.IsRead);
    return new { count };
});
api.MapGet("/notifications", async (
    ClaimsPrincipal user,
    SwapDb db,
    int? page,
    int? pageSize) =>
{
    var actor = Actor(user);
    var number = page ?? 1;
    var size = pageSize ?? 20;

    if (number < 1 ||
        size is < 1 or > 50 ||
        (long)(number - 1) * size > int.MaxValue)
    {
        throw new RuleException(
            400,
            "Invalid pagination.");
    }

    var query = db.Set<Notification>()
        .AsNoTracking()
        .Where(item => item.UserId == actor);

    var total = await query.CountAsync();

    var items = await query
        .OrderByDescending(item => item.Id)
        .Skip((number - 1) * size)
        .Take(size)
        .Select(item => new NotificationDto(
            item.Id,
            item.Type,
            item.ReferenceId,
            item.IsRead,
            item.CreatedAt))
        .ToListAsync();

    return new Page<NotificationDto>(
        items,
        number,
        size,
        total);
});

api.MapPost("/notifications/{id:long}/read",
    async (
        uint id,
        ClaimsPrincipal user,
        SwapDb db) =>
{
    var actor = Actor(user);

    var item = await db.Set<Notification>()
        .SingleOrDefaultAsync(
            item => item.Id == id &&
                    item.UserId == actor)
        ?? throw new RuleException(
            404,
            "Notification not found.");

    if (!item.IsRead)
    {
        item.IsRead = true;

        await db.SaveChangesAsync();
    }

    return Results.NoContent();
});

// =========================================
// CONSOLES
// =========================================

api.MapGet("/consoles",
    (ILibraryService service) => service.Consoles())
    .Produces<IReadOnlyList<ConsoleDto>>();

// =========================================
// GAMES
// =========================================

api.MapGet("/games",
    (
        ILibraryService service,
        string? q,
        uint? consoleId,
        int? page,
        int? pageSize
    ) => service.Games(
        q,
        consoleId,
        page ?? 1,
        pageSize ?? 20))
    .Produces<Page<CatalogGameDto>>();

// =========================================
// LIBRARY
// =========================================

api.MapGet("/library/copies",
    (
        ILibraryService service,
        ClaimsPrincipal user,
        int? page,
        int? pageSize
    ) => service.OwnedCopies(
        Actor(user),
        page ?? 1,
        pageSize ?? 20))
    .Produces<Page<OwnedCopyDto>>();

api.MapPost("/library/copies", async (
    CreateCopyRequest request,
    ClaimsPrincipal user,
    ILibraryService service) =>
{
    return Results.Json(
        await service.AddCopy(
            Actor(user),
            request),
        statusCode: 201);

}).Produces<OwnedCopyDto>(201);

api.MapDelete("/library/copies/{id:long}",
    async (
        uint id,
        ClaimsPrincipal user,
        ILibraryService service) =>
{
    await service.RemoveCopy(Actor(user), id);

    return Results.NoContent();
});

// =========================================
// WISHLIST
// =========================================

api.MapGet("/wishlist",
    (
        ILibraryService service,
        ClaimsPrincipal user,
        int? page,
        int? pageSize
    ) => service.Wishlist(
        Actor(user),
        page ?? 1,
        pageSize ?? 20))
    .Produces<Page<WishlistItemDto>>();

api.MapPost("/wishlist", async (
    AddWishlistRequest request,
    ClaimsPrincipal user,
    ILibraryService service) =>
{
    return Results.Json(
        await service.AddWishlist(
            Actor(user),
            request.GameId),
        statusCode: 201);

}).Produces<WishlistItemDto>(201);

api.MapDelete("/wishlist/{gameId:long}",
    async (
        uint gameId,
        ClaimsPrincipal user,
        ILibraryService service) =>
{
    await service.RemoveWishlist(
        Actor(user),
        gameId);

    return Results.NoContent();
});
// =========================================
// CONVERSATIONS & PUSH
// =========================================

api.MapGet("/conversations", (ClaimsPrincipal user, IChatService service, int? page, int? pageSize, uint? exchangeId) =>
    service.List(Actor(user), page ?? 1, pageSize ?? 20, exchangeId)).Produces<Page<ConversationDto>>();
api.MapGet("/conversations/{id:long}", (uint id, ClaimsPrincipal user, IChatService service) =>
    service.Get(Actor(user), id)).Produces<ConversationDto>().ProducesProblem(404);
api.MapPost("/conversations/direct", (DirectConversationRequest request, ClaimsPrincipal user, IChatService service) =>
    service.Direct(Actor(user), request.UserId)).Produces<ConversationDto>().ProducesProblem(400).ProducesProblem(404);
api.MapGet("/conversations/{id:long}/messages", (uint id, ClaimsPrincipal user, IChatService service, uint? beforeMessageId, int? limit) =>
    service.Messages(Actor(user), id, beforeMessageId, limit ?? 20)).Produces<MessagePage>().ProducesProblem(404);
api.MapPost("/conversations/{id:long}/messages", async (uint id, SendMessageRequest request, ClaimsPrincipal user, IChatService service) =>
    Results.Json(await service.Send(Actor(user), id, request.Content), statusCode: 201))
    .Produces<MessageDto>(201).ProducesProblem(400).ProducesProblem(404);
api.MapPost("/conversations/{id:long}/read", async (uint id, ReadConversationRequest request, ClaimsPrincipal user, IChatService service) => {
    await service.Read(Actor(user), id, request.ThroughMessageId);
    return Results.NoContent();
}).Produces(204).ProducesProblem(404);
api.MapPut("/devices/push", async (PushToken request, ClaimsPrincipal user, IServiceProvider services) =>
{
    if (!ValidPushToken(request.Token)) return Results.BadRequest();
    if (services.GetService<FirebasePush>() is not { } push) return Results.StatusCode(503);
    await push.Register(Actor(user), request.Token);
    return Results.NoContent();
});
api.MapPost("/devices/push/unregister", async (PushToken request, ClaimsPrincipal user, IServiceProvider services) =>
{
    if (!ValidPushToken(request.Token)) return Results.BadRequest();
    if (services.GetService<FirebasePush>() is not { } push) return Results.StatusCode(503);
    await push.Remove(Actor(user), request.Token);
    return Results.NoContent();
});
static bool ValidPushToken(string token) => token is { Length: >= 10 and <= 4096 } && !token.Any(char.IsWhiteSpace);
await app.RunAsync();

internal sealed record PushToken(string Token);

public partial class Program { }
