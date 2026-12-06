# PlaySwap — Implementation Tasks

> Read `AGENTS.md` and `docs/decisions.md` first. Work in order, one slice at a time. Inspect before editing.
> Preserve the existing UI/assets except the deviations in `docs/decisions.md` §1.
> Update checkboxes and the status log as work proceeds. A slice is done only when its **Acceptance** passes.

## Rubric tracker

Update each row with its status and evidence as work progresses.
Use Pending, In progress, Blocked, or Verified. Mark a criterion Verified
only after checking the evidence listed below.

| Criterion | Points | Status | Acceptance evidence |
|---|---:|---|---|
| Design System | 5 | Pending | Shared color, typography and spacing tokens plus reusable components used in the main flow. |
| Figma mockups | 2 | Pending | Original Figma link or official export, with the main frames matched to their implemented screens. |
| Clean Architecture | 20 | Pending | Main features separate `data`, `domain`, and `presentation`. Domain is independent of UI and infrastructure. |
| MVVM / MVI | 20 | In progress | Main screens send events to ViewModels and render state for loading, empty, success, and error. |
| Koin | 5 | Pending | The Android app starts and resolves the dependencies used by the main flow. |
| Unit and UI tests | 18 | Verified | Exchange rule and ViewModel tests passed. Both Android proposal UI tests passed on the Pixel 9 emulator. See the status log for commands and counts. |
| Firebase Remote Config | 5 | In progress | Android fetch/activate and compiled defaults implemented. Instrumented tests exercise a changed duration and offline submission. Publication and a capture from the Firebase development project remain pending. |
| Ktor REST and/or Room | 5 | Verified | Andrés verified the Android two-user flow against his SQL database, including the same accepted exchange after restarting the app (commit `ae0313f`). |
| Internal or Firebase notifications | 5 | In progress | Authenticated inbox and read state covered by host and Compose tests. The two-account demonstration against the development API remains pending. |
| Localize resource management | 5 | Pending | Spanish and English resources are used in the main flow, language switching works, and the course-required Localize integration is verified. |
| App demo | 10 | Pending | Repeatable Android demo with two users showing proposal, acceptance, persistence after restart, notification, language change, and Remote Config. |
| **Total** | **100** | | |

## First graded milestone

- [x] Record the Android build and existing test results as the baseline (Windows rerun in the status log).
- [X] Start the backend and load reproducible development data for two users.
- [x] Sign in as User A and open the correct game from the catalog or search.
- [x] Submit a temporary exchange with copies from both participants.
- [x] Sign in as User B and accept the proposal.
- [x] Restart the app and verify that both users can still see the exchange.
- [x] Verify that a failed submission shows an error and does not open confirmation (instrumented Compose test with a repository double).
- [x] Run unit tests and Android UI tests. Record commands, results, and blockers in the status log.

**Acceptance:** The Android app demonstrates the full exchange flow against the
backend, persists the correct state, and passes the relevant unit and UI tests.

## 0. Discovery and baseline

- [ ] Inspect repo root, Git status, Gradle settings/catalog, Android config, source sets, dependency versions.
- [ ] Inspect all files under `kotlin/ucb/playswap/` (DI, navigation, Ktor client, theme, feature stubs/screens).
- [x] Determine whether a backend exists; create `backend/` only if absent.
- [ ] Inspect `PlaySwap.pdf`; list screens/flows and note which match a deviation in `decisions.md` §1.
- [ ] Locate the latest local SQL schema; diff against the supplied `SwapPlayDB` script. Confirm
      `Exchange.StartDate/DueDate` are `DATETIME NULL` in the actual DB.
- [x] Check `decisions.md` §6 approval statuses and record which extensions are approved.
- [ ] Verify the MySQL EF Core provider supports .NET 10 + MySQL 9; record chosen package versions.
- [x] Record baseline Android and backend build/test status.
- [ ] Write a short dependency-aware plan in the status log.

**Acceptance:** baseline recorded in the status log; conflicts (if any) reported, not silently resolved.

