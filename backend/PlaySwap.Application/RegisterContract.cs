namespace PlaySwap.Application;

public record RegisterRequest(
    string? Username,
    string? Name,
    string? Lastname,
    string? Email,
    string? Password,
    string? Biography,
    decimal? Latitude,
    decimal? Longitude,
    uint[]? ConsoleIds
);

public record RegisteredUserDto(
    uint UserId
);