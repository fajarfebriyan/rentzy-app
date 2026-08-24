# Rentzy — First-run & Settings — Design Spec

**Date:** 2026-08-24
**Status:** Approved for planning
**Feature area:** App launch flow (splash + onboarding), the Lainnya/Pengaturan settings screen, and app launcher icons.
**Source design:** Claude Design project `f72a1b61-…` — screens `SPLASH`, `ONBOARDING`, `PROFIL`, `SETUP`, `LAINNYA`; assets `rentzy-mark-*`, `rentzy-icon-*`.
**Related:** [PRD §6.9 Settings](../prd/2026-08-21-rentzy-design.md), [ai/spec.md](../../../ai/spec.md), [ai/architecture.md](../../../ai/architecture.md).

---

## 1. Goal

Deliver the app's first-run experience and settings home:

1. **Splash** — a branded animated launch screen.
2. **Onboarding** — a 3-step first-run setup (language + currency, owner profile, first property).
3. **Pengaturan** — the real Lainnya-tab settings screen (replacing today's dev-only `MoreScreen`).
4. **Logo/icons** — Android + iOS launcher icons and a reusable in-app brand mark.

All four share persisted state and a launch-flow gate, so they ship as one cohesive change.

## 2. Non-goals

- No notification/reminder scheduling — reminder rows are shown as **disabled "Segera hadir"** placeholders that activate when the notifications feature lands.
- No rental-type CRUD screen and no all-tenants screen — shown as **"Segera" rows**, not built.
- No property **units** captured during onboarding — step 3 creates a `Property` (name + address) only; units are added later in the Properti tab.
- No dynamic/full ISO currency list. `SettingsStore.currencyCode` is a free string (default `IDR`); the picker offers a small fixed shortlist defined in `settings-impl` (e.g. IDR, USD, EUR, SGD, MYR) — extendable later.

---

## 3. Architecture

### 3.1 New module `features/settings`

- Create `:features:settings:settings-impl` only (no `-api` — no other feature consumes it).
- Register in `settings.gradle.kts`.
- **Dependencies:** `libraries:{baseclass, database, design, localstorage}` + Compose/Koin/coroutines/datetime — mirroring `finance-impl`'s `build.gradle.kts`. **No dependency on any other feature's `-impl` or `-api`.**
- Package root: `com.rentzy.settings_impl` (namespace `com.rentzy.settings_impl`).
- Koin module `settingsModule` bound into app assembly (`AppModules.kt`).

Why a module (not the shell): matches the established `property/bills/finance` pattern; keeps `app/shared` a thin wiring layer. `app/shared/.../ui/MoreScreen.kt` is **deleted**; its sample-data dev tools move into the new settings screen.

### 3.2 Creating the first property without a feature dependency

`PropertyDao` (with `upsert`) and `PropertyEntity` live in `libraries:database`; the existing `SampleDataSeeder` already inserts properties there. Onboarding's "finish" inserts one `PropertyEntity(name, address)` via `PropertyDao` directly — no dependency on `property-impl`/`property-api`, guardrail-clean.

### 3.3 Shared state — `SettingsStore` additions

Add three persisted, observable fields (same `StateFlow` + setter pattern as `language`/`currencyCode`), backed by existing `AppPreference` string/boolean support:

| Field | Type | Default | Key |
|---|---|---|---|
| `ownerName` | `String` | `""` | `settings.owner_name` |
| `ownerPhone` | `String` | `""` | `settings.owner_phone` |
| `onboardingCompleted` | `Boolean` | `false` | `settings.onboarding_completed` |

Setters: `setOwnerName`, `setOwnerPhone`, `setOnboardingCompleted`. Existing `setLanguage`/`setCurrencyCode` reused.

### 3.4 Launch-flow gate (`app/shared` `RentzyApp`/`RentzyRoot`)

- `NavHost` `startDestination` → `"splash"`.
- Add non-top-level routes `"splash"` and `"onboarding"`. Because they aren't in `RentzyDestination.topLevel`, the existing `showBottomBar` logic hides the bottom bar automatically — no change to `RentzyBottomBar` wiring.
- Flow:

  ```
  splash ──(≈2.1s animation / tap-to-skip)──▶ read onboardingCompleted
                                                ├─ false ▶ navigate("onboarding")   (pop splash)
                                                └─ true  ▶ navigate(BERANDA)         (pop splash)
  onboarding ──(finish)──▶ navigate(BERANDA)  (pop splash+onboarding off back stack)
  ```
- Splash reads `settingsStore.onboardingCompleted` once when its exit animation completes.
- Reaching `beranda` uses the same tab-switch `navigate` options already used by `switchTab` (popUpTo start, single-top) so the back stack is clean and Android back from Beranda exits the app rather than returning to splash/onboarding.

### 3.5 Minimal native splash frame (kill white flash)

- **Android:** apply a brand-colored theme via `androidx.core:splashscreen` **only if the dependency already exists**; otherwise set the activity theme's `windowBackground` to the brand pink so the pre-Compose frame isn't white. No new Gradle plugin. (Toolchain guardrail: do not add new dependencies without noting it — if `core-splashscreen` is not already in the catalog, fall back to the `windowBackground` approach, which needs no new dependency.)
- **iOS:** set the `LaunchScreen` background to the brand pink (storyboard/asset), matching the Compose splash's first frame.

---

## 4. Brand mark & app icons

### 4.1 In-app mark — `libraries:design`

- Import `rentzy-mark-white.svg` (and color/mono variants as needed) from the Design project.
- Convert `rentzy-mark-white.svg` → an Android **vector drawable XML** placed in `libraries/design/src/commonMain/composeResources/drawable/` (Compose Multiplatform renders XML vector drawables on both targets; avoids raster blur at splash size).
- Add a reusable composable `RentzyMark(modifier, tint?)` in `com.rentzy.design.component` loading it via `painterResource`. Used by splash, onboarding header, and (optionally) settings profile avatar.

### 4.2 Android launcher icon

- Adaptive icon: `mipmap-anydpi-v26/ic_launcher.xml` + `ic_launcher_round.xml` referencing:
  - **background**: a gradient/solid brand drawable (`drawable/ic_launcher_background.xml`, already present — repoint to brand pink gradient).
  - **foreground**: the white Rentzy mark vector, inset to the adaptive safe zone.
- Legacy density PNGs (`mipmap-{m,h,xh,xxh,xxxh}dpi/ic_launcher.png` + `_round`) generated from `rentzy-icon-1024.png`.
- `AndroidManifest.xml` already points at `@mipmap/ic_launcher` / `@mipmap/ic_launcher_round` — no manifest change.

### 4.3 iOS launcher icon

- Replace `app/iosApp/iosApp/Assets.xcassets/AppIcon.appiconset/app-icon-1024.png` with the Rentzy `rentzy-icon-1024.png`. Keep the existing `Contents.json` (single 1024 entry).

### 4.4 Assets to import from the Design project

`rentzy-mark-white.svg`, `rentzy-mark-color.svg`, `rentzy-mark-mono.svg`, `rentzy-icon-1024.png` (and `rentzy-icon-512/192.png` for Android densities if convenient). Stored under the design library / platform icon dirs, not committed as secrets.

---

## 5. Screens

All strings are EN/ID. Use the existing in-code `t(en, id)` string-holder pattern (as `ShellStrings`/`HomeStrings` do) with a `SettingsStrings(lang)` holder selected by `SettingsStore.language`. Zero hardcoded user-facing strings.

### 5.1 Splash — `SplashScreen`

- Full-bleed gradient `#FF2E6E → #FF5A5C` (reuse/extend `RentzyTheme.tokens.headerGradient` or a local brush).
- Elements (from design): two expanding ring circles, a diagonal sheen sweep, the `RentzyMark` in a translucent rounded tile with a pop/scale entrance, "Rentzy" wordmark (800 weight), tagline "Kelola sewaan Anda", a bottom progress bar filling over ~2.1s, and footer `v0.1 · data tersimpan di perangkat`.
- Animations via Compose `Animatable`/`animate*AsState` + `LaunchedEffect`. Whole screen is tap-to-skip.
- On progress complete **or** tap: invoke `onFinished()` (host decides onboarding vs beranda).

### 5.2 Onboarding — `OnboardingScreen` (+ `OnboardingViewModel`)

One composable with internal step state `0..2`; a `Stepper`-style 3-dot indicator. ViewModel holds draft `language`, `currencyCode`, `ownerName`, `ownerPhone`, `propertyName`, `propertyAddress`.

- **Step 0 — Bahasa & Mata uang**: gradient welcome header with mark + "Selamat datang di Rentzy". Language chips (EN/ID) drive the draft (and re-label UI live). Currency shown as a selected IDR card (single option for MVP). "Lanjut".
- **Step 1 — Profil**: "Siapa nama Anda?" — `ownerName` (required; Lanjut disabled until non-blank), `ownerPhone` (optional, tel). Info note "Nama bisa diubah di Lainnya › Profil". "Kembali" / "Lanjut" with step "Langkah 2 dari 3".
- **Step 2 — Properti pertama**: "Properti pertama Anda" — `propertyName` (required), `propertyAddress`. "Selesai & mulai".
- **Finish action** (`OnboardingViewModel.finish`, off the main dispatcher):
  1. `setLanguage`, `setCurrencyCode`, `setOwnerName`, `setOwnerPhone`.
  2. Insert `PropertyEntity(name=propertyName, address=propertyAddress)` via `PropertyDao`.
  3. `setOnboardingCompleted(true)`.
  4. Emit a one-shot "done" event → host navigates to Beranda.
- Reuse existing design components (`RentzyButton`, `RentzySecondaryButton`, `RentzyLabeledField`/`RentzyTextField`, `RentzyGradientHeader`) rather than bespoke inputs.

### 5.3 Pengaturan — `SettingsScreen` (+ `SettingsViewModel`)

Lainnya tab. **Gradient header** ("Pengaturan") for consistency with other tabs. Sections top-to-bottom:

1. **PREFERENSI** (functional)
   - **Bahasa** row → opens a picker (bottom sheet or dialog) → `setLanguage`; whole UI re-labels live.
   - **Mata uang** row → picker → `setCurrencyCode`.
2. **DATA**
   - **Profil** card (moved here per direction — not a hero card at top): `ownerName` + `ownerPhone` inputs + "Simpan profil" → `setOwnerName`/`setOwnerPhone`, confirmation feedback.
   - **Kelola tipe sewa** — disabled row with "Segera" marker + short note.
   - **Semua penyewa** — disabled row with "Segera" marker + short note.
   - **Data contoh (DEV)** — the existing "Isi data contoh" / "Hapus semua data" buttons (from today's `MoreScreen`), preserved.
3. **PENGINGAT** — the two toggles (Tagihan jatuh tempo, Kontrak berakhir) rendered **disabled** with the note "Segera hadir — aktif saat pengingat notifikasi siap."
4. Footer: `Rentzy v0.1 · Data tersimpan di perangkat ini`.

`SettingsViewModel` exposes `ownerName`, `ownerPhone`, `language`, `currencyCode` from `SettingsStore`; actions `saveProfile`, `setLanguage`, `setCurrency`, `seedSampleData`, `clearAllData` (the last two call `SampleDataSeeder` as `MoreScreen` does today). Follows the repo's `BaseViewModel`/state pattern where it earns it; a simple screen may hold state via the store's flows directly.

---

## 6. Data flow

```
Splash ──onFinished──▶ RentzyRoot gate ──reads──▶ SettingsStore.onboardingCompleted
Onboarding ──finish──▶ OnboardingViewModel ──▶ SettingsStore setters + PropertyDao.upsert
Pengaturan ──actions─▶ SettingsViewModel ──▶ SettingsStore setters / SampleDataSeeder
SettingsStore.language (StateFlow) ──▶ ShellStrings/SettingsStrings re-render whole UI on change
```

## 7. Error handling & edge cases

- **Onboarding property insert failure**: wrap in `runCatching`; on failure still set `onboardingCompleted=true` and proceed (offline-first — never trap the user on setup). Log/no-op.
- **Blank required fields**: Lanjut/Finish disabled until `ownerName` (step 1) and `propertyName` (step 2) are non-blank.
- **Re-run onboarding**: not exposed in this pass (the design's "Ulangi penyiapan" demo row is a prototype affordance, omitted).
- **Splash on every cold start**: shown always (brand moment); routing decision happens at its end.
- **Language change mid-session** (onboarding or settings): already reactive via `SettingsStore.language` StateFlow → `ShellStrings`/`SettingsStrings`.

## 8. Testing

Per `ai/testing-conventions.md` (fakes over mocks, AAA):

- `SettingsStore`: new getters/setters persist and emit (fake `AppPreference`).
- `OnboardingViewModel`: `finish()` persists all draft fields, inserts one property (fake `PropertyDao`), sets `onboardingCompleted`, emits done; Lanjut/Finish gating on blank name/property.
- `SettingsViewModel`: `saveProfile` persists name/phone; `setLanguage`/`setCurrency` update the store; seed/clear delegate to the seeder.
- Launch-gate logic (`onboardingCompleted → route`) unit-tested at the decision function if extracted; otherwise covered by ViewModel/store tests.
- Both targets must compile (`androidMain` + `iosMain`).

## 9. Deliverables checklist

- [ ] `:features:settings:settings-impl` module + Gradle wiring + Koin module.
- [ ] `SettingsStore`: `ownerName`, `ownerPhone`, `onboardingCompleted` (+ setters, tests).
- [ ] `RentzyMark` composable + imported mark vector in `libraries:design`.
- [ ] `SplashScreen` + native splash frame (Android theme bg, iOS LaunchScreen).
- [ ] `OnboardingScreen` + `OnboardingViewModel` (+ tests) + `SettingsStrings`.
- [ ] `SettingsScreen` + `SettingsViewModel` (+ tests); delete `MoreScreen.kt`.
- [ ] `RentzyApp` launch-flow gate (splash → onboarding/beranda routes).
- [ ] Android adaptive + legacy launcher icons; iOS AppIcon 1024.
- [ ] EN/ID strings for every new user-facing string.
