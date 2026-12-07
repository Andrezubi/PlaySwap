using Microsoft.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore.Storage.ValueConversion;
using PlaySwap.Domain;
using Console = PlaySwap.Domain.Console;

namespace PlaySwap.Infrastructure;

public sealed class SwapDb(DbContextOptions<SwapDb> options) : DbContext(options)
{
    protected override void ConfigureConventions(ModelConfigurationBuilder configuration)
    {
        configuration.Properties<DateTime>().HaveConversion<UtcConverter>();
    }

    private sealed class UtcConverter() : ValueConverter<DateTime, DateTime>(
        d => d.ToUniversalTime(), d => DateTime.SpecifyKind(d, DateTimeKind.Utc));

    protected override void OnModelCreating(ModelBuilder model)
    {
        MapUser(model);
        MapConsole(model);
        MapGame(model);
        MapGameConsoleCompatibility(model);
        MapUserConsoles(model);
        MapGameCopy(model);
        MapUserWishlist(model);
        MapExchange(model);
        MapExchangeItems(model);
        MapReview(model);
        MapConversation(model);
        MapMessage(model);
        MapNotification(model);
    }

    private static void MapUser(ModelBuilder model)
    {
        var table = model.Entity<User>();
        table.ToTable("User", t =>
        {
            t.HasCheckConstraint("chk_user_rating", "Rating BETWEEN 0 AND 5");
            t.HasCheckConstraint("chk_user_latitude", "Latitude IS NULL OR Latitude BETWEEN -90 AND 90");
            t.HasCheckConstraint("chk_user_longitude", "Longitude IS NULL OR Longitude BETWEEN -180 AND 180");
        });
        table.Property(e => e.Id).HasColumnType("int unsigned").ValueGeneratedOnAdd();
        table.Property(e => e.Username).HasColumnType("varchar(30)").HasMaxLength(30);
        table.HasIndex(e => e.Username).IsUnique();
        table.Property(e => e.Name).HasColumnType("varchar(60)").HasMaxLength(60);
        table.Property(e => e.Lastname).HasColumnType("varchar(60)").HasMaxLength(60);
        table.Property(e => e.Email).HasColumnType("varchar(150)").HasMaxLength(150);
        table.HasIndex(e => e.Email).IsUnique();
        table.Property(e => e.PasswordHash).HasColumnType("varchar(255)").HasMaxLength(255);
        table.Property(e => e.Latitude).HasColumnType("decimal(10,7)");
        table.Property(e => e.Longitude).HasColumnType("decimal(10,7)");
        table.Property(e => e.Rating).HasColumnType("decimal(3,2)").HasDefaultValueSql("0.00");
        table.Property(e => e.Biography).HasColumnType("varchar(500)").HasMaxLength(500);
        table.Property(e => e.Picture).HasColumnType("varchar(500)").HasMaxLength(500);
        table.Property(e => e.CreatedAt).HasColumnType("datetime").HasDefaultValueSql("CURRENT_TIMESTAMP");
        table.Property(e => e.IsActive).HasColumnType("boolean").HasDefaultValueSql("TRUE");
    }

    private static void MapConsole(ModelBuilder model)
    {
        var table = model.Entity<Console>();
        table.ToTable("Console");
        table.Property(e => e.Id).HasColumnType("int unsigned").ValueGeneratedOnAdd();
        table.Property(e => e.Name).HasColumnType("varchar(100)").HasMaxLength(100);
        table.HasIndex(e => e.Name).IsUnique();
        table.Property(e => e.Manufacturer).HasColumnType("varchar(100)").HasMaxLength(100);
        table.Property(e => e.Generation).HasColumnType("varchar(50)").HasMaxLength(50);
        table.Property(e => e.Description).HasColumnType("varchar(500)").HasMaxLength(500);
        table.Property(e => e.Picture).HasColumnType("varchar(500)").HasMaxLength(500);
        table.Property(e => e.ReleaseYear).HasColumnType("smallint unsigned");
    }

