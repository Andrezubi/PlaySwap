---

## Profile registration and interactive location picker

### Implementation scope

- [x] Add registration API contract.
- [x] Add user registration endpoint.
- [x] Add public console catalog endpoint.
- [x] Validate user information and coordinates.
- [x] Hash passwords using ASP.NET Core Identity.
- [x] Persist users and selected consoles in a transaction.
- [x] Add backend registration tests.
- [ ] Verify functional Android registration.
- [ ] Verify real console catalog in the Android application.
- [ ] Verify interactive Leaflet map on Android.
- [ ] Verify coordinate selection and confirmation.
- [ ] Verify coordinate removal and cancellation.
- [ ] Verify persistence from Android to MySQL.
- [ ] Execute new frontend automated tests.
- [ ] Execute regression tests.
- [ ] Capture final evidence.

| Criterio | Puntos | Estado | Evidencia de entrega |
|---|---:|---|---|
| Design System | 5 | Verified | Paletas Light/Dark en `PlaySwapTheme.kt`. Detalle, envío y confirmación usan el mismo `PlaySwapAction`. Formulario, tarjetas, encabezados y barra inferior reutilizan estilos. Capturas del APK en `docs/evidence/`. |
| Figma mockups | 2 | Verified | Commit `24c5f38`, exportación oficial de 17 frames. 17 hashes SHA-256 cotejados. El inventario enlaza el original y compara login, búsqueda, detalle, solicitud, confirmación, activos y configuración con Android. |
| Clean Architecture | 20 | Verified | Recorrido Compose → ViewModel → interfaz de dominio → repositorio REST → DTO y vuelta al estado. `Proposal.kt` valida copias/duración y calcula vencimiento. El dominio del recorrido carece de importaciones de UI, Firebase o Ktor. Rutas por acción en README. |
| MVVM / MVI | 20 | Verified | Estado de solo lectura, recolección con ciclo de vida, guardas de envío y efectos de éxito. El error conserva el formulario. Las pruebas cubren doble toque, conflicto, cambio tardío de configuración y reapertura de bandeja. |
| Koin | 5 | Verified | `DeliveryUiTest.applicationStartsWithTheDemoGraph` y ensayo de las dos cuentas con el grafo de `MainApplication`. Se resolvieron sesión, Ktor, Remote Config, repositorios y ViewModels en Android. |
| Unit and UI tests | 18 | Verified | 13 host, 6 instrumentadas de rutina. Propuesta exitosa abre confirmación, el conflicto muestra error y conserva selección. 21 pruebas backend más integración MySQL portátil. Testcontainers se registra por separado. |
| Firebase Remote Config | 5 | Verified | Compilado 7/**14**/30 con fallo inyectado. 21 seleccionado y enviado con parámetros inyectados. Firebase de `playswap-86ae5` devolvió **7**/15/30 con ambas claves de origen remoto. El formulario real mostró 15. Publicar 21 sigue siendo una acción opcional del administrador. |
| Ktor REST | 5 | Verified | Andrés verificó el intercambio y reinicio en `ae0313f`. Se repitió con el APK, JWT, API .NET y MySQL 9.5.0 locales. Activos devolvió el mismo ID para los dos participantes. |
| Internal or Firebase notifications | 5 | In progress | Camino interno verificado. Sofía recibió la propuesta y Mateo la aceptación, ambos marcaron leída y reabrieron. La prueba SQL también comprueba propiedad y lectura persistida. El equipo confirmó push del sistema. Registro de dispositivos en Firestore, envío FCM y punto de no leídas añadidos. Falta verificar la entrega real en Android. |
| Localize resource management | 5 | In progress | Recursos ES/EN con las mismas claves y formatos. Configuración cambia el idioma, se traduce un evento existente y la preferencia se restaura tras reiniciar. Falta identificar con el docente la herramienta o integración «Localize» exigida. |
| App demo | 10 | Verified | Guion de cuatro minutos, seed repetible y ensayo instrumentado de cinco etapas con dos cuentas y reinicios reales. Los comandos de MySQL, API, emulador y pruebas están en README. |

### Database

The approved database schema is preserved.

The implementation reuses the existing User.Latitude
and User.Longitude fields, both nullable and defined
as DECIMAL(10,7).

No schema extensions have been applied.

### Observed backend results

## 0. Discovery and baseline

- [x] Inspect repo root, Git status, Gradle settings/catalog, Android config, source sets, dependency versions.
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
- [x] README: local setup, MySQL 9 config, required env vars (DB, JWT, Firebase), Swagger URL.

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

