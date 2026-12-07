namespace PlaySwap.Domain;

public sealed class User
{
    public uint Id { get; set; }
    public string Username { get; set; } = "";
    public string Name { get; set; } = "";
    public string Lastname { get; set; } = "";
    public string Email { get; set; } = "";
    public string PasswordHash { get; set; } = "";
    public decimal? Latitude { get; set; }
    public decimal? Longitude { get; set; }
    public decimal Rating { get; set; }
    public string? Biography { get; set; }
    public string? Picture { get; set; }
    public DateTime CreatedAt { get; set; }
    public bool IsActive { get; set; }
}

public sealed class Console
{
    public uint Id { get; set; }
    public string Name { get; set; } = "";
    public string Manufacturer { get; set; } = "";
    public string? Generation { get; set; }
    public string? Description { get; set; }
    public string? Picture { get; set; }
    public ushort? ReleaseYear { get; set; }
}

public sealed class Game
{
    public uint Id { get; set; }
    public string Name { get; set; } = "";
    public string? Description { get; set; }
    public string? Picture { get; set; }
    public DateOnly? ReleaseDate { get; set; }
    public string? Publisher { get; set; }
    public string? Developer { get; set; }
    public string? AgeRating { get; set; }
    public ushort? MaxPlayers { get; set; }
    public bool IsMultiplayer { get; set; }
}

public sealed class GameConsoleCompatibility
{
    public uint GameId { get; set; }
    public uint ConsoleId { get; set; }
    public string CompatibilityType { get; set; } = "";
    public string? Notes { get; set; }
}

public sealed class UserConsoles
{
    public uint UserId { get; set; }
    public uint ConsoleId { get; set; }
    public bool IsPrimary { get; set; }
    public DateTime CreatedAt { get; set; }
}

public sealed class GameCopy
{
    public uint Id { get; set; }
    public uint UserId { get; set; }
    public uint GameId { get; set; }
    public uint ConsoleId { get; set; }
    public string? EditionName { get; set; }
    public string Condition { get; set; } = "";
    public string? Description { get; set; }
    public string? Picture { get; set; }
    public string ListingStatus { get; set; } = "";
    public DateTime CreatedAt { get; set; }
    public DateTime? UpdatedAt { get; set; }
}

public sealed class UserWishlist
{
    public uint Id { get; set; }
    public uint UserId { get; set; }
    public uint GameId { get; set; }
    public DateTime CreatedAt { get; set; }
}

public sealed class Exchange
{
    public uint Id { get; set; }
    public uint ProposerUserId { get; set; }
    public uint ReceiverUserId { get; set; }
    public string Status { get; set; } = "";
    public string? Message { get; set; }
    public DateTime? StartDate { get; set; }
    public DateTime? DueDate { get; set; }
    public DateTime CreatedAt { get; set; }
    public DateTime? UpdatedAt { get; set; }
    public DateTime? CompletedAt { get; set; }
}

public sealed class ExchangeItems
{
    public uint Id { get; set; }
    public uint ExchangeId { get; set; }
    public uint GameCopyId { get; set; }
    public uint OfferedByUserId { get; set; }
}

public sealed class Review
{
    public uint Id { get; set; }
    public uint ExchangeId { get; set; }
    public uint ReviewerUserId { get; set; }
    public uint ReviewedUserId { get; set; }
    public byte Rating { get; set; }
    public string? Comment { get; set; }
    public DateTime CreatedAt { get; set; }
}

public sealed class Conversation
{
    public uint Id { get; set; }
    public uint Participant1UserId { get; set; }
    public uint Participant2UserId { get; set; }
    public uint? ExchangeId { get; set; }
    public DateTime CreatedAt { get; set; }
}

public sealed class Message
{
    public uint Id { get; set; }
    public uint ConversationId { get; set; }
    public uint SenderUserId { get; set; }
    public string Content { get; set; } = "";
    public DateTime SentAt { get; set; }
    public bool IsRead { get; set; }
}

public sealed class Notification
{
    public uint Id { get; set; }
    public uint UserId { get; set; }
    public string Title { get; set; } = "";
    public string Message { get; set; } = "";
    public string Type { get; set; } = "";
    public uint? ReferenceId { get; set; }
    public bool IsRead { get; set; }
    public DateTime CreatedAt { get; set; }
}
