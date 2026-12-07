# PlaySwap — Agreed decisions

This file overrides `PlaySwap.pdf` wherever they conflict. Items marked **(default)** were chosen as the simplest
coherent option; change them here and the rest of the project follows.

---

## 1. Permitted mockup deviations

The mockup shows loan/meeting/recovery features that are not in the product. Implement the mockup **except** for
the following.

| Mockup screen | Remove / change |
|---|---|
| Welcome | Replace copy "Presta tus juegos..." with temporary-exchange wording (e.g. "Intercambia tus juegos temporalmente..."). |
| Crea tu perfil | Add the missing required fields: **email, username, password**, and split "Nombre completo" into **Nombre** and **Apellido** (schema has `Name` + `Lastname`). Keep the rest of the layout. |
| Crea tu perfil: "Zona / Barrio" | Keep; backed by new `User.Neighborhood` (§6). |
| Login | Remove "¿Olvidaste tu contraseña?". Login identifier is **email**. |
| Solicitar Intercambio | Remove the "Intercambio / Préstamo temporal" toggle. Every exchange is temporary. Keep duration chips (7/14/30/Personalizada). |
| Chat | Remove "Proponer lugar de encuentro" and "Acordar" buttons. Chat is plain text. Remove "Activa ahora" presence text everywhere. |
| Devolver préstamo (whole screen) | Delete the separate loan screen. Each participant confirms the return of their own copies from Activos. |
| Intercambios header | "propuestas y préstamos" → "propuestas e intercambios". Review any other "préstamo/prestar" wording. |
| Intercambios cards | "Tiempo restante" is shown only when `DueDate` exists. If `DueDate` has passed, show an "Overdue/Vencido" indicator (derived, not a status). |
| Configuración | Remove "Contraseña y seguridad" and "Recordatorios de devolución". Add **Idioma** (ES/EN) and **Tema** (Light/Dark/System) rows. "Notificaciones" toggle and "Perfil visible en búsquedas" toggle stay (see §3). "Ayuda y privacidad" shows static text. |
| Perfil stats | Replace "Tiempo app" with **"Deseados"** (wishlist count). Stats are: Disponibles, Deseados, Completados. |
| Library comparison | Remove "Activa ahora". Keep compatibility % (formula in §3). |

Do not otherwise alter layout, spacing, colors, typography or assets.

---

## 2. Exchange model

