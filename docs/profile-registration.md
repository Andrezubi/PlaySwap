
# PlaySwap — Profile Registration and Geographic Location

## 1. Objective

Implement a functional profile registration flow that allows
users to select their geographic location using an interactive
map and persist their coordinates in the MySQL database.

The location is optional and is intended to represent an
approximate area where users would like to exchange games.

## 2. Scope

- User registration.
- Profile information validation.
- Console catalog retrieval.
- Multiple console selection.
- Primary console selection.
- Interactive geographic location selection.
- Coordinate validation.
- User and console persistence.
- Password hashing.
- Duplicate account handling.
- Spanish and English localization.
- Login after successful registration.

Profile picture uploads, address search, automatic GPS
location and existing-profile location editing are outside
the scope of this implementation.

## 3. Technologies

- Kotlin Multiplatform.
- Compose Multiplatform.
- Kotlin Coroutines.
- StateFlow and SharedFlow.
- Ktor Client.
- Kotlinx Serialization.
- Koin.
- Navigation Compose.
- Leaflet 1.9.4.
- OpenStreetMap.
- Android WebView.
- iOS WKWebView.
- ASP.NET Core on .NET 10.
- Entity Framework Core.
- MySQL 9.
- xUnit.
- Testcontainers.
- Ktor MockEngine.
- Compose UI Testing.

## 4. Architecture

The implementation follows the existing feature-first
Clean Architecture structure.

Presentation:

- RegistrationConsoleSelectionScreen
- RegistrationProfileScreen
- LocationPicker
- AuthViewModel
- AuthState

Domain:

- GeoLocation
- RegisterData
- RegistrationConsole
- AuthRepository

Data:

- AuthRepositoryImpl
- RegisterRequestDto
- RegisterResponseDto
- RegistrationConsoleDto

Backend:

- RegisterRequest
- RegisteredUserDto
- POST /auth/register
- GET /auth/consoles
- SwapDb
- User
- UserConsoles

## 5. Registration flow

1. The user opens the registration screen.
2. The application retrieves the console catalog.
3. The user selects their consoles.
4. The user enters their profile information.
5. The user optionally opens the interactive map.
6. Leaflet returns the coordinates of the selected point.
7. The user confirms the location.
8. AuthViewModel validates the registration information.
9. AuthRepositoryImpl sends the request to the API.
10. The backend validates the request.
11. The backend hashes the password.
12. The user and selected consoles are persisted.
13. The API returns HTTP 201.
14. The application navigates to the login screen.

The first selected console is stored as the primary console.

## 6. API contract

### GET /auth/consoles

Returns the available consoles from the database.

Authentication is not required.

Successful response: HTTP 200.

### POST /auth/register

Authentication is not required.

Example request:

```json
{
  "username": "marcelo_map",
  "name": "Marcelo",
  "lastname": "Tester",
  "email": "marcelo.map@example.test",
  "password": "ExampleTestPassword1234",
  "biography": "I like video games.",
  "latitude": -17.3895,
  "longitude": -66.1568,
  "consoleIds": [1, 5]
}
```

Example successful response:

```json
{
  "userId": 42
}
```

Response codes:

| Code | Meaning |
|---|---|
| 201 | Registration completed |
| 400 | Invalid registration information |
| 409 | Duplicate email or username |
| 429 | Registration rate limit exceeded |
| 500 | Unexpected server error |

## 7. Geographic location

The location picker uses Leaflet and OpenStreetMap.

The initial map center is Cochabamba, Bolivia.
Opening the map does not automatically select a location.

The user can:

- Move around the map.
- Zoom in and out.
- Select a point.
- Drag the marker.
- Confirm the selected location.
- Cancel a selection.
- Remove a previously confirmed location.

The JavaScript bridge sends coordinate messages to Kotlin.

Example:

```text
location:-17.3895000,-66.1568000
```

The shared Kotlin code validates and converts the message
into a GeoLocation object.

The application does not require GPS permissions for
manual location selection.

## 8. Database persistence

The existing approved schema is preserved.

The User table already contains:

```sql
Latitude DECIMAL(10,7) NULL,
Longitude DECIMAL(10,7) NULL
```

Latitude must be between -90 and 90.

Longitude must be between -180 and 180.

Both coordinates must be supplied together, or both
must be null.

The user and selected consoles are stored inside a
database transaction.

No new tables or columns are required.

## 9. Security and privacy

- Passwords are hashed using ASP.NET Core PasswordHasher.
- Passwords are not stored in local application preferences.
- Registration data is validated by the frontend and backend.
- Duplicate email addresses and usernames are rejected.
- The map bridge validates incoming coordinate messages.
- The user explicitly confirms the location.
- Exact residential addresses are not required.
- The selected location can be removed before registration.
- Database credentials and JWT keys must not be committed.

The local development API uses HTTP over loopback.
Production deployment must use HTTPS.

## 10. Automated tests

### Backend

File:

backend/PlaySwap.Tests/RegistrationTests.cs

Coverage:

