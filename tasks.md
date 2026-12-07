# Tasks.md
# Refactorización integral de arquitectura, implementación MVVM-MVI y Design System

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

## 1. Objetivo general

Realizar una refactorización arquitectónica completa de toda la aplicación Kotlin Multiplatform, siguiendo estrictamente las instrucciones, convenciones, tecnologías y estructuras definidas en `AGENTS.md`.

El objetivo es que toda la aplicación tenga una arquitectura uniforme, organizada, mantenible y correctamente implementada, utilizando:

- Clean Architecture.
- MVVM-MVI como patrón principal de presentación.
- Separación real entre Data, Domain y Presentation.
- ViewModels responsables del estado y de la interacción con los casos de uso.
- Events, States y Effects correctamente conectados.
- UseCases para encapsular las operaciones de negocio existentes.
- Repositories mediante interfaces en Domain e implementaciones en Data.
- Inyección de dependencias con Koin.
- Navegación integrada con la arquitectura.
- Design System compartido y reutilizable en todas las pantallas.
- Compose Multiplatform para la interfaz.

**IMPORTANTE:** No se busca desarrollar funcionalidades nuevas ni cambiar el funcionamiento actual de la aplicación. Se busca reorganizar y mejorar la arquitectura interna conservando íntegramente el comportamiento existente.

---

## 2. Documento de referencia obligatorio

Antes de comenzar, leer completamente el archivo:

`AGENTS.md`

Este archivo es la referencia principal para realizar todo el trabajo.

Todas las decisiones de arquitectura, organización de paquetes, implementación de ViewModels, Events, States, Effects, UseCases, repositorios, inyección de dependencias, navegación y Design System deben respetar sus indicaciones.

No ignorar, omitir ni reemplazar sus instrucciones por decisiones arquitectónicas propias.

Si alguna instrucción de este Tasks.md entra en conflicto con `AGENTS.md`, detenerse y explicar el conflicto antes de realizar una modificación destructiva.

---

## 3. Restricciones obligatorias

La refactorización debe cumplir las siguientes condiciones durante todo el proceso.

### 3.1. No modificar la lógica funcional

- No cambiar las reglas de negocio existentes.
- No modificar los algoritmos actuales.
- No cambiar cálculos ni validaciones funcionales.
- No alterar las condiciones de ejecución.
- No modificar los resultados que devuelve cada operación.
- No cambiar el comportamiento de las funcionalidades.
- No eliminar funcionalidades existentes.
- No introducir comportamientos nuevos.
- No simplificar ni reemplazar implementaciones funcionales por otras diferentes.

La lógica existente debe trasladarse a la capa arquitectónica correspondiente, no reinventarse.

### 3.2. No modificar el diseño visual

- No rediseñar ninguna pantalla.
- No cambiar colores.
- No cambiar tipografías.
- No cambiar tamaños.
- No cambiar espaciados.
- No modificar dimensiones de componentes.
- No cambiar iconos.
- No sustituir imágenes.
- No modificar animaciones.
- No cambiar distribuciones, alineaciones ni jerarquías visuales.
- No modificar textos visibles.
- No alterar navegación ni interacciones existentes.

La integración del Design System debe conservar exactamente la apariencia actual.

### 3.3. No modificar el backend

- No modificar endpoints.
- No cambiar contratos de API.
- No modificar servicios del backend.
- No modificar modelos o estructuras del servidor.
- No cambiar autenticación ni autorización.
- No alterar la comunicación existente con el backend.
- No cambiar la base de datos ni sus operaciones.

### 3.4. No modificar los tests

- No modificar archivos de pruebas.
- No eliminar pruebas.
- No cambiar expectativas.
- No modificar datos de prueba para hacer pasar pruebas.
- No desactivar pruebas.
- No cambiar la configuración de testing para ocultar errores.

Los tests existentes deben conservarse y utilizarse para comprobar que la refactorización no haya alterado el comportamiento.

### 3.5. No modificar dependencias sin justificación

- No actualizar versiones de Kotlin.
- No actualizar versiones de Compose.
- No actualizar versiones de Ktor.
- No actualizar versiones de Koin.
- No modificar versiones de plugins.
- No cambiar configuraciones de Gradle innecesariamente.
- No incorporar librerías alternativas que reemplacen tecnologías existentes.