- [x] Backend `GET/POST/DELETE /library/copies` for the authenticated owner (`PUT` edit pending). Validate Game+Console
      compatibility, `Condition` ∈ {Excellent, Good, Fair, Poor}, owner-editable `ListingStatus` ∈
      {Available, Inactive} (`Reserved` y `Exchanged` los controla el intercambio activo).
- [x] Block delete of copies in an `Accepted` exchange (409).
- [ ] Copy photo upload (`PUT /library/copies/{id}/picture`), ownership enforced.
- [x] Backend `GET/POST/DELETE /wishlist`; unique `(UserId, GameId)` → 409 on duplicate.
- [x] Mobile: connect "Mis juegos" (Tengo / Busco tabs), add/remove copy, add/remove wishlist, catalog organized by console with search bar, Firebase image identifier resolution with bundled fallback.
- [ ] Tests: validation, ownership/IDOR, duplicate wishlist, reserved-copy protection, upload failures, mappers,
      ViewModels (unit/API/domain tests added; upload & MySQL integration tests pending).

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

- [x] Backend `POST /exchanges` (proposal): proposer from claims; receiver ≠ proposer; ≥1 copy per side; each
      copy `Available` and owned by the side offering it; no duplicate copies; `DueDate >= StartDate`; max
      duration validated; finds or creates the conversation for the two participants; creates `ExchangeProposed` notification.
- [ ] Backend `GET /exchanges?tab=pending|active|history` (paginated, participant-only), `GET /exchanges/{id}`.
- [x] Backend `POST /exchanges/{id}/accept|reject|confirm-return` con permisos por participante.
- [x] La aceptación bloquea y reserva todas las copias. La segunda confirmación libera todas y registra CompletedAt en la misma transacción.
- [ ] Cancelación según `decisions.md` §2, fuera de esta revisión.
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

- [x] Backend `GET /conversations`, `GET /conversations/{id}`, `POST /conversations/direct` (find-or-create for a
      user pair, no duplicates), `GET /conversations/{id}/messages?beforeMessageId&limit`,
      `POST /conversations/{id}/messages`, `POST /conversations/{id}/read`.
- [x] Participant-only; sender from claims; message length validation; `NewMessage` notification; no message
      content in logs.
- [x] Mobile: connect chat (without meeting buttons / presence), history pagination, send, read state, polling
      interval from Remote Config default, one-time effects via SharedFlow.
- [x] Tests: membership/IDOR, pagination, duplicate-pair prevention, notification creation, mappers, ViewModels.

**Acceptance:** two users can chat, history paginates, non-members get 404; tests pass.

**Validación Android.** El registro al final recoge las pruebas Compose del chat y el recorrido de Mateo y Sofía en dos emuladores.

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

- [x] Choose the approved Firestore device registry instead of a MySQL schema change (see `decisions.md` §6).
- [x] Registro Firestore y despacho FCM implementados con Firebase Admin. Verificación de entrega real pendiente.
- [x] Verify `GET /notifications` (paginated) and `POST /notifications/{id}/read` against MySQL with both demo accounts.
      The endpoints are wired. Unread count and mark-all-as-read remain pending.
- [x] Open the inbox from the home bell. Verify that the receiver sees the proposal, the proposer sees the
      acceptance, and a notification stays read after reopening the inbox.
- [ ] Verify `PUT /devices/push` and `POST /devices/push/unregister` against Firestore with both demo users.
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
- [x] Capture a published Firebase change on the Android development app.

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
- [x] Build Android app and .NET 10 backend.
- [x] Run mobile unit/integration tests.
- [ ] Run backend unit + integration tests on Testcontainers MySQL 9.
- [ ] Verify Swagger documents every endpoint and protected endpoints reject anonymous access.
- [ ] Verify no secrets committed.
- [ ] Verify ES/EN and Light/Dark coverage.
- [ ] Compare UI against `PlaySwap.pdf`; confirm only the permitted deviations differ.
- [x] Update the status log with results, blockers and limitations.

### Optional coverage

A separate black-box API suite is optional. Automated Android UI tests are
required and tracked in the rubric table.

## Status log

### Revisión previa a la entrega · 6 de diciembre de 2026

Rama limpia al inicio, `marvin/implementacion-playswap` en `40f2ed2`. Se conserva la verificación manual de Andrés en `ae0313f`. Revisados Gradle, recursos, navegación, Koin, pantallas, backend y contrato. `DATABASE.txt` contiene 13 tablas y ambas fechas admiten NULL. Sin servicio en 3306/3309 ni Docker en la instalación detectada. El checkout contiene el inventario de Figma y los drawables. El PDF no apareció en la rama. Posteriormente se localizaron los 17 frames de la exportación oficial en el historial Git y se usaron para la comparación. La aplicación Android de este HEAD está registrada en `playswap-86ae5`.

