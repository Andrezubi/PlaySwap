namespace PlaySwap.Domain;

public static class ChatRules
{
    public static void RequirePair(uint actor, uint peer)
    {
        if (actor == 0 || peer == 0 || actor == peer) throw new RuleException(400, "Choose another participant.");
    }

    public static string Content(string? value)
    {
        var content = value?.Trim() ?? "";
        if (content.Length is < 1 or > 4000) throw new RuleException(400, "Message must contain 1 to 4000 characters.");
        return content;
    }
}