## 1. Foundations

### Backend
- [x] ASP.NET Core Web API (.NET 10) with the project layout from AGENTS.md (if absent).
- [ ] EF Core + verified MySQL provider; Swagger/OpenAPI with JWT auth scheme; DI; centralized error handling
      (problem-details); logging with redaction; environment config; restrictive CORS.
- [ ] Test project with Testcontainers `mysql:9` fixture (Docker required) and an in-process `WebApplicationFactory`.
- [ ] Map all 13 tables (+ approved extensions) per AGENTS.md "Database / EF Core": reserved `User` and
      `` `Condition` `` quoted, unsigned IDs, composite keys, unique keys, indexes, checks, defaults, delete
      behaviors, UTC DATETIME.
- [ ] Compare EF model against the actual DB; no renames, no destructive migrations.
- [x] Seed script for `Console`, `Game`, `GameConsoleCompatibility` in `backend/seed/` (read-only catalog).
- [x] Write `docs/api-contract.md` skeleton (conventions: pagination, errors, auth, timestamps).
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

- [x] Confirm `UserDevice` approval status (`decisions.md` §6): pending. Android currently uses the in-app inbox.
- [ ] Implement device registration and FCM dispatch after approval.
- [ ] Verify `GET /notifications` (paginated) and `POST /notifications/{id}/read` against MySQL with both demo accounts.
      The endpoints are wired. Unread count and mark-all-as-read remain pending.
- [ ] Open the inbox from the home bell. Verify that the receiver sees the proposal, the proposer sees the
      acceptance, and a notification stays read after reopening the inbox.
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

- [x] Implement `RemoteConfigRepository` interface with Firebase implementation and compiled defaults
      (parameters in `decisions.md` §7).
- [x] Fetch/activate safely, validate values and use compiled defaults when Firebase is unavailable.
- [x] Bind proposal chips, selected duration, custom duration ceiling and distance chip options to the repository.
- [ ] Apply the configured default radius and polling interval when location search and REST chat are connected.
- [ ] Backend independently enforces max radius/duration.
- [x] Document parameters, defaults and Firebase publication steps in the README.
- [x] Test parsing, validation, offline fallback and the submitted duration from the visible form.
- [ ] Capture a published Firebase change on the Android development app.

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

### Optional coverage

A separate black-box API suite is optional. Automated Android UI tests are
required and tracked in the rubric table.

## Status log

### Windows baseline

At `d90ce58`, the repository contained the Android app with static catalog and exchange screens, two arithmetic example tests and no backend project. With the Android Studio JDK, `.\gradlew.bat :androidApp:assembleDebug :shared:testAndroidHostTest --rerun-tasks --console=plain` returned `BUILD SUCCESSFUL in 22s` (81 tasks executed). Both example tests passed.

### Exchange milestone verification

| Windows command | Verified outcome |
|---|---|
| `.\gradlew.bat :androidApp:assembleDebug :shared:testAndroidHostTest :androidApp:connectedDebugAndroidTest --console=plain` | `BUILD SUCCESSFUL in 40s`. The 7 host tests passed (2 baseline, 3 proposal rules/ViewModel, 2 Ktor MockEngine). Both instrumented Compose tests passed on the Pixel 9 emulator running Android 17. |
| `dotnet build backend/PlaySwap.slnx --no-restore --verbosity quiet` | .NET 10 build succeeded with 0 warnings and 0 errors. |
| `dotnet test backend/PlaySwap.slnx --no-restore --filter 'Category!=MySQL9' --verbosity quiet` | 18 passed. Tests cover proposal validation, receiver-only acceptance, reservation conflicts, EF model construction, anonymous requests and the Swagger contract. |

The host tests exercise both copy IDs, session restoration with test storage, unauthorized responses, duplicate submission and retry. The Compose tests use the real form and ViewModel with a repository double. Successful submission opens confirmation. A simulated conflict displays an error, retains the selected copy and keeps the form open.

### Pending acceptance on MySQL 9