### Windows baseline

At `d90ce58`, the repository contained the Android app with static catalog and exchange screens, two arithmetic example tests and no backend project. With the Android Studio JDK, `.\gradlew.bat :androidApp:assembleDebug :shared:testAndroidHostTest --rerun-tasks --console=plain` returned `BUILD SUCCESSFUL in 22s` (81 tasks executed). Both example tests passed.

### Exchange milestone verification

| Windows command | Verified outcome |
|---|---|
| dotnet build backend/PlaySwap.slnx | Build succeeded. Initial xUnit2031 warning was addressed. |
| dotnet test backend/PlaySwap.Tests/PlaySwap.Tests.csproj --filter "FullyQualifiedName~RegistrationTests&Category!=MySQL9" | 17 passed, 0 failed. |
| dotnet test backend/PlaySwap.Tests/PlaySwap.Tests.csproj --filter "FullyQualifiedName~RegistrationTests&Category=MySQL9" | 1 passed, 0 failed. |

MySQL integration verified registration, stored
coordinates, password hashing, console relationships,
duplicate account rejection and login.

The integration test used an isolated MySQL 9 container.

### Frontend verification

| Verification | Result |
|---|---|
| Android assembly after second delivery | BUILD SUCCESSFUL, reported with cached tasks. |
| Android assembly after map implementation | Pending |
| RegistrationApiTest | 7 tests authored; execution pending |
| RegistrationViewModelTest | 15 tests authored; execution pending |
| LocationPickerTest | 15 tests authored; execution pending |
| ProfileCreationUiTest | 6 tests authored; execution pending |
| Existing frontend regression tests | Pending |
| Live registration from Android | Pending |
| MySQL coordinate verification from Android | Pending |

### Academic rubric contribution

This functionality contributes evidence to:

- REST connectivity through Ktor.
- Clean Architecture.
- ViewModel and immutable UI state.
- Unit and integration testing.
- Compose UI testing.
- Spanish and English localization.
- Backend persistence using the approved MySQL schema.

The existing eleven-criterion project checklist remains
the authoritative rubric record.

Do not close unrelated project criteria based solely
on registration tests.

### End-to-end evidence

- Android device or emulator: pending
- Android API level: pending
- MySQL server version: pending
- Registered test username: pending
- Selected latitude: pending
- Selected longitude: pending
- Stored latitude: pending
- Stored longitude: pending
- Login result: pending
- Screenshot references: pending
- Commit references: pending

### Documentation

See [Profile registration and location picker](docs/profile-registration.md).

| Pendiente | Responsable y siguiente paso |
|---|---|
| Exigencia concreta de Localize | Docente: identificar el producto y la evidencia que evalúa. Equipo: asociar los recursos ES/EN existentes si exige una plataforma. |
| Notificación del sistema / FCM | Configurar credenciales del backend y probar la entrega FCM con dos dispositivos y la app destinataria en segundo plano. |
| Ejecución de Testcontainers | Marvin o CI: iniciar Docker con contenedores Linux y ejecutar el comando `Category=MySQL9` sin el lanzador portátil. |
| Publicar exactamente 21 si se desea durante la defensa | Administrador del proyecto de desarrollo autorizado: publicar opciones `[3,21,30]` y predeterminado `21`, anotar versión y capturar el formulario nuevo. Este checkout apunta a `playswap-86ae5`. No consta acceso de edición a `dispositivos-moviles-23f66`. |
| Alcance visual y de plataforma | El inventario conserva el enlace a la exportación oficial. La comparación muestra las ocho pantallas lado a lado. Verificación de esta entrega en Android. Las funciones secundarias y su paridad visual completa conservan el estado del backlog. |


## Conversaciones — inspección del 6 de diciembre de 2026

Baseline: `8e1dff2`, árbol limpio antes de editar (`git --git-dir=.git --work-tree=. status --short`). Revisados catálogo y Gradle KMP, navegación, Koin, sesión/Ktor, temas y recursos ES/EN, pantallas existentes, API .NET y mapeos EF, `DATABASE.txt`, decisiones y contrato. Chat era una maqueta con datos fijos; las propuestas ya persisten Conversation. No se cambia esquema ni versiones. `PlaySwap.pdf` no está en el checkout: se inspeccionó la exportación oficial `09_chat-screen.png` del commit `24c5f38` como referencia visual. No hay conexión configurada a una BD de desarrollo activa; se verificará el esquema con una instancia desechable MySQL 9. No se usan datos ni credenciales de producción.


### Conversaciones — resultados del 7 de diciembre de 2026