Si una dependencia es estrictamente necesaria para implementar la arquitectura definida en `AGENTS.md`, documentar el motivo y solicitar autorización antes de modificarla.

---

# 4. FASE 1: Auditoría completa del proyecto

Antes de modificar código, realizar un análisis integral de la aplicación.

No limitarse a revisar algunos módulos o funcionalidades.

### 4.1. Revisar la estructura completa

Identificar:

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

- Todos los módulos del proyecto.
- Todos los paquetes.
- Todas las funcionalidades.
- Todas las pantallas.
- Todos los Composables.
- Todos los ViewModels existentes.
- Todos los servicios.
- Todos los repositorios.
- Todos los modelos.
- Todos los DTO.
- Todos los DataSources.
- Todos los UseCases.
- Todos los sistemas de navegación.
- Toda la configuración de Koin.
- Todas las configuraciones de Gradle.
- Todos los elementos del Design System, si existe.

### 4.2. Identificar problemas arquitectónicos

Buscar específicamente:

- Pantallas que llaman directamente a servicios.
- Composables que contienen lógica de negocio.
- Composables que realizan solicitudes HTTP.
- ViewModels que contienen demasiadas responsabilidades.
- ViewModels que acceden directamente a implementaciones de Data.
- Repositorios ubicados en capas incorrectas.
- Modelos de API utilizados directamente en la interfaz.
- DTO utilizados como modelos de dominio.
- Lógica de negocio duplicada.
- Operaciones que deberían estar encapsuladas en UseCases.
- Eventos que no están conectados a los ViewModels.
- Estados que no representan correctamente la interfaz.
- Effects que no se utilizan o no están conectados.
- Dependencias circulares.
- Dependencias entre capas que incumplen Clean Architecture.
- Pantallas que implementan patrones diferentes sin justificación.
- Componentes visuales duplicados.
- Componentes que deberían pertenecer al Design System.

### 4.3. Crear un inventario

Documentar todas las funcionalidades y sus archivos relacionados.

Para cada funcionalidad indicar:

- Nombre.
- Pantallas involucradas.
- ViewModels existentes.
- Servicios utilizados.
- Repositorios existentes.
- Modelos y DTO.
- Operaciones disponibles.
- Estado arquitectónico actual.
- Archivos que necesitan reorganización.
- Archivos nuevos que serán necesarios.

### 4.4. Plan de refactorización

Antes de ejecutar cambios masivos, elaborar un plan por funcionalidades.

El plan debe indicar:

1. Qué archivos se conservarán.
2. Qué archivos se moverán.
3. Qué archivos se reorganizarán.
4. Qué archivos necesitarán modificaciones.
5. Qué archivos nuevos se crearán.
6. Cómo se conservará la lógica existente.
7. Cómo se conectarán las dependencias.
8. Cómo se verificará que el comportamiento no haya cambiado.

No realizar una reorganización masiva sin comprender primero las dependencias existentes.

---

# 5. FASE 2: Implementar Clean Architecture en toda la aplicación

Aplicar Clean Architecture de forma uniforme en todas las funcionalidades.

La arquitectura debe respetar la siguiente dirección de dependencias:

- Presentation depende de Domain.
- Data implementa los contratos definidos en Domain.
- Domain no depende de Presentation ni de Data.

## 5.1. Estructura por funcionalidad

Organizar cada funcionalidad utilizando una estructura equivalente a la siguiente:

    catalog/
    ├── data/
    │   ├── datasource/
    │   ├── dto/
    │   ├── mapper/
    │   ├── repository/
    │   └── service/
    │
    ├── domain/
    │   ├── model/
    │   ├── repository/
    │   └── usecase/
    │
    └── presentation/
        ├── screen/
        └── viewmodel/
            ├── CatalogViewModel.kt
            ├── CatalogState.kt
            ├── CatalogEvent.kt
            └── CatalogEffect.kt

Esta estructura es una referencia. Adaptarla a los nombres y convenciones reales de cada funcionalidad.

No crear carpetas vacías ni archivos que no tengan una responsabilidad real.

## 5.2. Capa Data

Reorganizar todas las implementaciones relacionadas con acceso a datos.

### DataSource

Responsabilidades:

- Acceder a las fuentes de datos existentes.
- Ejecutar las operaciones de comunicación actuales.
- Encapsular el acceso a servicios externos.
- Mantener la implementación de las operaciones existentes.

