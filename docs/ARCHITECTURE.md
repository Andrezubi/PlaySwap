# Arquitectura de PlaySwap — Clean Architecture, MVVM-MVI y Design System

Este documento describe la arquitectura real implementada en PlaySwap tras la refactorización integral.

## 1. Estructura final del proyecto

- `ds/`: Biblioteca Kotlin Multiplatform + Compose Multiplatform del Design System (`group = "edu.ucb.ds"`, artefacto `shared`, versión `1.0.0-SNAPSHOT`), publicada localmente en Maven Local mediante `publishToMavenLocal`.
- `shared/`: Módulo principal multiplataforma (`android`, `iosArm64`, `iosSimulatorArm64`) que consume `edu.ucb.ds:shared:1.0.0-SNAPSHOT` desde `mavenLocal()`.
- `androidApp/`: Módulo aplicativo Android (`MainApplication`, `MainActivity`, pruebas instrumentadas).
- `backend/`: API REST en .NET y pruebas de servidor (sin modificaciones).

Dentro de `shared/src/commonMain/kotlin/ucb/playswap/`:

- `core/`: Configuración remota (`core/config` + `GetAppParametersUseCase`), red y sesión (`core/network`), base de datos local Room (`core/database`), y adaptador de tema/idioma (`core/theme/PlaySwapTheme.kt`, `AppLanguage.kt`, `FailureText.kt`).
- `di/`: Módulos Koin separados por capa (`NetworkModule.kt`, `DatabaseModule.kt`, `DataModule.kt`, `DomainModule.kt`, `PresentationModule.kt`, `PlatformModule.kt`, `SharedModules.kt`).
- `navigation/`: Rutas serializables (`NavRoute.kt`), pestañas principales (`MainTabs.kt`) y host de navegación (`AppNavHost.kt`).
- `feature/`: Funcionalidades organizadas de manera uniforme:
  - `auth/`
  - `home/`
  - `game/`
  - `exchange/`
  - `chat/`
  - `notification/`
  - `profile/`

## 2. Organización de las capas (Clean Architecture)

Dirección de dependencias respetada en todas las funcionalidades:

`Presentation -> Domain <- Data`

- **Domain** (`domain/model`, `domain/repository`, `domain/usecase`): Define modelos de dominio, contratos (`interface`) de repositorio y casos de uso concretos (`UseCase`). No depende de Ktor, Serialization, Compose ni implementaciones de Data.
- **Data** (`data/datasource`, `data/dto`, `data/mapper`, `data/service`, `data/repository`): Implementa los contratos de Domain encapsulando clientes HTTP Ktor en `Service` (`RemoteDataSource`), serializando DTOs y convirtiéndolos a modelos de dominio mediante `mapper`.
- **Presentation** (`presentation/screen`, `presentation/viewmodel`, `presentation/state`, `presentation/component`): Contiene Composables, ViewModels, States, Events y Effects. Ninguna pantalla inyecta repositorios ni realiza llamadas de red directas.

## 3. Patrón MVVM-MVI y flujo de Events, States y Effects

Todas las pantallas siguen el ciclo unidireccional:

1. La pantalla envía intenciones de usuario mediante `viewModel.onEvent(FeatureEvent.*)`.
2. El `ViewModel` procesa el evento, actualiza el `StateFlow<FeatureState>` de forma inmutable con `update { it.copy(...) }` y ejecuta el `UseCase` correspondiente.
3. El `UseCase` delega al contrato `Repository` en Domain, resuelto por la implementación en Data (`DataSource`/`Service`).
4. Las acciones transitorias de una sola ejecución (navegación, mensajes de error puntuales, confirmaciones de envío, scroll al nuevo mensaje) se emiten por `SharedFlow<FeatureEffect>` y son consumidas en `LaunchedEffect` desde la pantalla.

### ViewModels, States, Events y Effects por funcionalidad