    private static void MapGame(ModelBuilder model)
    {
        var table = model.Entity<Game>();
        table.ToTable("Game");
        table.Property(e => e.Id).HasColumnType("int unsigned").ValueGeneratedOnAdd();
        table.Property(e => e.Name).HasColumnType("varchar(150)").HasMaxLength(150);
        table.Property(e => e.Description).HasColumnType("text");
        table.Property(e => e.Picture).HasColumnType("varchar(500)").HasMaxLength(500);
        table.Property(e => e.ReleaseDate).HasColumnType("date");
        table.Property(e => e.Publisher).HasColumnType("varchar(150)").HasMaxLength(150);
        table.Property(e => e.Developer).HasColumnType("varchar(150)").HasMaxLength(150);
        table.Property(e => e.AgeRating).HasColumnType("varchar(30)").HasMaxLength(30);
        table.Property(e => e.MaxPlayers).HasColumnType("smallint unsigned");
        table.Property(e => e.IsMultiplayer).HasColumnType("boolean").HasDefaultValueSql("FALSE");
        table.HasIndex(e => e.Name).HasDatabaseName("idx_game_name");
    }

    private static void MapGameConsoleCompatibility(ModelBuilder model)
    {
        var table = model.Entity<GameConsoleCompatibility>();
        table.ToTable("GameConsoleCompatibility");
        table.Property(e => e.GameId).HasColumnType("int unsigned");
        table.Property(e => e.ConsoleId).HasColumnType("int unsigned");
        table.Property(e => e.CompatibilityType).HasColumnType("varchar(50)").HasMaxLength(50).HasDefaultValueSql("'Native'");
        table.Property(e => e.Notes).HasColumnType("varchar(500)").HasMaxLength(500);
        table.HasKey(e => new { e.GameId, e.ConsoleId });
        table.HasOne<Game>().WithMany().HasForeignKey(e => e.GameId)
            .OnDelete(DeleteBehavior.Cascade).HasConstraintName("fk_compatibility_game");
        table.HasOne<Console>().WithMany().HasForeignKey(e => e.ConsoleId)
            .OnDelete(DeleteBehavior.Cascade).HasConstraintName("fk_compatibility_console");
    }

    private static void MapUserConsoles(ModelBuilder model)
    {
        var table = model.Entity<UserConsoles>();
        table.ToTable("UserConsoles");
        table.Property(e => e.UserId).HasColumnType("int unsigned");
        table.Property(e => e.ConsoleId).HasColumnType("int unsigned");
        table.Property(e => e.IsPrimary).HasColumnType("boolean").HasDefaultValueSql("FALSE");
        table.Property(e => e.CreatedAt).HasColumnType("datetime").HasDefaultValueSql("CURRENT_TIMESTAMP");
        table.HasKey(e => new { e.UserId, e.ConsoleId });
        table.HasOne<User>().WithMany().HasForeignKey(e => e.UserId)
            .OnDelete(DeleteBehavior.Cascade).HasConstraintName("fk_userconsoles_user");
        table.HasOne<Console>().WithMany().HasForeignKey(e => e.ConsoleId)
            .OnDelete(DeleteBehavior.Cascade).HasConstraintName("fk_userconsoles_console");
    }