- Invalid username.
- Invalid email.
- Invalid password.
- Invalid coordinates.
- Missing coordinate.
- Invalid console ID.
- Unknown console.
- Duplicate account.
- Successful registration.
- Password hashing.
- Coordinate persistence.
- Primary console.
- Login after registration.
- Optional location.
- Swagger contract.

Previously observed results:

- 17 tests passed without MySQL.
- 1 MySQL 9 integration test passed.
- 0 failures.

The integration test uses a disposable MySQL container.

### Shared frontend tests

Files:

- RegistrationApiTest.kt
- RegistrationViewModelTest.kt
- LocationPickerTest.kt

Planned test count:

- API: 7
- ViewModel: 15
- Location logic: 15

Total: 37 tests.

Execution status: pending verification.

### Android UI tests

File:

androidApp/src/androidTest/kotlin/ucb/playswap/ProfileCreationUiTest.kt

Planned test count: 6.

Coverage:

- Successful registration.
- Duplicate account handling.
- Password confirmation.
- Console selection.
- Location removal.
- Location control availability.

Execution status: pending verification.

## 11. Build and test commands

Backend:

```powershell
dotnet build backend/PlaySwap.slnx
dotnet test backend/PlaySwap.slnx --filter "Category!=MySQL9"
dotnet test backend/PlaySwap.slnx --filter "Category=MySQL9"
```

Android build and host tests:

```powershell
.\gradlew.bat :androidApp:assembleDebug :shared:testAndroidHostTest --console=plain
```

Android instrumented tests:

```powershell
.\gradlew.bat :androidApp:connectedDebugAndroidTest --console=plain
```

Docker Desktop must be running for MySQL integration tests.

An Android emulator must be connected for instrumented
tests.

## 12. End-to-end verification

1. Start MySQL using Docker Compose.
2. Start the ASP.NET Core API on port 5080.
3. Start the Android emulator.
4. Configure adb reverse for port 5080.
5. Open PlaySwap.
6. Select Create account.
7. Select available consoles.
8. Complete the profile form.
9. Open the map.
10. Select and confirm a location.
11. Create the profile.
12. Log in using the new account.
13. Query MySQL to verify persisted coordinates.

Database verification:

```sql
SELECT
    Id,
    Username,
    Latitude,
    Longitude
FROM `User`
WHERE Username = 'marcelo_map';
```

Expected result:

The stored coordinates match the location confirmed
in the Android application.

Execution status: pending verification.

## 13. Acceptance criteria

- [x] Backend registration tests passed.
- [x] MySQL integration test passed.
- [ ] Updated Android application compiles.
- [ ] Shared frontend tests pass.
- [ ] Android UI tests pass.
- [ ] Existing regression tests pass.
- [ ] Interactive map loads on Android.
- [ ] Map marker can be selected and moved.
- [ ] Location confirmation updates the form.
- [ ] Canceling preserves the previous location.
- [ ] Removing a location clears its coordinates.
- [ ] Registration persists selected coordinates.
- [ ] Registration without location remains possible.
- [ ] Newly registered user can log in.
- [ ] Evidence is recorded in tasks.md.

## 14. Limitations

The map requires internet access and depends on external
Leaflet and OpenStreetMap resources.

The automated tests do not depend on the live tile server.

OpenStreetMap attribution and tile usage policy must be
respected.

Android is the required evaluation platform.

The iOS implementation requires verification using
macOS and Xcode.

Full visual comparison against the official mockup
remains pending.

## 15. Evidence

Expected evidence:

- Backend test results.
- Android host test results.
- Android UI test results.
- Screenshot of the interactive map.
- Screenshot of confirmed coordinates.
- MySQL query showing persisted coordinates.
- Successful login using the registered account.
- Git commits associated with this implementation.

Results must be updated after executing the tests.

Do not include passwords, JWT tokens or private
residential locations in the evidence.


## 16. Design System Integration

The profile registration and location picker reuse
the official PlaySwap Design System.

### Shared theme

- PlaySwapTheme
- MaterialTheme.colorScheme
- MaterialTheme.typography
- MaterialTheme.shapes
- ScreenPadding
- ExchangeHeading

### Shared components

- PlaySwapAction
- PlaySwapFormField
- PlaySwapProgress
- PlaySwapLoadingAction
- PlaySwapSpacing
- CheckIcon
- PersonIcon
- PinIcon
- FailureText

### Map integration

The interactive map receives its visual palette
from MaterialTheme.colorScheme.

The Android WebView and iOS WKWebView reuse the
active PlaySwap theme.

Leaflet controls and the geographic marker use
CSS variables generated from the shared palette.

OpenStreetMap tiles retain their original
cartographic appearance.

No independent application color palette
is defined in the registration screens.

### Verification

- [ ] Dark theme verified.
- [ ] Light theme verified.
- [ ] Registration screens verified.
- [ ] Map controls verified.
- [ ] Automated regression tests passed.
- [ ] Visual consistency with official Figma verified.

Implementation provided; verification pending.