- **auth**:
  - `AppSessionViewModel` (`AppSessionState`, `AppSessionEvent`)
  - `SplashViewModel` (`SplashState`, `SplashEvent`, `SplashEffect`)
  - `WelcomeViewModel` (`WelcomeState`, `WelcomeEvent`, `WelcomeEffect`)
  - `ConsoleSelectionViewModel` (`ConsoleSelectionState`, `ConsoleSelectionEvent`, `ConsoleSelectionEffect`)
  - `ProfileCreationViewModel` (`ProfileCreationState`, `ProfileCreationEvent`, `ProfileCreationEffect`)
  - `AuthViewModel` (`AuthState`, `AuthEvent`, `AuthEffect`)
- **home**:
  - `HomeViewModel` (`HomeState`, `HomeEvent`, `HomeEffect`)
  - `SearchViewModel` (`SearchState`, `SearchEvent`, `SearchEffect`)
- **game**:
  - `MyGamesViewModel` (`MyGamesState`, `MyGamesEvent`, `MyGamesEffect`)
  - `AddGameViewModel` (`AddGameState`, `AddGameEvent`, `AddGameEffect`)
- **exchange**:
  - `MatchDetailViewModel` (`MatchDetailState`, `MatchDetailEvent`, `MatchDetailEffect`)
  - `ExchangeViewModel` (`ExchangeState`, `ExchangeEvent`, `ExchangeEffect`)
  - `RequestSentViewModel` (`RequestSentState`, `RequestSentEvent`, `RequestSentEffect`)
  - `ExchangesListViewModel` (`ExchangesListState`, `ExchangesListEvent`, `ExchangesListEffect`)
- **chat**:
  - `ChatViewModel` (`ChatState`, `ChatEvent`, `ChatEffect`)
  - `ConversationsViewModel` (`ConversationsState`, `ConversationsEvent`, `ConversationsEffect`)
- **notification**:
  - `NotificationViewModel` (`NotificationState`, `NotificationEvent`, `NotificationEffect`)
- **profile**:
  - `ProfileViewModel` (`ProfileState`, `ProfileEvent`, `ProfileEffect`)
  - `PreferencesViewModel` (`PreferencesState`, `PreferencesEvent`, `PreferencesEffect`)
  - `RatingViewModel` (`RatingState`, `RatingEvent`, `RatingEffect`)

## 4. Organización de UseCases

Registrados en `DomainModule.kt`:

- **Config**: `GetAppParametersUseCase`
- **Auth & Session**: `LoginUseCase`, `ObserveSessionTokenUseCase`, `RestoreSessionUseCase`, `LogoutUseCase`
- **Chat**: `GetConversationsPageUseCase`, `GetConversationUseCase`, `GetOrCreateDirectConversationUseCase`, `GetMessagesPageUseCase`, `SendMessageUseCase`, `MarkConversationReadUseCase`
- **Exchange**: `GetCatalogCopiesUseCase`, `GetLibraryComparisonUseCase`, `GetCurrentUserNameUseCase`, `ProposeExchangeUseCase`, `GetExchangesUseCase`, `AcceptExchangeUseCase`, `RejectExchangeUseCase`, `ConfirmExchangeReturnUseCase`
- **Game**: `GetConsolesUseCase`, `GetCatalogGamesUseCase`, `GetOwnedCopiesUseCase`, `AddOwnedCopyUseCase`, `RemoveOwnedCopyUseCase`, `GetWishlistUseCase`, `AddToWishlistUseCase`, `RemoveFromWishlistUseCase`, `ResolveGameCoverUseCase`
- **Notification**: `GetNotificationsPageUseCase`, `GetUnreadNotificationsCountUseCase`, `MarkNotificationReadUseCase`
- **Profile & Preferences**: `GetOwnProfileUseCase`, `ObservePreferencesUseCase`, `UpdateLanguageUseCase`, `UpdateThemeUseCase`, `UpdateNotificationsPreferenceUseCase`

## 5. Inyección de dependencias con Koin

- `DataModule`: Registra `RemoteDataSource` (implementados por los `*Service`) e implementaciones de `Repository` vinculadas a sus interfaces de Domain.
- `DomainModule`: Registra todos los `UseCase` como `factory`.
- `PresentationModule`: Registra todos los `ViewModel` inyectando únicamente sus `UseCase`.
- `NetworkModule`, `DatabaseModule`, `PlatformModule`: Conservan `Session`, `HttpClient`, `AppDatabase`, `PreferencesRepository`, `RemoteConfigRepository`, `SessionStorage` y `ApiEndpoint`.

