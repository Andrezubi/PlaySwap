# PlaySwap — Implementation Tasks

> Read `AGENTS.md` and `docs/decisions.md` first. Work in order, one slice at a time. Inspect before editing.
> Preserve the existing UI/assets except the deviations in `docs/decisions.md` §1.
> Update checkboxes and the status log as work proceeds. A slice is done only when its **Acceptance** passes.

## 0. Discovery and baseline

- [ ] Inspect repo root, Git status, Gradle settings/catalog, Android config, source sets, dependency versions.
- [ ] Inspect all files under `kotlin/ucb/playswap/` (DI, navigation, Ktor client, theme, feature stubs/screens).
- [ ] Determine whether a backend exists; create `backend/` only if absent.
- [ ] Inspect `PlaySwap.pdf`; list screens/flows and note which match a deviation in `decisions.md` §1.
- [ ] Locate the latest local SQL schema; diff against the supplied `SwapPlayDB` script. Confirm
      `Exchange.StartDate/DueDate` are `DATETIME NULL` in the actual DB.
- [ ] Check `decisions.md` §6 approval statuses and record which extensions are approved.
- [ ] Verify the MySQL EF Core provider supports .NET 10 + MySQL 9; record chosen package versions.
- [ ] Record baseline Android and backend build/test status.
- [ ] Write a short dependency-aware plan in the status log.

**Acceptance:** baseline recorded in the status log; conflicts (if any) reported, not silently resolved.

## 1. Foundations

### Backend
- [ ] ASP.NET Core Web API (.NET 10) with the project layout from AGENTS.md (if absent).
- [ ] EF Core + verified MySQL provider; Swagger/OpenAPI with JWT auth scheme; DI; centralized error handling
      (problem-details); logging with redaction; environment config; restrictive CORS.
- [ ] Test project with Testcontainers `mysql:9` fixture (Docker required) and an in-process `WebApplicationFactory`.
- [ ] Map all 13 tables (+ approved extensions) per AGENTS.md "Database / EF Core": reserved `User` and
      `` `Condition` `` quoted, unsigned IDs, composite keys, unique keys, indexes, checks, defaults, delete
      behaviors, UTC DATETIME.
- [ ] Compare EF model against the actual DB; no renames, no destructive migrations.
- [ ] Seed script for `Console`, `Game`, `GameConsoleCompatibility` in `backend/seed/` (read-only catalog).
- [ ] Write `docs/api-contract.md` skeleton (conventions: pagination, errors, auth, timestamps).
- [ ] README: local setup, MySQL 9 config, required env vars (DB, JWT, Firebase), Swagger URL.

### Mobile
- [ ] Verify Ktor, kotlinx.serialization, Koin, ViewModel, StateFlow/SharedFlow, Navigation Compose, DataStore.
- [ ] Centralize API base URL, JSON, timeouts, JWT attachment, error mapping (validation / unauthorized /
      not-found / conflict / network / server) in `core/network`.
- [ ] `SessionStorage` interface with Android Keystore-encrypted implementation; preferences via DataStore.
- [ ] Leave `core/database` unused; confirm no Room usage for app data.
- [ ] Android environment values (base URL) via build config; nothing secret committed.
- [ ] Add string resources infrastructure for ES/EN and theme infrastructure for Light/Dark (screens fill in as
      they are connected).

**Acceptance:** backend builds, Swagger loads, EF mapping tests pass on MySQL 9 (constraints, composite keys,
reserved names); Android builds; seed loads; no secrets in Git.

## 2. Authentication and session

### Backend
- [ ] `POST /auth/register` (username, email, password, name, lastname required; optional neighborhood/biography
      if approved). Unique username/email; password rules; `PasswordHasher<User>`.
- [ ] `POST /auth/login` by **email**; JWT (issuer, audience, key, expiry from config).
- [ ] JWT bearer auth; current-user resolution from claims; rate limiting on auth endpoints.
- [ ] Tests: duplicate email/username, invalid credentials, hash verification, token validation (expired / wrong
      issuer / wrong audience / bad signature), anonymous → 401.

### Mobile
- [ ] Connect Login and "Crea tu perfil" screens (with added email/username/password/apellido fields).
- [ ] DTOs, domain models, repository, use cases, ViewModel states (loading, validation, error, success,
      duplicate-submit guard).
- [ ] Store token via `SessionStorage`; JWT attached centrally; logout clears session; handle 401 by returning to
      login. No password recovery link.
- [ ] ES/EN strings and both themes for these screens.
- [ ] Tests: use cases, ViewModel states, mappers, error mapping, session storage contract.

**Acceptance:** can register, log in, restart the app still logged in, log out; anonymous calls to protected
endpoints return 401; all auth tests pass.

## 3. Catalog, profile and consoles

### Backend
- [ ] `GET /consoles`, `GET /consoles/{id}`; `GET /games` (search by name, console filter, pagination, stable
      order), `GET /games/{id}` (with compatible consoles).