- Andrés completed the manual two-user milestone, including persistence after restarting Android, in commit `ae0313f`. His exact server version, live schema comparison and automated MySQL 9 integration results were not recorded in that commit.

- The project owner confirmed that `SwapPlayDB` does not exist on the workstation. `DATABASE.txt` is the authorized schema reference. It defines 13 tables and nullable `Exchange.StartDate` and `DueDate`. All proposed schema extensions remain pending approval.
- Docker was unavailable for this run. The isolated development service in `backend/compose.yaml` targets MySQL 9 on loopback port 3309 with its own volume. Loading the development schema and demo accounts, comparing the live DDL with the snapshot, and checking EF mappings against that instance remain pending.
- Run `dotnet test backend/PlaySwap.slnx --filter 'Category=MySQL9'` when Docker is available. The authored Testcontainers case checks two concurrent acceptances, copy reservations, notifications and visibility from a fresh database context.
- The design reference reviewed was `SwapPlay mockup.pdf` (19 pages), including home/search (5/12), comparison (6), proposal (7), confirmation (8), exchanges (10) and login (16). Full visual verification remains pending.

### Earlier verification in the source checkout

- `dotnet test backend/PlaySwap.Tests/PlaySwap.Tests.csproj --filter 'Category!=MySQL9'`: 20 passed.
  Includes anonymous access checks for both inbox routes and Swagger coverage.
- Shared Android Kotlin compiled and the seven existing Android host tests passed. Full APK assembly
  was blocked in that checkout by Windows denying execution of `protoc` (`CreateProcess` error 623).
- MySQL-backed inbox verification remains pending. Use the same two accounts from the manual exchange check.

### Integrated inbox and Android Remote Config

The working branch already contained Andrés's commit `ae0313f`. The authenticated inbox, home bell, localized text, navigation and API contract were integrated from the other checkout based on that commit, including its untracked notification sources. The first graded milestone checkboxes above preserve his manual results.

| Command | Outcome in the integrated checkout |
|---|---|
| `.\gradlew.bat :androidApp:assembleDebug :shared:testAndroidHostTest :androidApp:connectedDebugAndroidTest --console=plain` | `BUILD SUCCESSFUL in 35s`. Debug APK assembled. JUnit reports confirm 12 host tests and 4 instrumented tests passed, with zero skipped, on Windows and the Pixel 9 Android 17 emulator respectively. |
| `dotnet test backend/PlaySwap.slnx --no-restore --filter 'Category!=MySQL9' --verbosity quiet` | 20 passed. Includes anonymous requests to both inbox routes and Swagger registration. |
| `dotnet test backend/PlaySwap.slnx --no-build --filter 'Category=MySQL9' --logger 'console;verbosity=normal'` | 1 infrastructure failure before database assertions. Testcontainers reported `DockerUnavailableException` connecting to `npipe://./pipe/docker_engine`. MySQL 9 verification remains pending. |

The instrumented tests cover marking and reopening the inbox using a test repository, two submissions with Firebase unavailable (success and exchange conflict), and visible remote chips with a 21-day proposal using injected parameters. Host tests cover the authenticated notifications client, malformed parameters, the backend duration ceiling and a delayed fetch after the user has selected a duration.

The MySQL 9 test now exercises the authenticated inbox for both recipients after proposal and acceptance, checks ownership and reads the persisted flag in a fresh request. Its fixture mounts the DDL as an initialization SQL file. The schema and Andrés's development database were not modified.

**Manual inbox check for Andrés:** from a new exchange, B sees the proposal, marks it read and reopens the bell. After B accepts, A sees the acceptance and repeats the read/reopen check. Record the exchange ID, server version and outcome for each account. This workstation had no available development API on port 5080 or MySQL on port 3309. The previous exchange/restart evidence stands independently of this check.

**Remote Config demo:** follow the README to publish `[3,21,30]` with a default of `21` in the development project and reopen the proposal. The device tests use injected values and an injected Firebase outage. Publication, fetch from that live template and the before/after capture are still pending. The backend continues to enforce 90 days independently.