### DTO

Responsabilidades:

- Representar los datos recibidos o enviados a las fuentes externas.
- Mantener los contratos existentes.
- Evitar que los modelos de transporte se filtren innecesariamente hacia Domain y Presentation.

### Mapper

Responsabilidades:

- Convertir DTO en modelos de dominio.
- Convertir modelos de dominio en DTO cuando sea necesario.
- Centralizar conversiones existentes sin modificar sus resultados.

### Repository

Responsabilidades:

- Implementar las interfaces declaradas en Domain.
- Coordinar las fuentes de datos.
- Mantener el comportamiento de las operaciones existentes.
- Transformar los resultados a modelos de dominio.

### Service

Responsabilidades:

- Mantener las operaciones de comunicación existentes.
- Encapsular las llamadas a servicios externos.
- Evitar que las pantallas accedan directamente a estos servicios.

No cambiar endpoints, parámetros, respuestas ni contratos.

## 5.3. Capa Domain

Implementar la capa de dominio de cada funcionalidad.

### Model

- Crear o reorganizar modelos independientes de la infraestructura.
- Representar los conceptos utilizados por las funcionalidades.
- Evitar dependencias de DTO, Compose o frameworks de presentación.

### Repository

- Declarar interfaces para las operaciones que necesita la aplicación.
- Mantener contratos claros.
- No implementar aquí el acceso a servicios externos.

### UseCase

Crear casos de uso para las operaciones existentes.

Cada UseCase debe representar una operación concreta y tener una responsabilidad clara.

Ejemplos orientativos:

- GetCatalogUseCase.
- GetCatalogDetailUseCase.
- CreateCatalogItemUseCase.
- UpdateCatalogItemUseCase.
- DeleteCatalogItemUseCase.

Los nombres y operaciones reales deben derivarse del código existente.

**Regla fundamental:** trasladar la lógica existente a los UseCases cuando corresponda. No cambiar su funcionamiento, resultados, validaciones ni condiciones.

## 5.4. Capa Presentation

Reorganizar todas las pantallas y sus elementos de presentación.

Responsabilidades:

- Mostrar información.
- Recibir interacciones del usuario.
- Enviar Events al ViewModel.
- Observar States.
- Ejecutar Effects.
- Mantener la presentación visual actual.

Las pantallas no deben implementar acceso directo a datos ni lógica de negocio.

---

# 6. FASE 3: Implementar MVVM-MVI en todas las funcionalidades

Esta es una de las partes más importantes de la tarea.

No basta con crear archivos llamados `ViewModel`, `State`, `Event` y `Effect`.

Todos deben estar implementados y conectados realmente.

## 6.1. ViewModel

Cada funcionalidad debe tener un ViewModel responsable de:

- Recibir Events.
- Ejecutar los UseCases correspondientes.
- Gestionar estados.
- Emitir Effects.
- Coordinar las operaciones de la pantalla.
- Manejar operaciones asíncronas mediante las herramientas existentes.
- Exponer el estado a la interfaz.

El ViewModel no debe:

- Implementar directamente la comunicación HTTP.
- Acceder a DataSource.
- Acceder directamente a servicios de infraestructura.
- Contener lógica visual.
- Contener código de interfaz.
- Reimplementar operaciones que corresponden a los UseCases.

## 6.2. State

Cada pantalla o conjunto de pantallas que comparta un mismo flujo debe tener un estado explícito.

Representar los datos necesarios para dibujar la interfaz.

Cuando corresponda, contemplar:

- Datos cargados.
- Indicador de carga.
- Errores.
- Estados vacíos.
- Selecciones.
- Formularios.
- Datos de entrada.
- Resultados de operaciones.

No modificar los estados visibles ni el comportamiento de la interfaz.

## 6.3. Event

Todas las interacciones relevantes deben estar representadas mediante Events.

Ejemplos:

- Load.
- Refresh.
- Search.
- SelectItem.
- Create.
- Update.
- Delete.
- Retry.
- FormFieldChanged.

Los Events deben representar acciones reales de la interfaz.

No crear eventos decorativos o sin implementación.

## 6.4. Effect

Utilizar Effects para eventos de una sola ejecución que no deban mantenerse dentro del State.

Según las necesidades reales de cada pantalla, pueden representar:

