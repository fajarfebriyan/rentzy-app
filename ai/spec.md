# Spec

## Product Context

**Rentzy** is an **offline-first, cross-platform mobile app** that helps **rental property owners (landlords)** manage their rentals: occupancy, billing/arrears, and finances. It is built as a **Kotlin Multiplatform (KMP)** project targeting **Android** and **iOS** with **Compose Multiplatform** for a fully shared UI.

Core principles (see the PRD for full detail):

- **No login, no server.** All data lives locally on the device via **Room (SQLite)**.
- **Bilingual (EN/ID)** and **multi-currency** from day one — no hardcoded UI strings.
- Three balanced pillars: **occupancy control**, **billing & arrears**, **finance** (income − expenses = net).
- Sharing (bills/reports) goes through the OS **native share sheet**; reports export to **.xlsx** and **PDF**; reminders are **local notifications**.

The domain entities are: Property → Unit → Lease → Bill → Payment, plus Tenant, Expense, RentalType, and app Settings.

## Repository Overview

```
Rentzy/
├── app/
│   ├── androidApp/          # Android entry point (RentzyApplication, MainActivity)
│   ├── iosApp/              # Xcode project — consumes the "Shared" framework
│   └── shared/              # KMP umbrella: RentzyApp, NavHost + bottom bar, Koin assembly,
│   │                        #   iOS MainViewController. Produces the iOS "Shared" framework.
├── features/
│   ├── home/                # home-api (DashboardSummary) + home-impl (dashboard)
│   └── property/            # property-api (domain models) + property-impl (CRUD reference)
├── libraries/
│   ├── baseclass/           # Resource<T>, BaseViewModel, BaseUseCase, CoroutineDispatchers,
│   │                        #   shared domain enums (BillingPeriod, UnitStatus, ...)
│   ├── database/            # Room KMP: entities, DAOs, RentzyDatabase, expect/actual builder
│   ├── localstorage/        # AppPreference (expect/actual) + reactive SettingsStore
│   ├── platform/            # expect/actual bridges: Sharer, Notifier, ReportExporter, FilePreviewer
│   ├── design/              # RentzyTheme + Rentzy* Compose components
│   ├── ads/                 # AdBanner + AdsConsent (AdMob/UMP on Android, no-op on iOS)
│   └── ktutil/              # extensions, platform detection, locale-aware currency formatter
├── gradle/
│   └── libs.versions.toml   # Version catalog — single source of truth for versions
├── build.gradle.kts         # Root build script
└── settings.gradle.kts      # Module includes
```

> Only `home` and `property` are scaffolded end-to-end today. Other PRD features
> (tenants, leases, bills, expenses, reports, settings) are created during
> development, each following the `property` feature as the reference pattern.

## Tech Stack

| Category | Technology |
|----------|-----------|
| Language | Kotlin 2.3.21 |
| Build | Gradle 9.1 (Kotlin DSL) + Version Catalog (`libs.versions.toml`) |
| Android plugin | AGP 9.0.1, new KMP library plugin `com.android.kotlin.multiplatform.library` |
| UI Framework | Compose Multiplatform 1.11.1 |
| Navigation | JetBrains Navigation Compose 2.9.2 |
| DI | Koin 4.2.2 (BOM-based) |
| Persistence | Room 2.8.4 (KMP) + `androidx.sqlite:sqlite-bundled` 2.7.0 (BundledSQLiteDriver) |
| Annotation processing | KSP 2.3.11 (must match the Kotlin version) |
| Concurrency | kotlinx-coroutines 1.11.0 + Flow |
| Dates | kotlinx-datetime 0.7.1 |
| Preferences | SharedPreferences (Android) / NSUserDefaults (iOS) |
| iOS engine | Kotlin/Native, `Shared` static framework |
| JVM target | 11 |
| Android compileSdk / minSdk / targetSdk | 36 / 24 / 36 |

### Toolchain notes (IMPORTANT — read before changing versions)
- **KSP must match Kotlin exactly.** KSP currently tops out at **2.3.11 (Kotlin 2.3.x)**. There is **no KSP for Kotlin 2.4.x**, and Room requires KSP — so the project pins **Kotlin 2.3.21**. Do not bump Kotlin past what KSP supports.
- **Navigation is pinned to 2.9.2.** The 2.10.0-alpha line pulls a transitive `navigation-compose-android` that requires **AGP 9.1.0+ and compileSdk 37** (SDK 37 is not installed here). Stay on 2.9.2 unless the toolchain is upgraded deliberately.
- **Configuration cache is disabled** (`gradle.properties`): the KMP metadata transform task is not config-cache compatible on this Kotlin/Gradle combination.
- `material-icons-extended` is **not published** for CMP 1.11.1; use text/core alternatives.

## Setup

1. **IDE**: Android Studio (KMP plugin) or IntelliJ IDEA with Compose Multiplatform support; Xcode for the iOS app.
2. **JDK**: JDK 21 (managed via Gradle toolchain / `foojay-resolver-convention`).
3. **Local Properties**: `local.properties` must contain the correct `sdk.dir`. **Never commit this file.**
4. Clone, open, and let Gradle sync.

## Build & Run

| Command | Purpose |
|---------|---------|
| `./gradlew :app:androidApp:assembleDebug` | Build Android debug APK |
| `./gradlew :app:androidApp:installDebug` | Install Android debug build |
| `./gradlew :app:shared:linkDebugFrameworkIosSimulatorArm64` | Build the iOS `Shared` framework (simulator) |
| `./gradlew :app:shared:compileKotlinIosSimulatorArm64` | Fast iOS compile check |
| iOS app | Open `app/iosApp/iosApp.xcodeproj` in Xcode and run |
| `./gradlew test` | Run JVM/host unit tests |

The Xcode project builds the KMP framework via a run-script phase:
`cd "$SRCROOT/../.." && ./gradlew :app:shared:embedAndSignAppleFrameworkForXcode`.

## Guardrails (HIGH PRIORITY)

1. **Offline-first, no backend / no auth.** Never introduce networking, login, or cloud sync without explicit approval. The one approved exception is advertising: `libraries/ads` (AdMob + UMP consent, Android) may use the network to load ads. User data still never leaves the device.
2. **Do NOT commit secrets**: keystores, `local.properties`, signing configs, tokens.
3. **Do NOT change dependency/toolchain versions** in `libs.versions.toml` or build scripts unless explicitly requested (see toolchain notes above).
4. **Do NOT add new Gradle plugins** without explicit approval.
5. **Do NOT modify root `build.gradle.kts` or `settings.gradle.kts`** structure without explicit approval.
6. **Always run DB/file work off the main thread** using the injected `CoroutineDispatchers.io`.
7. **No hardcoded user-facing strings** — the app is bilingual (EN/ID).

## Definition of Done

- Code compiles for both `androidMain` and `iosMain`.
- Follows the module structure (`-api` / `-impl` separation; libraries for cross-cutting concerns).
- Uses the established base classes (`BaseViewModel`, `BaseUseCase`, `Resource<T>`).
- New persistence goes through Room entities/DAOs in `:libraries:database`; domain models stay in feature `-api`, mapped by a DataMapper in `-impl`.
- A Koin module is created/updated for new classes and added to `appModules` in `:app:shared`.
- Platform-specific code uses `expect`/`actual` correctly.
- No new user-facing hardcoded strings.
