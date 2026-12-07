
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

### Database

The approved database schema is preserved.

The implementation reuses the existing User.Latitude
and User.Longitude fields, both nullable and defined
as DECIMAL(10,7).

No schema extensions have been applied.

### Observed backend results

| Command | Result |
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

### Remaining limitations

- iOS requires build and runtime verification on macOS.
- The interactive map requires internet connectivity.
- Address search and GPS auto-location are not implemented.
- Profile picture upload is outside this registration scope.
- Visual parity with the official design requires review.
- Entity Framework boolean default warnings remain under
  the existing backend configuration.