- Navegación.
- Mensajes.
- Notificaciones.
- Confirmaciones.
- Errores que requieren una acción puntual.
- Otras acciones transitorias.

Los Effects deben ser emitidos por el ViewModel y consumidos por la pantalla correspondiente.

No duplicar información innecesariamente entre State y Effect.

## 6.5. Flujo obligatorio

La comunicación debe seguir este flujo:

    Usuario
       |
       v
    Screen / Composable
       |
       v
    Event
       |
       v
    ViewModel
       |
       v
    UseCase
       |
       v
    Domain Repository
       |
       v
    Data Repository
       |
       v
    DataSource
       |
       v
    Service / Fuente de datos

    Resultado
       |
       v
    ViewModel
       |
       +------> State ------> Screen
       |
       +------> Effect -----> Screen

Este flujo debe aplicarse a todas las funcionalidades que realicen operaciones de datos o interacciones que requieran coordinación de presentación.

## 6.6. Conexión real de los componentes

Verificar obligatoriamente que:

- Las pantallas envíen Events.
- Los ViewModels reciban y procesen Events.
- Los ViewModels ejecuten UseCases.
- Los UseCases utilicen interfaces de repositorio.
- Los repositorios de Data implementen esas interfaces.
- Los ViewModels actualicen States.
- Las pantallas observen States.
- Los Effects sean consumidos correctamente.
- Koin proporcione las dependencias necesarias.

No dejar componentes desconectados ni implementaciones incompletas.

---

# 7. FASE 4: Refactorización de todas las pantallas

Revisar individualmente todas las pantallas de la aplicación.

No limitarse a las pantallas principales.

### 7.1. Revisar todos los Composables

Buscar:

- Llamadas directas a servicios.
- Solicitudes HTTP.
- Acceso directo a repositorios de Data.
- Operaciones de base de datos.
- Lógica de negocio.
- Cálculos que corresponden a Domain.
- Validaciones funcionales.
- Estados administrados incorrectamente.
- Operaciones asíncronas que deberían coordinarse desde ViewModel.

### 7.2. Reorganizar las responsabilidades

Cada pantalla debe:

1. Obtener su ViewModel mediante el mecanismo existente de inyección de dependencias.
2. Observar el State.
3. Enviar Events.
4. Consumir Effects.
5. Mostrar los datos recibidos.
6. Mantener los componentes visuales y sus interacciones originales.

### 7.3. Mantener la UI original

La refactorización debe ser interna.

Conservar:

- La estructura visual.
- Los componentes.
- Las animaciones.
- Los colores.
- Las dimensiones.
- Las tipografías.
- Los textos.
- Los iconos.
- Los recursos.
- La navegación visible.
- Los comportamientos de interacción.

No reconstruir las pantallas desde cero si pueden reorganizarse las implementaciones existentes.

### 7.4. Eliminar accesos incorrectos

Al finalizar, no deben existir pantallas que accedan directamente a servicios o fuentes de datos cuando esa responsabilidad corresponda a las capas Data y Domain.

No eliminar código funcional sin comprobar previamente que su responsabilidad haya sido trasladada y que todos sus consumidores estén conectados.

---

# 8. FASE 5: Implementar o reorganizar el Design System

Revisar primero si el proyecto ya dispone de un Design System.

## 8.1. Si no existe

Crear el Design System siguiendo las instrucciones de `AGENTS.md` y las tecnologías existentes.

Organizar sus elementos en:

    theme/
    ├── Color.kt
    ├── Type.kt
    └── Theme.kt

    components/
    ├── buttons/
    │   └── PrimaryButton.kt
    ├── inputs/
    ├── cards/
    ├── surfaces/
    ├── lists/
    └── labels/

    icons/
        └── UserIcon.kt

Adaptar los nombres y la estructura a las necesidades reales del proyecto.

## 8.2. Si ya existe

No crear otro Design System paralelo.

Auditar el existente y:

- Reorganizar sus paquetes.
- Unificar componentes duplicados.
- Centralizar los tokens.
- Corregir inconsistencias arquitectónicas.
- Mejorar la reutilización.
- Mantener los componentes que ya funcionan.
- Evitar eliminar componentes utilizados por la aplicación.

## 8.3. Tokens de diseño

Centralizar los valores visuales existentes.

### Colors

- Primary.
- Secondary.
- Background.
- Error.

Incluir otros colores existentes cuando sean necesarios para conservar la interfaz.

