# Rentzy

**Rentzy** is an **offline-first** rental-management app for landlords, built with **Kotlin Multiplatform** (Android + iOS) and a shared **Compose Multiplatform** UI. No login, no server — all data lives locally via **Room**.

## For AI agents & contributors

All architecture, conventions, and guardrails live in [`ai/`](./ai/README.md). **Start there.**

## Project structure

```
app/
├── androidApp/   # Android entry point
├── iosApp/       # Xcode project (consumes the "Shared" framework)
└── shared/       # KMP umbrella: RentzyApp, NavHost, Koin assembly, iOS entry point
features/         # <name>-api (domain models) + <name>-impl (data/domain/presentation/di)
├── home/         # dashboard
└── property/     # properties & units — the reference feature
libraries/        # baseclass, database (Room), localstorage, platform, design, ktutil
gradle/           # libs.versions.toml — single source of truth for versions
```

## Build & run

```bash
# Android
./gradlew :app:androidApp:assembleDebug      # build debug APK
./gradlew :app:androidApp:installDebug       # install on device/emulator
```

```bash
# iOS shared framework (fast compile check)
./gradlew :app:shared:compileKotlinIosSimulatorArm64
```

For the iOS app, open `app/iosApp/iosApp.xcodeproj` in Xcode and run — the KMP framework is built by a run-script phase.

```bash
# Tests
./gradlew test
```

## Toolchain

Kotlin 2.3.21 · Compose Multiplatform 1.11.1 · Room 2.8.4 (KMP) · Koin 4.2.2 · Navigation Compose 2.9.2 · AGP 9.0.1 · Gradle 9.1 · JDK 21.

> ⚠️ Versions are sensitive (KSP must match Kotlin; navigation pinned for AGP compatibility). See [`ai/spec.md`](./ai/spec.md) before changing them.
