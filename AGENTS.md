# AGENTS.md — PlaySwap

## Precedence (read first)

When sources conflict, follow this order:

1. **`docs/decisions.md`** (agreed product/technical decisions and the permitted mockup deviations)
2. **This file** (engineering rules)
3. **`PlaySwap.pdf`** (visual design only: layout, hierarchy, styles, assets)

The mockup is the visual reference, **not** the product spec. It contains elements that contradict the product
(loans, meeting scheduler, password recovery, etc.). Those are listed in `docs/decisions.md` §1 and must NOT be
implemented. Outside that list, preserve the existing UI exactly.

If the code, schema or mockup conflicts with these documents in a way not already covered, **stop and report the
exact conflict**; do not silently change product behavior or the database.

## Academic rubric

Follow the course rubric for graded deliverables and `docs/decisions.md`
for product behavior. Track all 11 criteria and their evidence in `tasks.md`.
Android is the graded platform. Keep shared code KMP-compatible.

- Deliver the first end-to-end slice before expanding secondary features:
  sign in as two users, find a game, propose a temporary exchange, accept it
  as the receiver, and verify that it remains visible after restarting the app.
- Use Ktor REST for the connectivity criterion. Keep application data in the
  backend and use the approved MySQL schema.
- Use feature-first Clean Architecture (`data`, `domain`, `presentation`).
  Keep `domain` independent of frameworks. In presentation, use ViewModels
  with immutable UI state, user events, and one-time effects. Wire dependencies
  through Koin.
- Verify business rules and ViewModel behavior with unit tests. Add automated
  Android Compose UI tests for successful proposal submission and for a failed
  submission that shows an error and stays on the form.
- Centralize design tokens and reusable components. Link the original Figma
  file or its official export and record the frames verified against the app.
- Show an observable Firebase Remote Config change and test the compiled
  defaults when Firebase is unavailable.
- Demonstrate a notification triggered by a real exchange event. Register devices in Firestore through the authenticated backend. Keep the
  inbox and read state in MySQL. Verify whether the instructor also requires an Android
  system notification before closing this criterion.
- Move visible labels, errors, and notification messages into localized
  Spanish and English resources. Confirm whether the instructor requires
  a specific Localize integration and record its status separately.
- Record exact build and test commands and their results. Keep criteria
  pending when evidence depends on a device, account, or external file
  that is unavailable. Include a repeatable Android demo in the README.

## Product contract

PlaySwap is an Android-first KMP app for temporary video-game exchanges in Cochabamba, Bolivia. Users discover
nearby gamers, list physical game copies, manage a wishlist, propose exchanges, coordinate in chat, and review
the other participant after a completed exchange.

An exchange is **temporary**: games are lent both ways for a period and then returned. It is not a sale, not a
permanent transfer, and has no money involved. Participants agree on `StartDate` and `DueDate` and coordinate
place and time in chat.

Do NOT add: a loan table/module, a meeting-place or time scheduler, a formal return-confirmation workflow,
payments, password recovery, presence ("active now"), or local relational persistence.

## Mandatory rules

1. Before editing, inspect: repository, Git status, Gradle setup/catalog, source tree, navigation, DI, themes,
   resources, current screens, backend (if any), the latest local SQL schema (`DATABASE.txt` and the actual DB), `docs/decisions.md`, and
   `PlaySwap.pdf`. Record the baseline in `tasks.md`.
2. Preserve the existing UI, visual hierarchy, styles and supplied drawables. Connect screens to functionality;
   do not redesign them. Only the deviations in `docs/decisions.md` §1 are allowed.
3. Use KMP, Compose Multiplatform, Ktor Client, kotlinx.serialization, Koin, ViewModel, StateFlow, SharedFlow and
   Navigation Compose. Keep existing dependency versions unless a concrete compatibility issue requires a change.
4. Feature-first Clean Architecture with `data`, `domain`, `presentation` per feature. No `application` layer in
   the mobile app.
5. API-first. No Room or other local relational DB for application data. Leave `core/database` unused; remove it
   only if safe and necessary.
6. No fake production repositories/data. Mocks are for tests and previews only.
7. Keep code simple. No unnecessary frameworks, abstractions, dependencies, or unrelated refactors.
8. Build and test incrementally. Never claim completion without passing the acceptance criteria in `tasks.md`.
9. Never commit secrets: DB credentials, JWT keys, Firebase service-account JSON, private API keys.
10. Do not change the database schema without explicit approval. Proposed extensions live in
    `docs/decisions.md` §6 with a status line; apply only those marked `APPROVED`.