### Typography

- Heading.
- Body.
- Label.

Conservar familias tipográficas, tamaños, pesos y estilos originales.

### Spacing

- Small: 4dp.
- Medium: 8dp.
- Large: 16dp.

Si la aplicación utiliza otros espaciados, conservarlos y centralizarlos también.

## 8.4. Componentes reutilizables

Centralizar los componentes que realmente se repiten:

- Botones.
- Campos de texto.
- Cards.
- Surfaces.
- Listas.
- Labels.
- Iconos.
- Otros componentes existentes.

No cambiar su apariencia ni comportamiento.

## 8.5. Tema compartido

Implementar o reorganizar el tema para permitir acceder a los tokens mediante una API consistente.

Ejemplo orientativo:

    MyProjectTheme.colors.primary

La API definitiva debe adaptarse al Design System real.

## 8.6. Publicación e integración del Design System

Si el Design System es un módulo o proyecto independiente, revisar su configuración de publicación.

Configuración de referencia:

    plugins {
        id("maven-publish")
    }

    group = "edu.ucb.ds"
    version = "1.0.0-SNAPSHOT"

Publicar mediante:

    ./gradlew publishToMavenLocal

En el proyecto consumidor, comprobar que los repositorios incluyan:

    dependencyResolutionManagement {
        repositories {
            google()
            mavenCentral()
            mavenLocal()
        }
    }

Integrar la dependencia:

    commonMain.dependencies {
        implementation("edu.ucb.ds:shared:1.0.0-SNAPSHOT")
    }

### Verificaciones obligatorias

- Comprobar que el artefacto publicado realmente se llame `shared`.
- Verificar el `group` y la versión.
- Revisar `libs.versions.toml` del Design System.
- Revisar `libs.versions.toml` del proyecto consumidor.
- Verificar compatibilidad entre Kotlin, Compose y las demás dependencias.
- Evitar actualizar versiones sin autorización.
- Comprobar que Maven Local resuelva correctamente la dependencia.
- Verificar que el proyecto compile después de la integración.

No asumir que los nombres del ejemplo coinciden necesariamente con los módulos reales. Primero inspeccionar la configuración existente.

## 8.7. Integrar el Design System en todas las pantallas

Una vez preparado el Design System:

- Revisar todas las pantallas.
- Identificar componentes visuales repetidos.
- Sustituir implementaciones duplicadas por los componentes compartidos cuando corresponda.
- Centralizar colores, tipografías y espaciados.
- Mantener las mismas propiedades visuales.
- Evitar que cada pantalla defina sus propios tokens equivalentes.
- No introducir cambios visuales durante la migración.

El objetivo es que todas las pantallas utilicen un sistema visual coherente sin que el usuario perciba diferencias en la interfaz.

---

# 9. FASE 6: Integración con Koin

Reorganizar la inyección de dependencias para reflejar correctamente las capas arquitectónicas.

Mantener el mecanismo de Koin existente.

Separar los módulos cuando corresponda:

### DataModule

Registrar:

- DataSources.
- Services.
- Implementaciones de repositorios.
- Dependencias de acceso a datos.

### DomainModule

Registrar:

- UseCases.
- Otras dependencias de Domain que necesiten inyección.

### PresentationModule

Registrar:

- ViewModels.
- Dependencias de presentación.

Verificar que:

- Todas las interfaces de Domain tengan su implementación registrada.
- Los UseCases reciban los repositorios correspondientes.
- Los ViewModels reciban sus UseCases.
- Todas las pantallas puedan obtener sus ViewModels.
- No existan dependencias sin resolver.
- No existan registros duplicados o innecesarios.

No cambiar la configuración de inicialización de Koin sin comprobar primero cómo funciona actualmente.

---

# 10. FASE 7: Integración con navegación

Revisar toda la navegación de la aplicación.

Mantener:

- Rutas existentes.
- Argumentos existentes.
- Parámetros.
- Navegación entre pantallas.
- Flujos actuales.
- Comportamiento de regreso.
- Deep links, si existen.

Reorganizar la navegación para que sea compatible con la arquitectura.

Las pantallas deben utilizar los ViewModels correspondientes y consumir los Effects de navegación cuando corresponda.

No cambiar destinos ni agregar pantallas nuevas.

---

# 11. FASE 8: Aplicar las reglas a todas las funcionalidades