- Implementados los seis endpoints y DTOs del contrato. JWT y pertenencia se verifican en el backend. Los mensajes nuevos y su notificación se guardan juntos; envío/lectura toman el mismo bloqueo de conversación para no marcar llegadas posteriores como leídas. La creación directa bloquea los dos usuarios en orden ascendente y evita duplicados entre procesos. Sin cambios de esquema ni de versiones.
- Android/KMP conectado con Koin, navegación por conversación/usuario/intercambio, estados inmutables y efectos SharedFlow, borrador conservado al fallar, guardas contra doble envío, historial con cursor, sondeo ligado al ciclo de vida y a Remote Config (defecto 5 segundos). Se recorre el intervalo nuevo completo aunque lleguen más de 50 mensajes entre consultas. Entrada desde detalle del juego, tarjeta de intercambio, listado de conversaciones y notificación NewMessage.
- ES/EN: 135 claves por idioma, cero diferencias de nombres. El chat utiliza las paletas existentes Light/Dark. Dominio del chat sin importaciones de Compose, Ktor, Android o Firebase. `git diff --check` correcto.

| Comando / comprobación | Resultado observado |
|---|---|
| `dotnet test backend/PlaySwap.Tests/PlaySwap.Tests.csproj --no-restore --filter 'Category!=MySQL9' -m:1 -p:UseSharedCompilation=false` | 51 aprobadas después de corregir la proyección de conversación para el proveedor MySQL. Backend .NET 10 compilado. |
| MySQL Community 9.5.0 Windows, instancia nueva y desechable, snapshot `DATABASE.txt`; `dotnet test backend/PlaySwap.Tests/PlaySwap.Tests.csproj --no-build --no-restore --filter 'Category=MySQL9' --verbosity normal` | 1 integración aprobada. Inspección: 13 tablas; StartDate/DueDate DATETIME NULL. Incluye intercambio previo, ocho creaciones directas simultáneas en ambas direcciones, una sola conversación directa, separación de conversación del intercambio, 55 mensajes y sus notificaciones, páginas 50+5 sin duplicados, lectura parcial que deja 5 pendientes, lectura completa, respuesta y 404 para el tercero en consulta/envío/lectura. |
| Preparación de esa instancia | Se usó una copia de `Start-PortableDemo.ps1` en el área de trabajo: raíz de proyecto explícita, sin enumeración global de puertos (denegada por el entorno), y ejecución del test ya compilado sin restore. El test conserva su guardia de directorio temporal desechable y base inicialmente vacía. El servidor se detuvo al finalizar. Docker/Testcontainers sigue sin ejecutarse en este equipo. |
| Compilación Android normal | El código compartido del chat compiló. El build completo encontró un fallo preexistente de Windows al lanzar `protoc-3.25.1-windows-x86_64.exe` (DLL 623) para `LogApi.proto`, sin consumidores en fuentes Android. No se cambiaron versiones ni protecciones del sistema. |
| AVD Pixel_10_Pro_XL | No arrancó: no hay acceso a aceleración de hardware desde este entorno. `ChatUiTest` contiene escenarios de envío correcto y fallido; su ejecución en dispositivo, comparación visual y ensayo de dos cuentas con el APK siguen pendientes. iOS no compilado en Windows. |

La aceptación completa en dispositivo permanece pendiente. Los resultados siguientes, si existen, corresponden al cierre de la compilación Kotlin y al empaquetado de comprobación.


**Cierre de compilación Kotlin y empaquetado de comprobación.** Tras corregir el uso de recursos del icono de envío (se reutiliza `SendIcon` del proyecto con etiqueta accesible ES/EN) y mostrar carga desde el inicio de la consulta de configuración, se repitieron las comprobaciones sobre las fuentes finales. Resultado: **24 pruebas host aprobadas, 0 fallos** (incluye 5 de `ChatViewModelTest` y 1 de `ChatRepositoryTest`), APK debug y APK de pruebas instrumentadas compilados. Las pruebas de interfaz están compiladas, pero no ejecutadas en dispositivo.

Comando final ejecutado en una sola instancia de Gradle (JAVA_HOME = JBR de Android Studio):

```powershell
.\gradlew.bat :shared:testAndroidHostTest :androidApp:assembleDebug :androidApp:assembleDebugAndroidTest --init-script C:\Users\brend\Documents\Codex\2026-12-06\est\work\skip-unused-proto.gradle --no-daemon --max-workers=1 '-Pkotlin.compiler.execution.strategy=in-process' '-Pkotlin.incremental=false' '-Dorg.gradle.jvmargs=-Xmx1536m -Dfile.encoding=UTF-8' --no-configuration-cache --console=plain
```