    private static void MapGameCopy(ModelBuilder model)
    {
        var table = model.Entity<GameCopy>();
        table.ToTable("GameCopy", t =>
        {
            t.HasCheckConstraint("chk_gamecopy_condition", "`Condition` IN ('Excellent', 'Good', 'Fair', 'Poor')");
            t.HasCheckConstraint("chk_gamecopy_status", "ListingStatus IN ('Available', 'Reserved', 'Exchanged', 'Inactive')");
        });
        table.Property(e => e.Id).HasColumnType("int unsigned").ValueGeneratedOnAdd();
        table.Property(e => e.UserId).HasColumnType("int unsigned");
        table.Property(e => e.GameId).HasColumnType("int unsigned");
        table.Property(e => e.ConsoleId).HasColumnType("int unsigned");
        table.Property(e => e.EditionName).HasColumnType("varchar(100)").HasMaxLength(100);
        table.Property(e => e.Condition).HasColumnType("varchar(30)").HasMaxLength(30).HasDefaultValueSql("'Good'");
        table.Property(e => e.Description).HasColumnType("varchar(500)").HasMaxLength(500);
        table.Property(e => e.Picture).HasColumnType("varchar(500)").HasMaxLength(500);
        table.Property(e => e.ListingStatus).HasColumnType("varchar(30)").HasMaxLength(30).HasDefaultValueSql("'Available'");
        table.Property(e => e.CreatedAt).HasColumnType("datetime").HasDefaultValueSql("CURRENT_TIMESTAMP");
        table.Property(e => e.UpdatedAt).HasColumnType("datetime").ValueGeneratedOnAddOrUpdate();
        table.HasAlternateKey(e => new { e.Id, e.UserId }).HasName("uq_gamecopy_id_user");
        table.HasIndex(e => e.UserId).HasDatabaseName("idx_gamecopy_user");
        table.HasIndex(e => new { e.GameId, e.ConsoleId }).HasDatabaseName("idx_gamecopy_game_console");
        table.HasIndex(e => e.ListingStatus).HasDatabaseName("idx_gamecopy_status");
        table.HasOne<User>().WithMany().HasForeignKey(e => e.UserId)
            .OnDelete(DeleteBehavior.Cascade).HasConstraintName("fk_gamecopy_user");
        table.HasOne<GameConsoleCompatibility>().WithMany().HasForeignKey(e => new { e.GameId, e.ConsoleId }).HasPrincipalKey(e => new { e.GameId, e.ConsoleId })
            .OnDelete(DeleteBehavior.Restrict).HasConstraintName("fk_gamecopy_compatibility");
    }

    private static void MapUserWishlist(ModelBuilder model)
    {
        var table = model.Entity<UserWishlist>();
        table.ToTable("UserWishlist");
        table.Property(e => e.Id).HasColumnType("int unsigned").ValueGeneratedOnAdd();
        table.Property(e => e.UserId).HasColumnType("int unsigned");
        table.Property(e => e.GameId).HasColumnType("int unsigned");
        table.Property(e => e.CreatedAt).HasColumnType("datetime").HasDefaultValueSql("CURRENT_TIMESTAMP");
        table.HasIndex(e => new { e.UserId, e.GameId }).HasDatabaseName("uq_wishlist_user_game").IsUnique();
        table.HasOne<User>().WithMany().HasForeignKey(e => e.UserId)
            .OnDelete(DeleteBehavior.Cascade).HasConstraintName("fk_wishlist_user");
        table.HasOne<Game>().WithMany().HasForeignKey(e => e.GameId)
            .OnDelete(DeleteBehavior.Cascade).HasConstraintName("fk_wishlist_game");
    }

    private static void MapExchange(ModelBuilder model)
    {
        var table = model.Entity<Exchange>();
        table.ToTable("Exchange", t =>
        {
            t.HasCheckConstraint("chk_exchange_different_users", "ProposerUserId <> ReceiverUserId");
            t.HasCheckConstraint("chk_exchange_status", "Status IN ( 'Pending', 'Accepted', 'Rejected', 'Cancelled', 'Completed' )");
        });
        table.Property(e => e.Id).HasColumnType("int unsigned").ValueGeneratedOnAdd();
        table.Property(e => e.ProposerUserId).HasColumnType("int unsigned");
        table.Property(e => e.ReceiverUserId).HasColumnType("int unsigned");
        table.Property(e => e.Status).HasColumnType("varchar(30)").HasMaxLength(30).HasDefaultValueSql("'Pending'");
        table.Property(e => e.Message).HasColumnType("varchar(500)").HasMaxLength(500);
        table.Property(e => e.StartDate).HasColumnType("datetime");
        table.Property(e => e.DueDate).HasColumnType("datetime");
        table.Property(e => e.CreatedAt).HasColumnType("datetime").HasDefaultValueSql("CURRENT_TIMESTAMP");
        table.Property(e => e.UpdatedAt).HasColumnType("datetime").ValueGeneratedOnAddOrUpdate();
        table.Property(e => e.CompletedAt).HasColumnType("datetime");
        table.HasIndex(e => e.ProposerUserId).HasDatabaseName("idx_exchange_proposer");
        table.HasIndex(e => e.ReceiverUserId).HasDatabaseName("idx_exchange_receiver");
        table.HasIndex(e => e.Status).HasDatabaseName("idx_exchange_status");
        table.HasOne<User>().WithMany().HasForeignKey(e => e.ProposerUserId)
            .OnDelete(DeleteBehavior.Restrict).HasConstraintName("fk_exchange_proposer");
        table.HasOne<User>().WithMany().HasForeignKey(e => e.ReceiverUserId)
            .OnDelete(DeleteBehavior.Restrict).HasConstraintName("fk_exchange_receiver");
    }