Realizar la refactorización de forma completa.

No considerar finalizada la tarea porque una funcionalidad de ejemplo esté correctamente implementada.

Crear una lista de control interna con todas las funcionalidades detectadas durante la auditoría.

Para cada una verificar:

- [ ] Estructura Clean Architecture.
- [ ] Separación Data, Domain y Presentation.
- [ ] Modelos de dominio independientes.
- [ ] DTO correctamente ubicados.
- [ ] Mappers cuando correspondan.
- [ ] Interfaces de repositorio en Domain.
- [ ] Implementaciones de repositorio en Data.
- [ ] UseCases para operaciones existentes.
- [ ] ViewModel correctamente implementado.
- [ ] State conectado.
- [ ] Events conectados.
- [ ] Effects conectados cuando correspondan.
- [ ] Pantallas sin acceso directo a servicios.
- [ ] Sin lógica de negocio dentro de Composables.
- [ ] Dependencias registradas en Koin.
- [ ] Navegación conservada.
- [ ] Design System utilizado.
- [ ] UI visualmente conservada.
- [ ] Comportamiento original conservado.

Repetir esta revisión para todas las funcionalidades, sin excepciones injustificadas.

---

# 12. FASE 9: Validación técnica

Después de cada funcionalidad refactorizada, ejecutar las comprobaciones correspondientes.

## 12.1. Compilación

- Compilar los módulos afectados.
- Comprobar que no existan errores de referencias.
- Comprobar que no existan dependencias sin resolver.
- Comprobar que Koin pueda construir las dependencias.
- Comprobar que las implementaciones multiplataforma sigan siendo compatibles.

Utilizar las tareas Gradle que correspondan a la estructura real del proyecto.

No asumir nombres de módulos o tareas sin inspeccionar Gradle.

## 12.2. Tests

Ejecutar los tests existentes.

No modificar sus archivos ni sus expectativas.

Si algún test falla:

1. Identificar la causa.
2. Comprobar si la refactorización cambió el comportamiento.
3. Corregir la implementación arquitectónica.
4. Mantener intactos los tests.
5. Documentar cualquier problema previo que no esté relacionado con la refactorización.

## 12.3. Validación de comportamiento

Comparar el comportamiento anterior y posterior de las funcionalidades.

Comprobar:

- Carga de información.
- Actualización de información.
- Formularios.
- Validaciones.
- Navegación.
- Acciones de usuario.
- Estados de carga.
- Estados vacíos.
- Manejo de errores.
- Operaciones asíncronas.
- Comunicación con los servicios existentes.

No aceptar una refactorización que compile pero haya alterado el comportamiento funcional.

## 12.4. Validación visual

Comprobar que las pantallas mantengan su apariencia original.

Si existen capturas de referencia, utilizarlas para comparar antes y después.

Verificar:

- Colores.
- Tipografías.
- Tamaños.
- Espaciados.
- Componentes.
- Iconos.
- Imágenes.
- Distribución.
- Animaciones.

La integración del Design System no debe introducir cambios visuales.

---

# 13. FASE 10: Limpieza y consistencia

Después de completar todas las funcionalidades:

- Eliminar duplicaciones arquitectónicas únicamente cuando se haya verificado que no tienen consumidores.
- Eliminar imports innecesarios.
- Corregir referencias.
- Eliminar implementaciones obsoletas que ya hayan sido migradas.
- Comprobar que no existan servicios utilizados directamente desde pantallas.
- Comprobar que no existan dependencias circulares.
- Comprobar que Domain sea independiente.
- Comprobar que todas las funcionalidades sigan las mismas convenciones.
- Comprobar que el Design System no tenga componentes duplicados innecesariamente.

No eliminar archivos únicamente porque parezcan no utilizarse. Verificar primero sus referencias y posibles usos dinámicos.

---

# 14. FASE 11: Documentación final

Actualizar la documentación necesaria para reflejar la arquitectura resultante.

Documentar:

1. Estructura final del proyecto.
2. Organización de las capas.
3. Responsabilidades de Data, Domain y Presentation.
4. Funcionamiento de MVVM-MVI.
5. Flujo de Events, States y Effects.
6. Organización de UseCases.
7. Inyección de dependencias con Koin.
8. Navegación.
9. Estructura del Design System.
10. Tokens y componentes compartidos.
11. Configuración de publicación e integración del Design System.
12. Decisiones arquitectónicas importantes.

