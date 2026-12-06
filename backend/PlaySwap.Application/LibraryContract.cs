namespace PlaySwap.Application;

public record ConsoleDto(uint Id, string Name, string Manufacturer, string? Picture);
public record ConsoleRefDto(uint Id, string Name);
public record CatalogGameDto(uint Id, string Name, string? Picture, string? Publisher, ConsoleRefDto[] Consoles);
public record OwnedCopyDto(uint Id, uint GameId, uint ConsoleId, string Title, string Console,
    string Condition, string ListingStatus, string? EditionName, string? Picture);
public record CreateCopyRequest(uint GameId, uint ConsoleId, string? Condition, string? EditionName, string? Description);
public record WishlistItemDto(uint Id, uint GameId, string Title, string? Picture, string[] Consoles, DateTime CreatedAt);
public record AddWishlistRequest(uint GameId);

public interface ILibraryService
{
    Task<IReadOnlyList<ConsoleDto>> Consoles();
    Task<Page<CatalogGameDto>> Games(string? q, uint? consoleId, int page, int size);
    Task<Page<OwnedCopyDto>> OwnedCopies(uint actor, int page, int size);
    Task<OwnedCopyDto> AddCopy(uint actor, CreateCopyRequest request);
    Task RemoveCopy(uint actor, uint copyId);
    Task<Page<WishlistItemDto>> Wishlist(uint actor, int page, int size);
    Task<WishlistItemDto> AddWishlist(uint actor, uint gameId);
    Task RemoveWishlist(uint actor, uint gameId);
}
