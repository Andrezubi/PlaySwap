namespace PlaySwap.Application;

public sealed record DirectConversationRequest(uint UserId);
public sealed record SendMessageRequest(string Content);
public sealed record ReadConversationRequest(uint ThroughMessageId);
public sealed record ConversationDto
{
    public uint Id { get; init; }
    public uint CounterpartId { get; init; }
    public string CounterpartName { get; init; } = "";
    public uint? ExchangeId { get; init; }
    public string[] MyTitles { get; init; } = [];
    public string[] OtherTitles { get; init; } = [];
    public string? LastMessage { get; init; }
    public bool LastMessageIsMine { get; init; }
    public int UnreadCount { get; init; }
}
public sealed record MessageDto(uint Id, uint ConversationId, uint SenderUserId, string Content, DateTime SentAt, bool IsRead, bool IsMine);
public sealed record MessagePage(IReadOnlyList<MessageDto> Items, bool HasMore);

public interface IChatService
{
    Task<Page<ConversationDto>> List(uint actor, int page, int size, uint? exchangeId);
    Task<ConversationDto> Get(uint actor, uint id);
    Task<ConversationDto> Direct(uint actor, uint peer);
    Task<MessagePage> Messages(uint actor, uint id, uint? before, int limit);
    Task<MessageDto> Send(uint actor, uint id, string content);
    Task Read(uint actor, uint id, uint through);
}