Nota de compatibilidad con pruebas existentes: los ViewModels y repositorios que son instanciados directamente por los tests unitarios o instrumentados conservan constructores secundarios de compatibilidad que delegan en sus `UseCase` o `Service` correspondientes, evitando modificar los archivos de pruebas.

## 6. Navegación

- `AppNavHost.kt` observa `AppSessionViewModel` (`AppSessionEvent.OnRestore`, `AppSessionEvent.OnLogout`) y `PreferencesViewModel` sin acceder directamente a `Session`.
- Se conservan todas las rutas `NavRoute`, argumentos, deep links internos, transiciones y pestañas (`MainTabs.kt` + `mainTabSwipe`).

## 7. Design System (`ds/`)

- **Paquete base**: `edu.ucb.ds`
- **Tokens** (`edu.ucb.ds.theme`):
  - `Color.kt`: Paleta oscura Figma (`PlaySwapDarkColors`) y clara (`PlaySwapLightColors`).
  - `Type.kt`: `PlaySwapTypography` (`display`, `headingLarge`, `heading`, `headingMedium`, `titleLarge`, `titleMedium`, `titleSmall`, `bodyLarge`, `body`, `bodySmall`, `label`, `sectionLabel`, `caption`).
  - `Spacing.kt`: `PlaySwapSpacing` (`small = 4.dp`, `medium = 8.dp`, `cardInner = 12.dp`, `large = 16.dp`, `screen = 20.dp`, `xLarge = 24.dp`, `xxLarge = 28.dp`, `xxxLarge = 32.dp`).
  - `Shape.kt`: `PlaySwapShapes` (`badge`, `small`, `tab`, `input`, `inputAlt`, `card`, `cardLarge`, `pillMedium`, `button`, `buttonLarge`).
  - `Theme.kt`: `PlaySwapDsTheme` con acceso consistente vía `PlaySwapDsTheme.colors`, `PlaySwapDsTheme.typography`, `PlaySwapDsTheme.spacing`, `PlaySwapDsTheme.shapes`.
- **Iconos** (`edu.ucb.ds.icons.PlaySwapIcons.kt`): Todos los iconos vectoriales Canvas centralizados (`BackIcon`, `ChevronRightIcon`, `MoreVertIcon`, `AddIcon`, `CloseIcon`, `SearchIcon`, `PersonIcon`, `GamePadIcon`, `BellIcon`, `HomeIcon`, `BookIcon`, `RepeatIcon`, `CheckIcon`, `SendIcon`, `PinIcon`, `StarIcon`, `ChatIcon`, `EyeIcon`, `EyeOffIcon`).
- **Componentes** (`edu.ucb.ds.components`):
  - `buttons/`: `PrimaryButton`, `PrimaryOutlinedButton`, `PrimaryTonalButton`, `PrimaryTextButton`
  - `textfields/`: `PrimaryTextField`
  - `cards/`: `PrimaryCard`, `PrimaryOutlinedCard`
  - `surfaces/`: `PrimarySurface`, `PrimaryBadge`, `PrimaryTopBar`
  - `lists/`: `PrimaryChip`, `PrimaryUnderlineTab`, `PrimarySegmentTab`
  - `labels/`: `PrimaryLabel`, `SectionLabel`, `BrandLogoHeader`

### Publicación e integración Maven Local

1. Publicar el módulo `ds` en Maven Local:
   ```powershell
   .\gradlew.bat -p ds publishToMavenLocal
   ```
2. `settings.gradle.kts` incluye `mavenLocal()` en `dependencyResolutionManagement.repositories`.
3. `shared/build.gradle.kts` declara `implementation("edu.ucb.ds:shared:1.0.0-SNAPSHOT")` en `commonMain.dependencies`.
4. `ucb.playswap.core.theme.PlaySwapTheme` delega en `edu.ucb.ds.theme.PlaySwapDsTheme` manteniendo la compatibilidad de firma con `AppLanguage`.