**Meaning:** a temporary two-way exchange. The proposer picks copies from *both* sides (their own and the
receiver's). Each side gets the other's game for the agreed period; afterwards each gets theirs back. Participants coordinate the physical return in chat and confirm receipt in Activos.

**Proposal contents:** receiver, ≥1 copy offered by the proposer, ≥1 copy requested from the receiver (stored in
`ExchangeItems` with `OfferedByUserId` = the owner of that copy), optional `Message`, optional `StartDate` /
`DueDate`.

**Dates (default):** the proposal carries them. Duration chips set `StartDate = now (UTC)` and
`DueDate = StartDate + N days`; "Personalizada" lets the user pick a due date. The receiver accepts or rejects as
proposed (no counter-offers). Both nullable in the DB; if both are present, `DueDate >= StartDate`.

**Statuses (DB values) and UI tabs:**

| UI tab | Statuses |
|---|---|
| Pendientes | `Pending` |
| Activos | `Accepted` |
| Historial | `Rejected`, `Cancelled`, `Completed` |

**Transitions (server-enforced, anything else → 409):**

| From | To | Who |
|---|---|---|
| Pending | Accepted | Receiver only |
| Pending | Rejected | Receiver only |
| Pending | Cancelled | Proposer only |
| Accepted | Completed | Second distinct participant to confirm receipt (sets `CompletedAt`) |
| Accepted | Cancelled | Either participant |

**Copy reservation:**

- Copies are **not** reserved on `Pending`; several pending proposals may include the same copy.
- On **Accept**, in one transaction, every copy in the exchange must be `ListingStatus = 'Available'` (checked
  with row locking). If any is not, Accept fails with 409 and the exchange stays `Pending`. Otherwise all become
  `Reserved`.
- On **Completed** or **Cancelled (from Accepted)**, copies return to `Available`.
- During an accepted exchange, either participant may confirm early. Only their offered copies become
  `Exchanged`, an intermediate receipt marker. The other side stays `Reserved`. The second distinct confirmation
  atomically completes the exchange and releases all copies. Retries are idempotent. Ownership never changes.
- Only `Available` copies can be proposed. Active copies (`Reserved` or `Exchanged`) are protected against
  changes and deletion. `Inactive` means the owner hid the listing. Its game and console cannot be changed.
- "Conflicting active exchanges" = other `Accepted` exchanges containing the same copy.

**Overdue** is derived (`Accepted` and `DueDate < now`); it is not a status.

---

## 3. Product rules

- **Login/registration:** email + password. Registration requires username, email, password, Nombre, Apellido;
  username (3–30) and email unique. Neighborhood, biography, location are optional at registration.
- **Consoles:** the onboarding console screen writes `UserConsoles`. The first selected console is primary; the user
  can change the primary console in profile. Exactly one primary when the user has ≥1 console.
- **Compatibility % (default):** with `A` = my wishlist games that the other user has `Available` copies of (on a
  console I own), and `B` = their wishlist games that I have `Available` copies of (on a console they own):
  `percent = round(100 * (|A| + |B|) / (|myWishlist| + |theirWishlist|))`, 0 if the denominator is 0.
  Wishlists are visible to other authenticated users (required for the comparison screen); they never expose
  private data beyond game IDs.
- **Nearby gamers:** require the requester to have sent coordinates. Distance is Haversine, returned rounded
  (e.g. to 0.1 km). Raw coordinates of others are never returned. Without location, gamer discovery returns
  non-distance results (no distance field) or the screen asks for location; game search works without location.
- **Visibility toggle:** "Perfil visible en búsquedas" maps to new `User.IsSearchable` (§6). Hidden users do not
  appear in discovery/search results but can still exchange and chat.
- **Notifications toggle:** a local preference. Turning it off unregisters this device's token; turning it on
  registers it. In-app notifications are always stored.
- **Reviews:** only for `Completed` exchanges; each participant can review the other once; rating 1–5; no
  self-review. After creating a review, `User.Rating = ROUND(AVG(Rating), 2)` over reviews received, in the same
  transaction.
- **Chat:**
  - Each pair shares one conversation across direct messages and every proposal in either direction. The first
    row is its stable ID. Earlier conversation IDs remain valid for messages, read state and notifications.
    Exchange membership comes from the proposer and receiver on each exchange. Creating a proposal or starting
    a chat finds or creates the same pair under ordered user locks. Each proposal retains its own lifecycle.
  - Transport is REST. The open chat screen polls for new messages at a modest interval; an FCM push triggers a
    refresh. No WebSocket/SignalR.
  - Read state: opening a conversation marks the other participant's messages as read.
- **Catalog:** `Console`, `Game` and `GameConsoleCompatibility` are **read-only seeded data** (no user-created games
  or covers). Seed script lives in `backend/seed/`. `GameCopy.Picture` is the only user-provided game image.
  Bundled drawables are placeholders/fallbacks; real images come from Storage paths when present.
- **Profile stats:** Disponibles = copies with `ListingStatus = 'Available'`; Deseados = wishlist rows;
  Completados = completed exchanges the user took part in; rating from `User.Rating` and review count.

---

## 4. Notification types

`Notification.Type` values and the meaning of `ReferenceId` (used for deep links):

| Type | Trigger | ReferenceId |
|---|---|---|
| `ExchangeProposed` | New proposal | Exchange.Id |
| `ExchangeAccepted` | Receiver accepted | Exchange.Id |
| `ExchangeRejected` | Receiver rejected | Exchange.Id |
| `ExchangeCancelled` | Other participant cancelled | Exchange.Id |
| `ExchangeCompleted` | Other participant completed | Exchange.Id |
| `ExchangeDueSoon` | (optional, only if a scheduler is later approved) | Exchange.Id |
| `NewMessage` | New chat message | Conversation.Id |
| `ReviewReceived` | New review | Exchange.Id |

Notification text is generated from the type on the client in the user's language where possible; `Title`/`Message`
columns hold a neutral fallback. Deep navigation only to routes the user is authorized for.

---

## 5. Technical decisions

- **Pagination:** lists use `page` (1-based) + `pageSize` (default 20, max 50) and return
  `{ items, page, pageSize, totalCount }` with stable ordering. Message history uses cursor pagination:
  `beforeMessageId` + `limit`, newest first.
- **Image upload (chosen):** authenticated backend upload (`multipart/form-data`) to Firebase Storage. The mobile
  app never gets Storage credentials. Allowed: JPEG, PNG, WebP; max 5 MB; content type verified from bytes, not
  just the header. Object paths: `users/{userId}/profile/{guid}.{ext}` and
  `copies/{userId}/{gameCopyId}/{guid}.{ext}`. DB columns store the object path. API DTOs return a short-lived
  signed URL in a separate `pictureUrl` field. Replacing a picture deletes the old object.
- **Android session storage:** JWT encrypted with an Android Keystore–backed key and stored via DataStore, behind
  a shared `SessionStorage` interface (expect/actual). Never store the password. Language/theme/notification
  preferences use Jetpack DataStore Preferences (KMP-compatible).
- **Date handling:** `Exchange.StartDate/DueDate` are UTC `DATETIME`; the UI displays them as local dates (not
  times). Chat/notification timestamps are displayed as local time.
- **Database name:** keep `SwapPlayDB` as-is (do not rename); the app/product name is PlaySwap.
- **API errors:** consistent problem-details body (`status`, `title`, `detail`, optional field `errors`); 400
  validation, 401 unauthenticated, 403/404 not participant/owner (prefer 404 to avoid leaking existence), 409
  conflict (state/reservation), 429 rate-limited.

## 6. Proposed schema extensions

> **Status: PENDING APPROVAL.** Agents must not apply these. Change a line to `APPROVED` to authorize it.

| # | Change | Status |
|---|---|---|
| 1 | `ALTER TABLE User ADD COLUMN Neighborhood VARCHAR(100) NULL;` | PENDING APPROVAL |
| 2 | `ALTER TABLE User ADD COLUMN IsSearchable BOOLEAN NOT NULL DEFAULT TRUE;` | PENDING APPROVAL |
| 3 | New table `UserDevice` (below) | PENDING APPROVAL |

```sql
CREATE TABLE UserDevice (
    Id INT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    UserId INT UNSIGNED NOT NULL,
    Token VARCHAR(255) NOT NULL,
    Platform VARCHAR(20) NOT NULL DEFAULT 'Android',
    CreatedAt DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UpdatedAt DATETIME NULL ON UPDATE CURRENT_TIMESTAMP,

    UNIQUE KEY uq_userdevice_token (Token),
    INDEX idx_userdevice_user (UserId),

    CONSTRAINT fk_userdevice_user
        FOREIGN KEY (UserId) REFERENCES `User`(Id) ON DELETE CASCADE
) ENGINE=InnoDB;
```

If a token is registered by a different user (shared device), reassign the row to the current user.

Until items 1–2 are approved: hide the neighborhood text and treat every user as searchable; the registration
screen shows no neighborhood field. Push device registrations are stored server-side in Firestore using the approved alternative. The proposed
MySQL UserDevice table is not used. The MySQL inbox remains the source for notification history and read state.

## 7. Remote Config parameters

| Key | Type | Default | Validation / fallback |
|---|---|---|---|
| `search_distance_options_km` | JSON array of numbers | `[1, 5, 10]` | 1–5 values, each 0.5–100, sorted; else default |
| `search_distance_default_km` | number | `5` | must be in options; else first option |
| `exchange_duration_options_days` | JSON array of ints | `[7, 14, 30]` | 1–5 values, each 1–365; else default |
| `exchange_duration_default_days` | int | `14` | must be in options; else first option |
| `exchange_max_custom_duration_days` | int | `90` | 1–365; else default |
| `chat_poll_interval_seconds` | int | `5` | 3–60; else default |

Compiled-in defaults are used when Firebase is unavailable. The backend independently enforces any limit that
matters (e.g. maximum duration, maximum search radius).


## 8. Solicitud del usuario — 7 de diciembre de 2026

Se autoriza agregar **Chats** a la barra principal, entre Intercambios y Perfil, con acceso propio al listado de conversaciones. Se conserva el acceso contextual desde juegos/intercambios. Los identificadores de navegación existentes 0–4 permanecen estables; Chats usa 5. Se pospone Firebase por instrucción expresa del usuario; esta prueba usa la API y MySQL de desarrollo con Docker. El catálogo adjunto por el usuario ya está incluido en `backend/seed/catalog.sql` como upsert reutilizable; no se aplican sus INSERT sin protección sobre una base existente.

En las cinco pestañas Inicio, Buscar, Mis juegos, Intercambios y Chats, un deslizamiento hacia la izquierda avanza una posición y hacia la derecha retrocede. Los extremos tienen tope. Perfil conserva acceso por toque. El gesto del sistema desde el borde mantiene la navegación Atrás.