    private static void MapExchangeItems(ModelBuilder model)
    {
        var table = model.Entity<ExchangeItems>();
        table.ToTable("ExchangeItems");
        table.Property(e => e.Id).HasColumnType("int unsigned").ValueGeneratedOnAdd();
        table.Property(e => e.ExchangeId).HasColumnType("int unsigned");
        table.Property(e => e.GameCopyId).HasColumnType("int unsigned");
        table.Property(e => e.OfferedByUserId).HasColumnType("int unsigned");
        table.HasIndex(e => new { e.ExchangeId, e.GameCopyId }).HasDatabaseName("uq_exchange_gamecopy").IsUnique();
        table.HasIndex(e => e.GameCopyId).HasDatabaseName("idx_exchangeitems_gamecopy");
        table.HasOne<GameCopy>().WithMany().HasForeignKey(e => new { e.GameCopyId, e.OfferedByUserId }).HasPrincipalKey(e => new { e.Id, e.UserId })
            .OnDelete(DeleteBehavior.Restrict).HasConstraintName("fk_exchangeitems_gamecopy_owner");
        table.HasOne<Exchange>().WithMany().HasForeignKey(e => e.ExchangeId)
            .OnDelete(DeleteBehavior.Cascade).HasConstraintName("fk_exchangeitems_exchange");
        table.HasOne<User>().WithMany().HasForeignKey(e => e.OfferedByUserId)
            .OnDelete(DeleteBehavior.Restrict).HasConstraintName("fk_exchangeitems_user");
    }

    private static void MapReview(ModelBuilder model)
    {
        var table = model.Entity<Review>();
        table.ToTable("Review", t =>
        {
            t.HasCheckConstraint("chk_review_rating", "Rating BETWEEN 1 AND 5");
            t.HasCheckConstraint("chk_review_different_users", "ReviewerUserId <> ReviewedUserId");
        });
        table.Property(e => e.Id).HasColumnType("int unsigned").ValueGeneratedOnAdd();
        table.Property(e => e.ExchangeId).HasColumnType("int unsigned");
        table.Property(e => e.ReviewerUserId).HasColumnType("int unsigned");
        table.Property(e => e.ReviewedUserId).HasColumnType("int unsigned");
        table.Property(e => e.Rating).HasColumnType("tinyint unsigned");
        table.Property(e => e.Comment).HasColumnType("varchar(500)").HasMaxLength(500);
        table.Property(e => e.CreatedAt).HasColumnType("datetime").HasDefaultValueSql("CURRENT_TIMESTAMP");
        table.HasIndex(e => new { e.ExchangeId, e.ReviewerUserId }).HasDatabaseName("uq_review_exchange_reviewer").IsUnique();
        table.HasIndex(e => e.ReviewedUserId).HasDatabaseName("idx_review_reviewed_user");
        table.HasOne<Exchange>().WithMany().HasForeignKey(e => e.ExchangeId)
            .OnDelete(DeleteBehavior.Restrict).HasConstraintName("fk_review_exchange");
        table.HasOne<User>().WithMany().HasForeignKey(e => e.ReviewerUserId)
            .OnDelete(DeleteBehavior.Restrict).HasConstraintName("fk_review_reviewer");
        table.HasOne<User>().WithMany().HasForeignKey(e => e.ReviewedUserId)
            .OnDelete(DeleteBehavior.Restrict).HasConstraintName("fk_review_reviewed");
    }