La documentación debe describir la implementación real, no una arquitectura ideal que no se haya terminado de implementar.

---

# 15. Criterios de aceptación

La tarea se considerará terminada únicamente cuando se cumplan todos los puntos siguientes.

## Arquitectura

- [ ] Toda la aplicación utiliza Clean Architecture.
- [ ] Todas las funcionalidades están organizadas en Data, Domain y Presentation.
- [ ] Domain no depende de Data ni de Presentation.
- [ ] Los repositorios están correctamente separados por interfaces e implementaciones.
- [ ] Las operaciones existentes están encapsuladas en UseCases cuando corresponde.

## MVVM-MVI

- [ ] Todas las pantallas están conectadas a sus ViewModels.
- [ ] Los ViewModels reciben Events.
- [ ] Los ViewModels actualizan States.
- [ ] Los Effects se emiten y consumen cuando corresponde.
- [ ] Los UseCases son ejecutados desde los ViewModels.
- [ ] No existen archivos arquitectónicos creados únicamente para aparentar una estructura MVVM-MVI.
- [ ] No existen pantallas con acceso directo a servicios o fuentes de datos.

## Design System

- [ ] Existe un Design System funcional.
- [ ] Si ya existía, se reorganizó en lugar de duplicarlo.
- [ ] Los tokens están centralizados.
- [ ] Los componentes compartidos están correctamente organizados.
- [ ] Todas las pantallas utilizan el Design System cuando corresponde.
- [ ] La integración no cambió la apariencia visual.

## Integración

- [ ] Koin tiene todas las dependencias correctamente registradas.
- [ ] La navegación funciona como antes.
- [ ] Las dependencias multiplataforma siguen siendo compatibles.
- [ ] El proyecto compila.

## Conservación

- [ ] No se modificó el backend.
- [ ] No se modificó la lógica funcional.
- [ ] No se modificó el comportamiento de las funcionalidades.
- [ ] No se modificó la UI.
- [ ] No se modificaron los tests.
- [ ] No se eliminaron funcionalidades.
- [ ] No se introdujeron cambios de dependencias no autorizados.

---

# 16. Informe de finalización obligatorio

Al terminar, entregar un informe que contenga:

### A. Auditoría inicial

- Problemas arquitectónicos encontrados.
- Funcionalidades revisadas.
- Estado inicial del Design System.

### B. Cambios realizados

- Archivos reorganizados.
- Archivos creados.
- Archivos modificados.
- Estructuras eliminadas únicamente cuando correspondía.
- Funcionalidades refactorizadas.

### C. Arquitectura final

- Estructura de carpetas.
- Implementación de Clean Architecture.
- Implementación de MVVM-MVI.
- Flujo real de Events, States y Effects.
- Integración de UseCases.
- Configuración de Koin.
- Navegación.
- Design System.

### D. Validaciones

- Resultado de compilación.
- Resultado de tests.
- Problemas encontrados.
- Problemas corregidos.
- Comprobaciones visuales realizadas.

### E. Restricciones

Confirmar explícitamente si se conservaron:

- La lógica funcional.
- El comportamiento de la aplicación.
- El diseño visual.
- El backend.
- Los tests.
- Las dependencias y versiones existentes.

Si alguna restricción tuvo que incumplirse por una incompatibilidad técnica, documentar exactamente qué ocurrió y por qué. No ocultar modificaciones.

---

# 17. Instrucción final

Ejecutar la refactorización completa de acuerdo con `AGENTS.md`.

No limitarse a crear carpetas, mover archivos o generar clases vacías.

Se necesita una implementación real, funcional y conectada de toda la arquitectura.

La prioridad principal es conseguir que **todas las funcionalidades y pantallas utilicen Clean Architecture y MVVM-MVI de manera uniforme**, con Events, States, Effects, ViewModels y UseCases correctamente conectados.

El Design System también debe quedar implementado e integrado en toda la aplicación.

Conservar íntegramente la lógica funcional, el comportamiento, la UI, el backend y los tests.

Trabajar progresivamente, verificar cada funcionalidad y corregir los problemas arquitectónicos antes de continuar.

**No declarar la tarea finalizada mientras existan funcionalidades sin migrar, pantallas que incumplan la arquitectura o componentes que estén creados pero no conectados.**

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