- [ ] `GET/PUT /profile` (own), `GET /users/{id}` (public view: no email, no coordinates).
- [ ] `GET/POST/DELETE /profile/consoles`, `PUT /profile/consoles/{id}/primary`; exactly one primary when ≥1.
- [ ] Profile photo upload `PUT /profile/picture` via the backend upload route (type/size/path/ownership checks,
      old object deleted). Storage service behind an interface; test double for tests.
- [ ] Tests: search/pagination, compatibility filter, ownership, primary-console invariant, upload validation.

### Mobile
- [ ] Connect console selection onboarding screen, profile, edit profile, console management.
- [ ] Display photos from `pictureUrl`; fall back to bundled drawables; empty/loading/error states.
- [ ] Profile stats row: Disponibles / Deseados / Completados (per `decisions.md`).
- [ ] Tests: mappers, ViewModels, use cases.

**Acceptance:** catalog and profile screens show real data; console changes persist; photo upload works and
rejects invalid files; tests pass.

## 4. Library and wishlist

- [ ] Backend `GET/POST/PUT/DELETE /library/copies` for the authenticated owner. Validate Game+Console
      compatibility, `Condition` ∈ {Excellent, Good, Fair, Poor}, owner-editable `ListingStatus` ∈
      {Available, Inactive} (`Reserved` is system-controlled; `Exchanged` unused).
- [ ] Block edit/delete of copies in an `Accepted` exchange (409).
- [ ] Copy photo upload (`PUT /library/copies/{id}/picture`), ownership enforced.
- [ ] Backend `GET/POST/DELETE /wishlist`; unique `(UserId, GameId)` → 409 on duplicate.
- [ ] Mobile: connect "Mis juegos" (Tengo / Busco tabs), add/edit/remove copy, photo upload/display, wishlist
      toggle indicators on search and detail.
- [ ] Tests: validation, ownership/IDOR, duplicate wishlist, reserved-copy protection, upload failures, mappers,
      ViewModels.

**Acceptance:** user can manage copies and wishlist end-to-end; another user's copy IDs return 404; tests pass.

## 5. Discovery, search and home

- [ ] Backend `GET /discovery/gamers` (console filter, distance filter, pagination, approximate distance, honors
      `IsSearchable`, excludes self). Requires request coordinates for distance filtering; behavior without
      location per `decisions.md` §3.
- [ ] Backend `GET /games` search extended with "available with" info (who has an Available copy, console filter,
      approximate distance when location sent).
- [ ] Backend `GET /discovery/matches` (home) with compatibility % formula from `decisions.md` §3.
- [ ] Backend `PUT /profile/location` (own coordinates; never returned to others).
- [ ] Mobile: request location permission only when needed; handle denial and GPS unavailable; send coordinates
      only for discovery; allow non-location search.
- [ ] Mobile: connect Home ("Coincidencias cercanas"), Search (console chips, distance chips), library comparison
      screen. Loading/empty/error/refresh states.
- [ ] Tests: distance boundaries, rounding, filters, no-location behavior, compatibility formula, hidden users,
      mappers, ViewModels.

**Acceptance:** home and search show real data; no exact coordinates in any response (verified by a test);
tests pass.

## 6. Exchanges

- [ ] Backend `POST /exchanges` (proposal): proposer from claims; receiver ≠ proposer; ≥1 copy per side; each
      copy `Available` and owned by the side offering it; no duplicate copies; `DueDate >= StartDate`; max
      duration validated; creates the exchange-linked conversation; creates `ExchangeProposed` notification.
- [ ] Backend `GET /exchanges?tab=pending|active|history` (paginated, participant-only), `GET /exchanges/{id}`.
- [ ] Backend `POST /exchanges/{id}/accept|reject|cancel|complete` with transition rules and permissions from
      `decisions.md` §2.
- [ ] Accept uses a transaction with row locking: all copies must be `Available` → set `Reserved`. Complete /
      cancel-from-Accepted release copies to `Available`.
- [ ] Notifications persisted for each transition.
- [ ] Mobile: connect "Solicitar intercambio" (without the loan toggle), confirmation screen, Intercambios tabs
      (Pendientes/Activos/Historial), exchange detail with the correct actions per role/status, "Marcar como
      completado". Show remaining time only with `DueDate`; derived overdue indicator.
- [ ] Remove the "Devolver préstamo" screen and its navigation route.
- [ ] Tests: every allowed and forbidden transition, participant-only access, ownership of each side's copies,
      date validation, concurrent Accept of two proposals sharing a copy (exactly one succeeds), copy release,
      mappers, ViewModels.

**Acceptance:** full proposal → accept → complete and reject/cancel flows work; concurrency test passes on
MySQL 9; non-participants get 404.

## 7. Chat

- [ ] Backend `GET /conversations`, `GET /conversations/{id}`, `POST /conversations/direct` (find-or-create for a
      user pair, no duplicates), `GET /conversations/{id}/messages?beforeMessageId&limit`,
      `POST /conversations/{id}/messages`, `POST /conversations/{id}/read`.
- [ ] Participant-only; sender from claims; message length validation; `NewMessage` notification; no message
      content in logs.
