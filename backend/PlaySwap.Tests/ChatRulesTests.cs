using PlaySwap.Domain;
using Xunit;

namespace PlaySwap.Tests;

public class ChatRulesTests
{
    [Theory]
    [InlineData(null)] [InlineData("")] [InlineData("   ")]
    public void EmptyMessageIsRejected(string? value) => Assert.Equal(400, Assert.Throws<RuleException>(() => ChatRules.Content(value)).Status);
    [Fact] public void MessageIsTrimmedAndLengthIsBounded()
    {
        Assert.Equal("hello", ChatRules.Content(" hello "));
        Assert.Equal(4000, ChatRules.Content(new string('x', 4000)).Length);
        Assert.Equal(400, Assert.Throws<RuleException>(() => ChatRules.Content(new string('x', 4001))).Status);
    }
    [Theory] [InlineData(1u, 1u)] [InlineData(1u, 0u)] [InlineData(0u, 1u)]
    public void DirectConversationRequiresAnotherUser(uint actor, uint peer) =>
        Assert.Equal(400, Assert.Throws<RuleException>(() => ChatRules.RequirePair(actor, peer)).Status);
}
