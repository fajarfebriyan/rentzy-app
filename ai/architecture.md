# Architecture

## High-Level Overview

Rentzy uses a **modular Clean Architecture** adapted for Compose Multiplatform, offline-first.

```
┌───────────────────────────────────────────────────────────────────┐
│                        app/androidApp                             │
│   RentzyApplication → initKoin { androidContext(...) }            │
│   MainActivity      → setContent { RentzyApp() }                  │
├───────────────────────────────────────────────────────────────────┤
│                        app/iosApp (Xcode)                         │
│   iOSApp.swift      → MainViewControllerKt.startRentzyKoin()      │
│   ContentView.swift → MainViewControllerKt.MainViewController()   │
├───────────────────────────────────────────────────────────────────┤
│                        app/shared  (Shared framework)             │
│   RentzyApp         → RentzyTheme { NavHost + bottom bar }        │
│   InitKoin/AppModules → assembles the full Koin graph            │
│   MainViewController → ComposeUIViewController { RentzyApp() }    │
├───────────────────────────────────────────────────────────────────┤
│                     features/<name>-impl                          │
│   presentation/  →  Screen (Composable), ViewModel, State         │
│   domain/        →  UseCase                                        │
│   data/          →  Repository, DataMapper                        │
│   di/            →  Koin module                                    │
├───────────────────────────────────────────────────────────────────┤
│                     features/<name>-api                            │
│   model/         →  Domain data classes (pure Kotlin)             │
├───────────────────────────────────────────────────────────────────┤
│                        libraries/                                 │
│   baseclass  →  Resource, BaseViewModel, BaseUseCase,             │
│                 CoroutineDispatchers, shared domain enums          │
│   database   →  Room entities, DAOs, RentzyDatabase (expect/actual)│
│   localstorage → AppPreference (expect/actual), SettingsStore      │
│   platform   →  Sharer / Notifier / ReportExporter / FilePreviewer / AppInfo │
│   design     →  RentzyTheme + Rentzy* components                   │
│   ktutil     →  extensions, currentPlatform(), currency formatter  │
│   ads        →  AdBanner (expect/actual), AdsConsent (Android AdMob)│
└───────────────────────────────────────────────────────────────────┘
```

## Layer Responsibilities

### Presentation (`presentation/`, in `-impl`)
| Component | Responsibility |
|-----------|---------------|
| **Screen** | `@Composable` function. Gets its ViewModel via `koinViewModel()`, observes `viewModel.state.collectAsStateWithLifecycle()`, delegates actions to the ViewModel. Receives navigation as lambda parameters (`onOpenX`). |
| **ViewModel** | Extends `BaseViewModel<State>`. Updates state via `setState { copy(...) }`. Runs async work in `viewModelScope.launch(dispatchers.io) { ... }`. |
| **State** | A `data class`; async fields use `Resource<T>`. |
| **Components** | Stateless composables receiving data + callbacks. Live in the feature or in `:libraries:design` if reusable. |

### Domain (`domain/` in `-impl`, `model/` in `-api`)
| Component | Responsibility |
|-----------|---------------|
| **UseCase** | Extends `BaseUseCase<P, R>` (or `NoParamUseCase<R>`). One action each. Call via `invoke`. |
| **Domain Model** | Pure Kotlin data class in the `-api` module. No framework deps. |

### Data (`data/` in `-impl`)
| Component | Responsibility |
|-----------|---------------|
| **Repository** | Orchestrates DAOs, maps entities ⇄ domain via a DataMapper, exposes `Flow` for observation and `suspend` for one-shot writes. |
| **DataMapper** | Pure mapping between Room entities and domain models. No side effects. |
| **DAO / Entity** | Live in `:libraries:database` (shared across features). |

## Module Dependency Rules

```
features/<name>-impl  ──depends on──▶  features/<name>-api
features/<name>-impl  ──depends on──▶  libraries/* (baseclass, database, design, ...)
features/<name>-impl  ──depends on──▶  other features/<other>-api  (NEVER other -impl!)
features/<name>-api   ──MINIMAL deps──  (only :libraries:baseclass for shared enums)

app/shared           ──depends on──▶  all feature -impl + libraries (Koin + NavHost wiring)
app/androidApp       ──depends on──▶  app/shared
app/iosApp           ──consumes──────  the "Shared" framework from app/shared
```

> ⚠️ **CRITICAL**: a feature `-impl` must **never** depend on another feature's `-impl`. Cross-feature communication goes through `-api` (models / interfaces bound in Koin).

## Navigation