- [ ] Mobile: connect chat (without meeting buttons / presence), history pagination, send, read state, polling
      interval from Remote Config default, one-time effects via SharedFlow.
- [ ] Tests: membership/IDOR, pagination, duplicate-pair prevention, notification creation, mappers, ViewModels.

**Acceptance:** two users can chat, history paginates, non-members get 404; tests pass.

## 8. Reviews

- [ ] Backend `POST /exchanges/{id}/reviews`, `GET /users/{id}/reviews` (paginated).
- [ ] Rules: exchange `Completed`; caller is a participant; reviewed user is the other participant; one per
      reviewer/exchange (409); rating 1–5; recompute `User.Rating` in the same transaction;
      `ReviewReceived` notification.
- [ ] Mobile: connect the "¡Intercambio completado!" rating screen (quick-comment chips + optional comment) and
      profile rating display.
- [ ] Tests: eligibility, duplicates, invalid ratings, self-review, aggregate recomputation, ViewModels.

**Acceptance:** review flow works after completion only; rating aggregate correct; tests pass.

## 9. Notifications and FCM

- [ ] Confirm `UserDevice` approval status (`decisions.md` §6). If not approved, implement in-app notifications
      only and keep FCM registration behind the interface.
- [ ] Backend `GET /notifications` (paginated), `GET /notifications/unread-count`, `POST /notifications/{id}/read`,
      `POST /notifications/read-all`.
- [ ] Backend device endpoints `PUT/DELETE /devices` (authenticated, own tokens only).
- [ ] Firebase Admin SDK configured from environment secrets; dispatch after persisting the notification; push
      failure never removes it; remove invalid tokens.
- [ ] Mobile: FCM service + token refresh + backend registration (behind a platform abstraction); notification
      list screen, unread badge, mark-as-read, safe deep navigation using `ReferenceId` per type.
- [ ] Notification toggle in Settings registers/unregisters the device token.
- [ ] Tests with Firebase doubles: persistence on push failure, invalid-token cleanup, ownership, unread count,
      deep-link mapping.

**Acceptance:** notifications are stored and listed; push dispatch verified with doubles; no credentials in Git.

## 10. Remote Config

- [ ] Implement `RemoteConfigRepository` interface with Firebase implementation and compiled defaults
      (parameters in `decisions.md` §7).
- [ ] Fetch/activate safely; validate values; fall back on any failure; offline works.
- [ ] Replace hardcoded distance/duration/poll values in UI/ViewModels with the repository.
- [ ] Backend independently enforces max radius/duration.
- [ ] Document parameters and defaults.
- [ ] Tests: parsing, validation, fallback.

**Acceptance:** app works with Firebase unavailable using defaults; invalid remote values are ignored.

## 11. Settings, localization, themes

- [ ] Settings screen: add Idioma and Tema rows; keep Notificaciones and "Perfil visible en búsquedas"
      (persisted via `IsSearchable` when approved, else hidden); remove deviations per `decisions.md` §1;
      logout.
- [ ] Persist language/theme with DataStore; apply language app-wide at runtime; Light, Dark, System.
- [ ] Complete ES and EN strings for every visible string (including errors and notifications).
- [ ] Distinct Light/Dark palettes matching the PDF (Light page 2, Dark page 3).
- [ ] Locale-aware date/time/distance formatting.
- [ ] Lint/test for hardcoded strings and for missing translations.

**Acceptance:** switching language/theme updates every screen immediately and persists after restart.

## 12. Security review

- [ ] Walk every endpoint: auth required, ownership/participant check on every ID and nested ID (IDOR tests).
- [ ] No exact coordinates, tokens, emails of others, or password hashes in any response.
- [ ] No passwords, JWTs, FCM tokens, credentials or message content in logs.
- [ ] Upload path sanitization and content-type verification tests.
- [ ] Restrictive production CORS; auth rate limiting verified.
- [ ] Confirm no application data is persisted via Room/local relational DB.

**Acceptance:** security checklist passes with tests where feasible.

## 13. Documentation and release checks

- [ ] `docs/api-contract.md` complete (endpoints, DTOs, errors, assumptions) and matches Swagger.
- [ ] README: backend startup, MySQL 9, JWT secrets, Swagger URL, Firebase setup; Android setup, base URL,
      Firebase config, build commands; Remote Config parameters.
- [ ] Build Android app and .NET 10 backend.
- [ ] Run mobile unit/integration tests.
- [ ] Run backend unit + integration tests on Testcontainers MySQL 9.
- [ ] Verify Swagger documents every endpoint and protected endpoints reject anonymous access.
- [ ] Verify no secrets committed.
- [ ] Verify ES/EN and Light/Dark coverage.
- [ ] Compare UI against `PlaySwap.pdf`; confirm only the permitted deviations differ.
- [ ] Update the status log with results, blockers and limitations.

### Not required
UI automation tests; separate black-box API test suite.

## Status log

- Baseline: Not inspected
- Approved schema extensions: none yet (see `docs/decisions.md` §6)
- Current phase: Not started
- Android build: Not run
- Backend build: Not run
- Mobile tests: Not run
- Backend tests: Not run
- Blockers: None recorded