El init script de verificación, externo al repositorio, deshabilita **únicamente** `androidApp:generateDebugProto` para el archivo preexistente y no utilizado `LogApi.proto`. Las versiones y los scripts Gradle del proyecto permanecen intactos. El APK generado es de comprobación y no acredita que el build normal de protobuf funcione en este Windows. Una exclusión con `-x` no bastó por la relación del proveedor de salidas con Kotlin; se utilizó `enabled = false` en el init script. Se detuvieron las compilaciones simultáneas y se desactivó la caché incremental para evitar interferencias locales. La ejecución final produjo `BUILD SUCCESSFUL`.

Verificaciones que permanecen pendientes: `ChatUiTest` en dispositivo/AVD funcional, comparación visual Light/Dark y ES/EN con el frame 09, recorrido de dos cuentas desde el APK con reinicio, build Android normal con `protoc` operativo e iOS en un equipo compatible. Las pruebas backend con MySQL sí realizaron lectura y escritura reales y volvieron a consultar mediante solicitudes JWT independientes.


## Pestaña Chats y demo Docker — 7 de diciembre de 2026

Solicitud del usuario: posponer Firebase, usar el seed MySQL con las cuentas demo y dar a Chats una pestaña principal. Inspeccionados adjunto SQL, catálogo actual, Compose, DemoUsers, navegación y las siete barras existentes. El catálogo actual ya contiene seis consolas, 19 juegos y las claves de imagen solicitadas; se conserva sin sobrescribirlo. El suplemento adjunto no es un seed completo ni crea usuarios.

Implementado: pestaña Chats (ID 5) entre Intercambios y Perfil conservando los IDs 0–4, navegación desde todas las pantallas con barra, barra propia del listado de conversaciones y acción Nuevo chat sin propuesta. Se conservan los accesos desde juego/intercambio. Icono Canvas compatible con Android y tres textos ES/EN. Añadido Start-DockerDemo.ps1 para contraseñas ocultas, Compose MySQL 9, importación idempotente del catálogo y seed de cuentas, comprobación de datos y arranque de API local. No se borra ningún volumen ni se cambian contraseñas de cuentas existentes.

Estado inicial del motor: Docker instalado; `docker info` y `docker desktop status` no encontraron el motor Linux. `docker desktop start --detach` anunció el inicio, pero las consultas posteriores no encontraron el motor. Se pidió al usuario abrir Docker Desktop. La ejecución real del seed en Docker queda pendiente de verificación; no se acredita con la prueba MySQL portátil previa.


**Verificación de pestaña y preparación Docker:** `Start-DockerDemo.ps1` pasó el parser de PowerShell (0 errores). `docker compose -p playswap-chat-config-check -f backend/compose.yaml config --quiet`, con claves efímeras en variables de proceso, finalizó correctamente sin imprimir secretos. El usuario confirmó Docker iniciado, pero `docker info` y `docker ps` devolvieron permiso denegado en el canal local `dockerDesktopLinuxEngine`. La herramienta de permisos no pudo representar ese canal. Por tanto no se creó ni se cargó un contenedor desde el agente; se entregó al usuario el comando exacto del lanzador para ejecutar en su consola y elegir sus claves. La consulta posterior a Swagger local no encontró todavía una API disponible. La confirmación de carga/arranque de esa demo sigue pendiente del usuario.

**Android:** `:shared:testAndroidHostTest :androidApp:assembleDebug :androidApp:assembleDebugAndroidTest` terminó `BUILD SUCCESSFUL` (7m 1s), con 24 pruebas host, 0 fallos y 0 errores. Se usaron los mismos parámetros de compilación y el init script externo de la verificación anterior para omitir solo el generador protobuf no utilizado, además de un único worker y compilación sin caché incremental. Las pruebas instrumentadas están compiladas, pero no ejecutadas. Los 138 nombres de recursos ES/EN coinciden. Los IDs de las cinco pestañas previas se conservan; Chats es 5. Tras el build solo se quitaron espacios al final de líneas sin cambiar tokens del código. No se repitió la suite backend porque no se cambió su implementación.

**Comprobación posterior con el usuario, 7 de diciembre de 2026:** el usuario inició Docker y la demo. Se obtuvo HTTP 200 del Swagger local, con las rutas de conversaciones y mensajes presentes. Una solicitud de login con una cuenta de comprobación inexistente devolvió 401 tras consultar la tabla User, confirmando la conexión API–MySQL sin usar las contraseñas del usuario. En el teléfono físico se configuró el puente USB mediante ADB reverse para el puerto 5080. El usuario confirmó primero el inicio de sesión y después que el chat funciona, antes de solicitar publicar la rama adrian/chats. Esta es evidencia manual del usuario, no una ejecución de ChatUiTest ni una verificación de Firebase. El acceso directo del agente al motor Docker continuó denegado; no se atribuye al agente la carga del contenedor. La revisión visual exhaustiva de ambos idiomas/temas y las pruebas instrumentadas siguen pendientes.