    private static void MapConversation(ModelBuilder model)
    {
        var table = model.Entity<Conversation>();
        table.ToTable("Conversation", t =>
        {
            t.HasCheckConstraint("chk_conversation_different_users", "Participant1UserId <> Participant2UserId");
        });
        table.Property(e => e.Id).HasColumnType("int unsigned").ValueGeneratedOnAdd();
        table.Property(e => e.Participant1UserId).HasColumnType("int unsigned");
        table.Property(e => e.Participant2UserId).HasColumnType("int unsigned");
        table.Property(e => e.ExchangeId).HasColumnType("int unsigned");
        table.Property(e => e.CreatedAt).HasColumnType("datetime").HasDefaultValueSql("CURRENT_TIMESTAMP");
        table.HasIndex(e => e.ExchangeId).HasDatabaseName("uq_conversation_exchange").IsUnique();
        table.HasIndex(e => e.Participant1UserId).HasDatabaseName("idx_conversation_participant1");
        table.HasIndex(e => e.Participant2UserId).HasDatabaseName("idx_conversation_participant2");
        table.HasOne<User>().WithMany().HasForeignKey(e => e.Participant1UserId)
            .OnDelete(DeleteBehavior.Restrict).HasConstraintName("fk_conversation_user1");
        table.HasOne<User>().WithMany().HasForeignKey(e => e.Participant2UserId)
            .OnDelete(DeleteBehavior.Restrict).HasConstraintName("fk_conversation_user2");
        table.HasOne<Exchange>().WithMany().HasForeignKey(e => e.ExchangeId)
            .OnDelete(DeleteBehavior.SetNull).HasConstraintName("fk_conversation_exchange");
    }

    private static void MapMessage(ModelBuilder model)
    {
        var table = model.Entity<Message>();
        table.ToTable("Message");
        table.Property(e => e.Id).HasColumnType("int unsigned").ValueGeneratedOnAdd();
        table.Property(e => e.ConversationId).HasColumnType("int unsigned");
        table.Property(e => e.SenderUserId).HasColumnType("int unsigned");
        table.Property(e => e.Content).HasColumnType("text");
        table.Property(e => e.SentAt).HasColumnType("datetime").HasDefaultValueSql("CURRENT_TIMESTAMP");
        table.Property(e => e.IsRead).HasColumnType("boolean").HasDefaultValueSql("FALSE");
        table.HasIndex(e => new { e.ConversationId, e.SentAt }).HasDatabaseName("idx_message_conversation_date");
        table.HasOne<Conversation>().WithMany().HasForeignKey(e => e.ConversationId)
            .OnDelete(DeleteBehavior.Cascade).HasConstraintName("fk_message_conversation");
        table.HasOne<User>().WithMany().HasForeignKey(e => e.SenderUserId)
            .OnDelete(DeleteBehavior.Restrict).HasConstraintName("fk_message_sender");
    }

    private static void MapNotification(ModelBuilder model)
    {
        var table = model.Entity<Notification>();
        table.ToTable("Notification");
        table.Property(e => e.Id).HasColumnType("int unsigned").ValueGeneratedOnAdd();
        table.Property(e => e.UserId).HasColumnType("int unsigned");
        table.Property(e => e.Title).HasColumnType("varchar(150)").HasMaxLength(150);
        table.Property(e => e.Message).HasColumnType("varchar(500)").HasMaxLength(500);
        table.Property(e => e.Type).HasColumnType("varchar(50)").HasMaxLength(50);
        table.Property(e => e.ReferenceId).HasColumnType("int unsigned");
        table.Property(e => e.IsRead).HasColumnType("boolean").HasDefaultValueSql("FALSE");
        table.Property(e => e.CreatedAt).HasColumnType("datetime").HasDefaultValueSql("CURRENT_TIMESTAMP");
        table.HasIndex(e => new { e.UserId, e.IsRead, e.CreatedAt }).HasDatabaseName("idx_notification_user_read_date");
        table.HasOne<User>().WithMany().HasForeignKey(e => e.UserId)
            .OnDelete(DeleteBehavior.Cascade).HasConstraintName("fk_notification_user");
    }
}
