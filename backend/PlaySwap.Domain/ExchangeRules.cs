namespace PlaySwap.Domain;

public sealed class RuleException(int status, string message) : Exception(message)
{
    public int Status { get; } = status;
}

public static class ExchangeRules
{
    public static void ValidateProposal(uint proposer, uint receiver, uint[]? offered, uint[]? requested,
        DateTimeOffset? start, DateTimeOffset? due, string? message)
    {
        if (receiver == 0 || receiver == proposer || offered is not { Length: > 0 } || requested is not { Length: > 0 })
            throw new RuleException(400, "Choose two participants and at least one copy from each.");
        var ids = offered.Concat(requested).ToArray();
        if (ids.Contains(0u) || ids.Distinct().Count() != ids.Length)
            throw new RuleException(400, "Invalid or repeated copy.");
        if (start.HasValue && due.HasValue && (due < start || due - start > TimeSpan.FromDays(90)))
            throw new RuleException(400, "Invalid exchange dates.");
        if (message?.Length > 500)
            throw new RuleException(400, "Message exceeds 500 characters.");
    }

    public static void RequirePendingReceiver(Exchange exchange, uint actor)
    {
        if (actor != exchange.ReceiverUserId && actor != exchange.ProposerUserId)
            throw new RuleException(404, "Exchange not found.");
        if (actor != exchange.ReceiverUserId)
            throw new RuleException(403, "Only the receiver may decide a proposal.");
        if (exchange.Status != "Pending")
            throw new RuleException(409, "This exchange is no longer pending.");
    }

    public static void RequireAvailable(GameCopy copy)
    {
        if (copy.ListingStatus != "Available")
            throw new RuleException(409, "A copy is no longer available.");
    }
}
