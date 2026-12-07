using Microsoft.EntityFrameworkCore;
using PlaySwap.Domain;
using PlaySwap.Infrastructure;
using Xunit;

namespace PlaySwap.Tests;

public class ExchangeRulesTests
{
    [Theory]
    [InlineData(1, 2, 3, 4, true)]
    [InlineData(1, 1, 3, 4, false)]
    [InlineData(1, 2, 3, 3, false)]
    [InlineData(1, 2, 0, 4, false)]
    public void ValidatesParticipantAndCopySelection(uint proposer, uint receiver, uint a, uint b, bool valid)
    {
        void Submit() => ExchangeRules.ValidateProposal(proposer, receiver, [a], [b], null, null, null);
        if (valid) Submit();
        else Assert.Equal(400, Assert.Throws<RuleException>(Submit).Status);
    }

    [Theory]
    [InlineData(-1, false)]
    [InlineData(0, true)]
    [InlineData(90, true)]
    [InlineData(91, false)]
    public void ChecksDuration(int days, bool valid)
    {
        var now = DateTimeOffset.UtcNow;
        void Submit() => ExchangeRules.ValidateProposal(1, 2, [1], [2], now, now.AddDays(days), null);
        if (valid) Submit();
        else Assert.Throws<RuleException>(Submit);
    }

    [Theory]
    [InlineData(1, "Pending", 403)]
    [InlineData(3, "Pending", 404)]
    [InlineData(2, "Accepted", 409)]
    [InlineData(2, "Pending", 0)]
    public void ChecksReceiverAndStatus(uint actor, string status, int expected)
    {
        var exchange = new Exchange { ProposerUserId = 1, ReceiverUserId = 2, Status = status };
        if (expected == 0) ExchangeRules.RequirePendingReceiver(exchange, actor);
        else Assert.Equal(expected, Assert.Throws<RuleException>(() => ExchangeRules.RequirePendingReceiver(exchange, actor)).Status);
    }

    [Fact]
    public void ReservedCopyConflicts() => Assert.Equal(409, Assert.Throws<RuleException>(() =>
        ExchangeRules.RequireAvailable(new GameCopy { ListingStatus = "Reserved" })).Status);

    [Fact]
    public void ProviderBuildsModelForAllTablesWithoutConnecting()
    {
        using var db = new SwapDb(new DbContextOptionsBuilder<SwapDb>().UseMySQL("server=localhost;database=unused").Options);
        Assert.Equal(13, db.Model.GetEntityTypes().Count());
        Assert.Contains("GameCopy", db.Set<GameCopy>().Where(c => c.ListingStatus == "Available").ToQueryString());
    }
}