## Scope

In scope: registration/login (no recovery); home, recommendations, nearby matches; game and gamer search with
console and distance filters; personal library CRUD (physical copies); wishlist; exchange proposals, pending /
active / history views and lifecycle; one-to-one chat and exchange-linked conversations; profile editing and
console management (incl. primary console); reviews after completed exchanges; in-app notifications and FCM;
settings, Spanish/English, Light/Dark.

Out of scope: buying/selling, permanent transfers, loans as a separate concept, meeting places/times managed by
the app, formal return confirmation, password recovery, presence, local relational persistence. Android is the only required platform; keep shared code KMP-compatible.

## Existing mobile project

Package root `kotlin/ucb/playswap/` (namespace `ucb.playswap`, preserve it). Known areas: `core/network/KtorClient.kt`,
`core/theme/` (`PlaySwapIcons.kt`, `PlaySwapTheme.kt`), `di/` (database, data, domain, network, platform,
presentation modules + Koin init), `navigation/` (`AppNavHost.kt`, `NavRoute.kt`), feature stubs for auth, chat,
exchange, game, home, profile, `core/database/` scaffolding, and drawables for covers, avatars, illustrations, icons.

Inspect each file; do not assume stubs are correct and do not delete existing code without need.

Feature layout (create only what is needed):

```text
feature/<feature>/
  data/datasource/
  data/dto/
  data/mapper/
  data/repository/
  domain/model/
  domain/repository/
  domain/usecase/
  presentation/screen/
  presentation/component/
  presentation/viewmodel/
  presentation/state/
```

Domain must not depend on Ktor, Firebase, Compose, DTOs or data implementations. Repositories expose domain
models, not DTOs. ViewModels expose immutable `StateFlow`; one-time effects use `SharedFlow`. Business rules stay
out of composables. Handle loading, empty, error, success and duplicate-submit states. Collect state
lifecycle-aware. Never swallow errors.

## Mobile stack

KMP + Compose Multiplatform; Ktor Client + kotlinx.serialization; Koin; ViewModel; StateFlow/SharedFlow;
Navigation Compose; Firebase Cloud Messaging; Firebase Remote Config. Firebase APIs stay behind data/platform
abstractions and never leak into domain. Images are uploaded through the backend (see `docs/decisions.md` §5), so
the app does **not** need the Firebase Storage SDK. Session token and preferences storage: see
`docs/decisions.md` §5.

## Backend stack

Create a separate backend if none exists:

```text
backend/
  PlaySwap.Api/             # Controllers, middleware, Program.cs
  PlaySwap.Application/     # DTOs, interfaces, services, validators
  PlaySwap.Domain/          # Entities, enums, business rules
  PlaySwap.Infrastructure/  # EF Core, MySQL, auth, Firebase
  PlaySwap.Tests/
```

ASP.NET Core Web API on **.NET 10**, EF Core, **MySQL 9**, JWT bearer, Swagger/OpenAPI, Firebase Admin SDK (FCM),
Google Cloud Storage client for images. Verify that the chosen MySQL EF Core provider (e.g. Pomelo) supports both
.NET 10 and MySQL 9 before pinning versions; if it does not, report it instead of silently switching provider.
Adapt to any existing backend convention. No CQRS/MediatR without a concrete need. Use DTOs; never expose EF
entities.

Backend responsibilities: validate input; enforce business rules and authorization; hash passwords; issue and
validate JWTs; persist via EF Core; document REST endpoints; persist in-app notifications; dispatch FCM; protect
image operations; paginate; return consistent errors.

### Authentication

Email + password, application-managed, JWT issued by the API. Firebase is only for push and storage. Use ASP.NET
Core Identity `PasswordHasher<TUser>` (no custom crypto). Issuer, audience, signing key and expiry come from
secure configuration; validate signature, issuer, audience and lifetime. Derive identity from claims, never from
a client-supplied user ID. No token refresh unless explicitly added to the contract.

### Database / EF Core

The latest local MySQL schema is the source of truth. `DATABASE.txt` (repo root) holds the SQL script for
`SwapPlayDB` and is the schema snapshot to start from. If the actual DB differs from it, report the difference
instead of silently choosing one. It has 13 tables: `User`,
`Console`, `Game`, `GameConsoleCompatibility`, `UserConsoles`, `GameCopy`, `UserWishlist`, `Exchange`,
`ExchangeItems`, `Review`, `Conversation`, `Message`, `Notification`. It already includes
`Exchange.StartDate DATETIME NULL` and `Exchange.DueDate DATETIME NULL`; still verify against the actual DB.