## PR de Adrián · devolución bilateral y chats (7 de diciembre)

Base local y remota `82dc79f` en `adrian/chats`, OriginalUI `d90ce58`. Parche FCM preexistente (22 archivos rastreados modificados y 3 nuevos). Revisados contrato, decisiones, Gradle, navegación, DI, recursos, tema, pantallas, servicios y DATABASE.txt. El lanzador portátil arrancó MySQL 9.5.0 con 13 tablas y StartDate/DueDate DATETIME nullable. La integración previa pasó 1/1. Referencia visual: export oficial en `24c5f38`; PlaySwap.pdf ausente del proyecto y Descargas.

### Evidencia de esta revisión

- **Backend.** `dotnet build backend/PlaySwap.slnx --verbosity quiet` pasó con 0 advertencias y 0 errores. `dotnet test backend/PlaySwap.slnx --no-build --filter 'Category!=MySQL9' --verbosity quiet` pasó 56/56.
- **Persistencia y concurrencia.** `.\backend\Start-PortableDemo.ps1 -MySqlBin "$env:TEMP/playswap-mysql-9.5.0-bin/mysql-9.5.0-winx64/bin" -IntegrationTest` pasó 1/1 sobre MySQL 9.5.0. La integración incluye propuestas solapadas, 409 al ofrecer o aceptar copias ocupadas, rechazo sin liberar la reserva de otro intercambio, historial y búsqueda de ambos participantes. Comprueba las dos orientaciones del chat, acceso exclusivo, aviso MySQL del destinatario y llamada al despachador de push mediante un doble.
- **Devolución.** Dos solicitudes simultáneas de la misma cuenta dejan solo su lado en Exchanged. La otra cuenta conserva Reserved. Se probaron eliminación bloqueada en ambos estados, segunda confirmación, reintentos después de completar sin cambiar CompletedAt, orden inverso, propuesta con tres copias y reintento antiguo tras reutilizarlas. Las copias finales volvieron a Available.
- **Docker.** `dotnet test backend/PlaySwap.slnx --no-build --filter 'Category=MySQL9' --logger 'console;verbosity=normal'` devolvió `DockerUnavailableException` antes de crear el contenedor. La ejecución sobre MySQL portátil se registró por separado.
- **Dos sesiones Android.** La API local se inició con `Start-PortableDemo.ps1`, catálogo y claves efímeras. La prueba utilizó Mateo en `emulator-5554` y Sofía en el AVD temporal independiente `emulator-5556`. El intento inicial de compartir el AVD abierto falló por el bloqueo del emulador. Se completó el recorrido de `.\androidApp\Test-BilateralDemo.ps1 -MateoDevice emulator-5554 -SofiaDevice emulator-5556` por fases con `-Step`. Sofía rechazó y ambos reabrieron Historial. En una nueva propuesta Sofía aceptó mientras Mateo tenía otra solicitud abierta: el envío de Mateo mostró el error en el formulario. Sofía envió «Hola Mateo». Se verificaron los títulos invertidos y el prefijo solo para Sofía. La campana de Mateo perdió el punto al leer el último aviso. Se corrigieron dos esperas de la prueba instrumentada: confirmación de envío en la lista de mensajes y consulta del punto en el árbol semántico sin fusionar.
- **Reapertura.** Mateo confirmó, reabrió la app, observó el estado de espera y reenvió la petición autenticada. El intercambio siguió activo. Sofía lo completó. Tras reiniciar los procesos, ambos vieron Completado y recuperaron la copia de la otra cuenta en Buscar. La verificación del gesto inyectó un deslizamiento real desde el borde izquierdo de Tus chats y volvió al historial anterior en modo de navegación por gestos.
- **Referencia visual.** Cotejados `origin/OriginalUI` (commit `d90ce58`) y el export oficial de Figma (en particular el frame 10). Se recuperaron la superficie de la tarjeta, la insignia de estado, las portadas verticales y las pestañas. Para el avatar sin foto se usa la inicial del participante. Se revisaron capturas de Mateo en inglés/claro y de Sofía en español/oscuro. [Comparación con el frame y capturas del APK](docs/evidence/chats-devolucion.jpg).
- **FCM real pendiente.** El proyecto cliente del APK es `playswap-86ae5`. No se encontró ADC configurada para el backend ni valores de `Push__ProjectId` y `Push__Environment`. No se pudo inspeccionar la base Firestore del proyecto. Ambos emuladores mostraron `playswap_events`, importancia 3, sonido `content://settings/system/notification_sound` en `adb -s <serial> shell dumpsys notification`. La prueba de la campana usa el evento de chat real de la API. La aparición en la barra del sistema y el sonido audible siguen pendientes. Pasos en README, sección «Verificar la entrega push en segundo plano».
- **Compilación Android y host.** Con `JAVA_HOME=C:/Program Files/Android/Android Studio/jbr` y `GRADLE_USER_HOME=%USERPROFILE%/.gradle`, `.\gradlew.bat :androidApp:assembleDebug :shared:testAndroidHostTest :androidApp:connectedDebugAndroidTest --console=plain` terminó `BUILD SUCCESSFUL` en 37 s. APK debug generado y 25 pruebas host aprobadas. Los informes XML del último recorrido de rutina registraron **8 aprobadas y 2 omitidas por parámetros en cada uno de los dos AVD**, cero errores y fallos. La demo real se ejecutó aparte, compilando también `:androidApp:assembleDebugAndroidTest`.
- **Remote Config.** Con ambos APK instalados, `adb -s emulator-5554 shell am instrument -w -e class ucb.playswap.PublishedConfigTest -e publishedConfig true ucb.playswap.test/androidx.test.runner.AndroidJUnitRunner` pasó 1/1 contra la plantilla publicada. Esta prueba usa el SDK cliente y acredita únicamente Remote Config.
- **Entrega local.** `git diff --check` limpio. El esquema y el seed no tienen cambios en el diff. Las sesiones de integración usaron una instancia desechable, independiente de la base del PR.
- Al cierre se repitió la integración portátil (1/1), y `git ls-remote origin refs/heads/adrian/chats` seguía en `82dc79f`. Se cerraron la API y el AVD temporales de la prueba y se retiró el archivo de claves efímeras.

