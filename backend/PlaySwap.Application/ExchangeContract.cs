using PlaySwap.Domain;

namespace PlaySwap.Application;

public record LoginRequest(string Email, string Password);
public record SessionDto(string Token, uint UserId);
public record Proposal(uint ReceiverUserId, uint[] OfferedCopyIds, uint[] RequestedCopyIds,
    DateTimeOffset? StartDate, DateTimeOffset? DueDate, string? Message);
public record CreatedExchange(uint Id);
public record NotificationDto(uint Id, string Type, uint? ReferenceId, bool IsRead, DateTime CreatedAt);
public sealed class CopyDto
{
    public uint Id { get; init; }
    public uint OwnerId { get; init; }
    public uint GameId { get; init; }
    public required string OwnerName { get; init; }
    public required string Title { get; init; }
    public required string Console { get; init; }
    public string? MatchType { get; init; }
}
public record ProfileDto(string Name, decimal Rating, int ReviewCount, int Available, int Wished, int Completed, string[] Consoles);
public record ComparisonDto(CopyDto Target, CopyDto[] TheirCopies, string[] OwnWishlist, string[] TheirWishlist, int Compatibility);
public record ExchangeDto(uint Id, string Status, uint ProposerUserId, uint ReceiverUserId, string Counterpart,
    string[] OfferedTitles, string[] RequestedTitles, DateTime? StartDate, DateTime? DueDate, bool CanAccept, bool ReturnConfirmedByMe);
public record Page<T>(IReadOnlyList<T> Items, [property: System.Text.Json.Serialization.JsonPropertyName("page")] int PageNumber, int PageSize, int TotalCount);
public interface IExchangeService
{
    Task<Page<CopyDto>> Copies(uint actor, string scope, string? q, int page, int size, string? console = null);
    Task<CopyDto> Copy(uint id);
    Task<ComparisonDto> Comparison(uint actor, uint id);
    Task<CreatedExchange> Propose(uint actor, Proposal request);
    Task Reject(uint actor, uint id);
    Task ConfirmReturn(uint actor, uint id);
    Task Accept(uint actor, uint id);
    Task<Page<ExchangeDto>> List(uint actor, string tab, int page, int size, uint? counterpartId = null);
}
