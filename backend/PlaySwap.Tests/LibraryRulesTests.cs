using PlaySwap.Domain;
using Xunit;

namespace PlaySwap.Tests;

public class LibraryRulesTests
{
    [Theory]
    [InlineData(null, "Good")]
    [InlineData("", "Good")]
    [InlineData("Excellent", "Excellent")]
    [InlineData(" Fair ", "Fair")]
    [InlineData("Poor", "Poor")]
    public void NormalizeConditionAcceptsAllowedValues(string? input, string expected)
    {
        Assert.Equal(expected, LibraryRules.NormalizeCondition(input));
    }

    [Theory]
    [InlineData("Mint")]
    [InlineData("Broken")]
    public void NormalizeConditionRejectsUnknownValues(string input)
    {
        var ex = Assert.Throws<RuleException>(() => LibraryRules.NormalizeCondition(input));
        Assert.Equal(400, ex.Status);
    }

    [Fact]
    public void ValidateCopyMetadataRejectsOverlongFields()
    {
        var ex1 = Assert.Throws<RuleException>(() => LibraryRules.ValidateCopyMetadata(new string('a', 101), null));
        Assert.Equal(400, ex1.Status);
        var ex2 = Assert.Throws<RuleException>(() => LibraryRules.ValidateCopyMetadata(null, new string('b', 501)));
        Assert.Equal(400, ex2.Status);
    }

    [Fact]
    public void RequireNotReservedRejectsReservedCopyOrAcceptedExchange()
    {
        var reserved = new GameCopy { ListingStatus = "Reserved" };
        Assert.Equal(409, Assert.Throws<RuleException>(() => LibraryRules.RequireNotReserved(reserved, false)).Status);

        var available = new GameCopy { ListingStatus = "Available" };
        Assert.Equal(409, Assert.Throws<RuleException>(() => LibraryRules.RequireNotReserved(available, true)).Status);

        LibraryRules.RequireNotReserved(available, false);
    }
}