## Navegación principal y conversación por pareja

Base `3766c73` de `adrian/chats`, árbol limpio al iniciar. Revisados AGENTS, decisiones, tareas, catálogo Gradle, navegación, pantallas, DI, API, esquema y export oficial de Figma. Conversation.ExchangeId admite un intercambio por fila histórica. Exchange ya guarda los dos usuarios de cada propuesta. Se usa esa relación para el chat por pareja sin migración. Solo aparece el emulador en ADB.

- **Navegación.** El deslizamiento de izquierda a derecha recorre Inicio → Buscar → Mis juegos → Intercambios → Chats. La prueba instrumentada recorrió la secuencia y su inversa, intentó ir más allá de ambos extremos y comprobó el indicador tras gestos y toques. Buscar retuvo el texto y Mis juegos conservó el desplazamiento de la cuadrícula. También se probaron el campo editable, la tira horizontal de filtros, el scroll vertical y Atrás. Perfil sigue accesible por toque. La transición horizontal dura 180 ms.
- **Una conversación para dos participantes.** Mateo escribió «Primer intercambio» antes del rechazo de Sofía. Tras la segunda propuesta había una sola fila, el mensaje anterior seguía presente y desde la cabecera se abrían los intercambios pendientes y rechazados. Después del mensaje de Sofía, Mateo vio su nombre en la vista previa y Sofía vio «Tú:». La integración MySQL también probó el acceso concurrente al chat directo, mensajes repartidos entre IDs históricos, paginación, lectura y referencias de notificaciones antiguas.
- **Intercambio y bandeja.** Sofía aceptó la segunda propuesta mientras Mateo tenía abierto otro formulario para la misma copia. Mateo vio el conflicto en el formulario. La bandeja recibió el aviso y la campana perdió el punto al leer el último. La primera devolución y su reintento mantuvieron el intercambio activo; la segunda lo completó. Ambas sesiones reabrieron la app y comprobaron el historial y la disponibilidad final de las copias.
- **Comparación visual.** Revisados OriginalUI y el frame 10 del export oficial de Figma frente a las capturas del APK. La comparación muestra la barra, el mismo último mensaje desde ambas cuentas y dos estados históricos distintos para la pareja. [Frame de Figma y capturas de Sofía y Mateo](docs/evidence/chat-por-pareja.jpg).
- **FCM.** En esta sesión ADB solo mostró emuladores. La API local carecía de credenciales autorizadas y de la configuración de envío. El estado de la base Firestore remota no se pudo verificar. Siguen pendientes la recepción automática en la barra del Samsung en segundo plano y, por separado, la comprobación audible. El README detalla la configuración de `playswap-86ae5` y el orden de las comprobaciones antes de abrir la campana.

### Comandos y resultados de la revisión