Mappings to preserve: explicit mapping of reserved table `User`; unsigned INT IDs/FKs consistently; composite PKs
`GameConsoleCompatibility(GameId, ConsoleId)` and `UserConsoles(UserId, ConsoleId)`; `GameCopy` unique
`(Id, UserId)` and FK to the compatibility pair; `ExchangeItems (GameCopyId, OfferedByUserId)` ownership FK;
`UserWishlist` unique `(UserId, GameId)`; `Conversation.ExchangeId` nullable unique; all FKs, indexes, checks,
defaults, nullability and delete behaviors; `` `Condition` `` is a reserved word and must be quoted/mapped.

Do not rename tables/columns. Compare EF metadata/migrations with the actual DB. Never apply destructive
migrations. All timestamps are stored and exchanged in UTC (configure the provider so `DATETIME` values round-trip
as UTC).

## Firebase

- **FCM:** register/refresh/remove device tokens for the authenticated user through Firestore (see `docs/decisions.md` §6). The
  `Notification` row is persisted before or alongside push dispatch; push failure never removes it. Remove invalid
  tokens when FCM reports them. Never log or expose tokens or credentials.
- **Storage:** images go to Firebase Storage via authenticated backend upload; VARCHAR columns store stable object
  paths, not URLs or blobs. Enforce type, size, path and ownership. No service-account credentials in the app.
- **Remote Config:** parameters, types and defaults are in `docs/decisions.md` §7. Provide safe defaults, validate
  fetched values, centralize access behind an interface, handle unavailability. It is never used for
  authorization or business-rule enforcement.

## Location and discovery

Use device location only for nearby discovery and distance filtering; request permission only when needed and
handle denial/GPS unavailable. Send coordinates only for nearby discovery. Never expose another user's exact
coordinates; return approximate distance (rounded). Console and distance filters run server-side with pagination.
Non-location search must keep working. No meeting-point selection, routes or scheduling.

## Localization and themes

Spanish and English are required and user-selectable in Settings. Use Compose Multiplatform resources; no hardcoded
visible strings in composables or ViewModels; every new string needs both translations. Distinct Light and Dark
palettes that preserve PlaySwap's identity (the PDF shows both). Format dates/times/distances per locale.

## API/client conventions

REST + DTOs. Centralize Ktor base URL, JSON, timeouts, error mapping and JWT attachment. Distinguish validation,
unauthorized, not-found, conflict, network and server errors; never surface raw exceptions. Pagination convention
is in `docs/decisions.md` §5. UTC timestamps in the API; convert for display.

## Security

Validate all input server-side. Enforce authorization on every resource and nested ID (prevent IDOR): only
conversation participants read/send messages; only exchange participants access exchanges; users modify only
their own profile, library, wishlist, consoles and device tokens. Rate-limit auth endpoints. Do not log passwords,
JWTs, FCM tokens, service credentials or private message content. Sanitize upload paths. Production CORS must be
restrictive.

## Testing

Required: unit tests, integration tests, and automated Android UI tests.
A separate black-box API suite is optional.

- Mobile: use cases/business rules, ViewModel state/effects, DTO↔domain mappers, repository/data-source
  integration (e.g. Ktor MockEngine), auth/session/error mapping, exchange rules, distance filters, chat and
  notification behavior.
- Backend: service/rule unit tests; integration tests against a disposable **MySQL 9 via Testcontainers
  (`mysql:9`, requires Docker)** for EF mappings, constraints and transactions; in-process JWT auth integration;
  ownership, exchange transitions/concurrency, chat membership, review eligibility, notification persistence.
  Firebase test doubles for unit tests. EF Core InMemory does **not** count as MySQL coverage. Never use
  production DB or Firebase credentials.

## Workflow and done criteria

Work in the vertical slices of `tasks.md`, in order. Before each slice: write/update the endpoint + DTO contract
in `docs/api-contract.md`. After each slice: wire DI/navigation, add tests, update `tasks.md`.

A feature is done only when its existing UI is API-backed, has loading/empty/error/success behavior, has
server-side validation and authorization, follows the architecture, works in both languages and themes, and its
tests pass.

Before final completion: Android app builds; .NET 10 backend builds; mobile and backend tests pass (backend against
MySQL 9); Swagger documents all endpoints; protected endpoints reject anonymous access; no secrets committed;
ES/EN and Light/Dark complete; UI matches the mockup except the permitted deviations; `tasks.md` records results,
blockers and limitations.