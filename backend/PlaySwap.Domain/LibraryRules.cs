namespace PlaySwap.Domain;

public static class LibraryRules
{
    private static readonly HashSet<string> ValidConditions = ["Excellent", "Good", "Fair", "Poor"];

    public static string NormalizeCondition(string? condition)
    {
        var value = string.IsNullOrWhiteSpace(condition) ? "Good" : condition.Trim();
        if (!ValidConditions.Contains(value))
            throw new RuleException(400, "Invalid copy condition.");
        return value;
    }

    public static void ValidateCopyMetadata(string? editionName, string? description)
    {
        if (editionName?.Length > 100)
            throw new RuleException(400, "Edition name exceeds 100 characters.");
        if (description?.Length > 500)
            throw new RuleException(400, "Description exceeds 500 characters.");
    }

    public static void RequireNotReserved(GameCopy copy, bool inAcceptedExchange)
    {
        if (copy.ListingStatus is "Reserved" or "Exchanged" || inAcceptedExchange)
            throw new RuleException(409, "Copy is reserved in an active exchange.");
    }
}