| Verificación | Comando en PowerShell desde la raíz | Resultado |
| --- | --- | --- |
| Backend .NET 10 | `dotnet build backend/PlaySwap.slnx --verbosity quiet` | 0 errores, 0 advertencias |
| Backend sin MySQL | `dotnet test backend/PlaySwap.slnx --no-build --filter 'Category!=MySQL9' --verbosity quiet` | 56/56 |
| Integración transaccional real | `.\backend\Start-PortableDemo.ps1 -MySqlBin "$env:TEMP/playswap-mysql-9.5.0-bin/mysql-9.5.0-winx64/bin" -IntegrationTest` | 1/1 en MySQL 9.5.0 temporal. Se inspeccionaron 13 tablas y las dos fechas DATETIME nullable |
| Compilación, host y Compose UI | `$env:JAVA_HOME='C:/Program Files/Android/Android Studio/jbr'; $env:GRADLE_USER_HOME="$env:USERPROFILE/.gradle"; .\gradlew.bat :androidApp:assembleDebug :shared:testAndroidHostTest :androidApp:connectedDebugAndroidTest --console=plain` | BUILD SUCCESSFUL. APK debug, 26/26 de host y 8/8 UI en cada AVD. Las dos pruebas que requieren parámetros quedaron omitidas en cada corrida ordinaria |
| Demo instrumentada con API y MySQL | `.\backend\Start-PortableDemo.ps1 -MySqlBin "$env:TEMP/playswap-mysql-9.5.0-bin/mysql-9.5.0-winx64/bin"` y en otra consola `.\androidApp\Test-BilateralDemo.ps1 -MateoDevice emulator-5554 -SofiaDevice emulator-5556` | Recorrido bilateral con cuentas de prueba. Se reinicia el proceso de la app entre fases |
| Canal Android | `adb -s <serial> shell dumpsys notification` | En ambos AVD, `playswap_events` con importancia 3 y `content://settings/system/notification_sound`. Pendiente la prueba audible en Samsung |

La suite de UI detectó que un refresco podía borrar el error de envío antes de reintentarlo. El error se conserva ahora junto al borrador, con una prueba host que avanza el reloj hasta el siguiente refresco y una prueba Compose que comprueba que el botón de envío vuelve a habilitarse.

La repetición completa con el APK y la API finales pasó desde una base recién inicializada, incluido el reintento de Mateo y la reapertura de ambas cuentas. Se cerraron la API y el AVD temporales y se retiró el archivo de claves de prueba. `git diff --check` pasó. `git ls-remote origin refs/heads/adrian/chats` confirmó la misma base `3766c73` al cierre. El diff queda local para revisión.

### Corrección del sentido del gesto

La decisión anterior se invirtió. Hacia la izquierda se avanza y la nueva pestaña entra desde la derecha. Hacia la derecha se retrocede con la transición inversa. Pasó `.\gradlew.bat :androidApp:assembleDebug :shared:testAndroidHostTest :androidApp:assembleDebugAndroidTest --console=plain`. La fase instrumentada `swipeTabs` pasó en `emulator-5554` con la API local y confirmó Inicio → Buscar hacia la izquierda, Buscar → Inicio hacia la derecha, ambos límites, el orden, la selección por toque y el estado conservado.

### Remaining limitations

- iOS requires build and runtime verification on macOS.
- The interactive map requires internet connectivity.
- Address search and GPS auto-location are not implemented.
- Profile picture upload is outside this registration scope.
- Visual parity with the official design requires review.
- Entity Framework boolean default warnings remain under
  the existing backend configuration.


## Profile Registration — Design System Integration

The registration screens and interactive location
picker were refactored to reuse the existing
PlaySwap Design System.

### Changes

- [x] Remove independent registration color constants.
- [x] Reuse MaterialTheme.colorScheme.
- [x] Reuse MaterialTheme.typography.
- [x] Reuse MaterialTheme.shapes.
- [x] Reuse PlaySwapAction.
- [x] Centralize registration form components.
- [x] Centralize shared spacing tokens.
- [x] Reuse official application icons.
- [x] Apply the shared palette to Leaflet controls.
- [x] Apply the shared palette to Android WebView.
- [x] Apply the shared palette to iOS WKWebView.
- [ ] Verify the Light theme on Android.
- [ ] Verify the Dark theme on Android.
- [ ] Verify visual consistency with Figma.
- [ ] Execute regression tests.
- [ ] Capture updated visual evidence.

### Design System files

- core/theme/PlaySwapTheme.kt
- core/theme/PlaySwapAction.kt
- core/theme/PlaySwapIcons.kt
- core/theme/PlaySwapForm.kt
- core/theme/FailureText.kt

### Validation status

Implementation provided.

Build, automated tests and visual verification
remain pending until actual results are recorded.

No new dependencies or database schema changes.

Existing localized resources are preserved.
External Localize integration is unchanged.