Navigation uses **JetBrains Navigation Compose** (`org.jetbrains.androidx.navigation`).

- Top-level destinations are the `RentzyDestination` enum (route + label), rendered in a bottom `NavigationBar`.
- `RentzyApp` (in `app/shared`) hosts a single `NavHost` with `rememberNavController()`.
- Screens are plain `@Composable` functions; they receive navigation callbacks as lambda parameters so features stay decoupled from the nav graph.

## Koin DI Assembly

Each library/feature exposes its own Koin module (`baseClassModule`, `databaseModule`, `homeModule`, `propertyModule`, ...). Platform-specific bindings are provided by `expect val platform<X>Module` with `actual` per target.

`app/shared` assembles them in `AppModules.kt` (`appModules`), started by `initKoin { }`:
- **Android**: `RentzyApplication.onCreate()` → `initKoin { androidLogger(); androidContext(this) }`
- **iOS**: `iOSApp.init()` → `MainViewControllerKt.startRentzyKoin()`

## Source-Set Structure (KMP)

```
src/
├── commonMain/kotlin/    # Shared code (business logic, UI, interfaces, expect)
├── androidMain/kotlin/   # Android actuals (Context, SharedPreferences, OkHttp-free)
└── iosMain/kotlin/       # iOS actuals (Foundation/UIKit, NSUserDefaults)
```

### `expect`/`actual` table

| What | `expect` (commonMain) | `actual` androidMain | `actual` iosMain |
|------|----------------------|----------------------|------------------|
| IO dispatcher | `platformIoDispatcher` | `Dispatchers.IO` | `Dispatchers.Default` |
| Platform type | `currentPlatform()` | `ANDROID` | `IOS` |
| Currency format | `formatCurrency(...)` | `java.text.NumberFormat` | `NSNumberFormatter` |
| Room DB builder | `platformDatabaseModule` | `Room.databaseBuilder(context, path)` | `Room.databaseBuilder(path)` (documents dir) |
| Room constructor | `RentzyDatabaseConstructor` | generated by Room (`@ConstructedBy`) | generated by Room |
| Preferences | `AppPreference` | `SharedPreferences` | `NSUserDefaults` |
| Preferences DI | `platformLocalStorageModule` | provides `AppPreference(prefs)` | provides `AppPreference()` |
| Share sheet | `Sharer` (via `platformModule`) | `Intent.ACTION_SEND` | `UIActivityViewController` |
| Notifications | `Notifier` | `AlarmManager` → `ReminderReceiver` → `NotificationManager`; POST_NOTIFICATIONS prompt via `NotificationPermissionGateway` (MainActivity is the host); re-armed on boot | `UNUserNotificationCenter` |
| App version | `AppInfo` | `PackageManager` versionName | `CFBundleShortVersionString` |
| Report export | `ReportExporter` | WebView + `PrintDocumentAdapter` (HTML → A4 PDF) | `WKWebView` + `UIPrintPageRenderer` (HTML → A4 PDF) |
| Ads | `AdBanner` composable + `AdsConsent` + `InterstitialAds` (`adsModule`) | AdMob anchored adaptive banner; post-PDF-export interstitial (max 1 per 3 min); Google UMP consent via `AndroidAds.attach(activity)` in MainActivity; ids from manifest placeholders | no-op (no ads on iOS yet) |
| File preview | `FilePreviewer` | `FileProvider` + `ACTION_VIEW` (share-sheet fallback) | QuickLook `QLPreviewController` |

### File naming for `expect`/`actual`
```
commonMain:  FileName.kt          (contains `expect`)
androidMain: FileName.android.kt  (contains `actual`)
iosMain:     FileName.ios.kt      (contains `actual`)
```

## Data Flow

```
User taps "Add property"
    │
    ▼
PropertyListScreen (Composable)  → viewModel.addProperty(name, address)
    ▼
PropertyListViewModel (BaseViewModel<State>)
    │  setState { copy(isSaving = true) }
    │  viewModelScope.launch(dispatchers.io) { savePropertyUseCase(Property(...)) }
    ▼
SavePropertyUseCase (BaseUseCase<Property, Long>)
    │  repository.saveProperty(property)
    ▼
PropertyRepository
    │  propertyDao.upsert(mapper.toEntity(property))
    ▼
Room (BundledSQLiteDriver, local SQLite)
    │
    ▼  observeProperties() Flow re-emits
PropertyRepository maps entities → domain
    ▼
ViewModel: setState { copy(properties = Resource.Success(list)) }
    ▼
Screen recomposes via collectAsStateWithLifecycle()
```
