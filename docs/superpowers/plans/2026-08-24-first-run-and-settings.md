# First-run & Settings Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Ship Rentzy's first-run experience (animated splash + 3-step onboarding), the real "Pengaturan" settings screen on the Lainnya tab, and Android/iOS launcher icons + an in-app brand mark.

**Architecture:** A new `features/settings/settings-impl` module holds Splash, Onboarding, and Settings screens + ViewModels. New persisted state (`ownerName`, `ownerPhone`, `onboardingCompleted`) is added to `SettingsStore`, exposed via a new `AppSettings` interface so ViewModels are fakeable in tests. `RentzyApp` gains a launch-flow gate: `splash → (first run?) onboarding → beranda`. Onboarding creates the first property via `PropertyDao` (in `libraries:database`), so `settings-impl` never depends on another feature.

**Tech Stack:** Kotlin Multiplatform, Compose Multiplatform, Koin, kotlinx-coroutines/Flow, Room KMP, Navigation Compose. Spec: [`docs/superpowers/specs/2026-08-24-first-run-and-settings-design.md`](../specs/2026-08-24-first-run-and-settings-design.md).

---

## File Structure

**New — `features/settings/settings-impl/`**
- `build.gradle.kts` — module build (copy of `finance-impl`'s).
- `src/commonMain/kotlin/com/rentzy/settings_impl/di/SettingsModule.kt` — Koin bindings.
- `.../domain/CreateFirstProperty.kt` — `fun interface` + default impl (property insert).
- `.../presentation/SettingsStrings.kt` — EN/ID strings for splash + onboarding + settings.
- `.../presentation/OnboardingState.kt`, `OnboardingViewModel.kt`, `OnboardingScreen.kt`.
- `.../presentation/SettingsState.kt`, `SettingsViewModel.kt`, `SettingsScreen.kt`.
- `.../presentation/SplashScreen.kt`.
- `src/commonTest/kotlin/com/rentzy/settings_impl/FakeAppSettings.kt` — test double.
- `.../presentation/OnboardingViewModelTest.kt`, `SettingsViewModelTest.kt`.

**Modified**
- `settings.gradle.kts` — add module include.
- `app/shared/build.gradle.kts` — depend on `settings-impl`.
- `app/shared/.../di/AppModules.kt` — register `settingsModule`.
- `app/shared/.../ui/RentzyApp.kt` — splash/onboarding routes + gate; swap `MoreScreen`→`SettingsScreen`.
- **Delete** `app/shared/.../ui/MoreScreen.kt`.
- `libraries/localstorage/.../SettingsStore.kt` — new fields + `AppSettings` interface.
- `libraries/localstorage/.../di/LocalStorageModule.kt` — bind `AppSettings`.
- `libraries/design/src/commonMain/composeResources/drawable/rentzy_mark.xml` — brand mark vector.
- `libraries/design/.../component/RentzyMark.kt` — mark composable.
- Android: `app/androidApp/src/main/res/**` launcher icons + splash theme; `AndroidManifest.xml` theme.
- iOS: `app/iosApp/iosApp/Assets.xcassets/AppIcon.appiconset/app-icon-1024.png`; LaunchScreen background.

---

## Task 1: Scaffold the `settings-impl` module

**Files:**
- Create: `features/settings/settings-impl/build.gradle.kts`
- Create: `features/settings/settings-impl/src/commonMain/kotlin/com/rentzy/settings_impl/di/SettingsModule.kt`
- Modify: `settings.gradle.kts` (after line 53)
- Modify: `app/shared/build.gradle.kts` (after line 37)
- Modify: `app/shared/src/commonMain/kotlin/com/rentzy/shared/di/AppModules.kt`

- [ ] **Step 1: Create the module build file** — identical to `finance-impl`'s but namespace `com.rentzy.settings_impl`.

`features/settings/settings-impl/build.gradle.kts`:
```kotlin
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    iosArm64()
    iosSimulatorArm64()

    android {
        namespace = "com.rentzy.settings_impl"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()
        compilerOptions {
            jvmTarget = JvmTarget.JVM_11
        }
        withHostTest {}
    }

    sourceSets {
        commonMain.dependencies {
            implementation(project(":libraries:baseclass"))
            implementation(project(":libraries:database"))
            implementation(project(":libraries:design"))
            implementation(project(":libraries:ktutil"))
            implementation(project(":libraries:localstorage"))

            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
            implementation(libs.androidx.lifecycle.viewmodel)
            implementation(libs.androidx.lifecycle.runtimeCompose)

            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.datetime)
            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
            implementation(libs.koin.compose)
            implementation(libs.koin.compose.viewmodel)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}
```

- [ ] **Step 2: Create an empty Koin module** so the graph wires up.

`features/settings/settings-impl/src/commonMain/kotlin/com/rentzy/settings_impl/di/SettingsModule.kt`:
```kotlin
package com.rentzy.settings_impl.di

import org.koin.core.module.Module
import org.koin.dsl.module

val settingsModule: Module = module {
}
```

- [ ] **Step 3: Register the module in `settings.gradle.kts`** — add after `include(":features:finance:finance-impl")` (line 53):
```kotlin
include(":features:settings:settings-impl")
```

- [ ] **Step 4: Add the dependency in `app/shared/build.gradle.kts`** — add after line 37 (`implementation(project(":features:finance:finance-impl"))`):
```kotlin
            implementation(project(":features:settings:settings-impl"))
```

- [ ] **Step 5: Register `settingsModule` in `AppModules.kt`** — add the import next to the other feature imports and append `settingsModule` to the Features list:
```kotlin
import com.rentzy.settings_impl.di.settingsModule
```
```kotlin
    // Features
    homeModule,
    propertyModule,
    billsModule,
    financeModule,
    settingsModule,
```

- [ ] **Step 6: Verify the project configures and compiles.**

Run: `./gradlew :features:settings:settings-impl:compileKotlinIosSimulatorArm64 :app:shared:compileKotlinIosSimulatorArm64 -q`
Expected: BUILD SUCCESSFUL (empty module compiles; app still builds).

- [ ] **Step 7: Commit.**
```bash
git add features/settings settings.gradle.kts app/shared/build.gradle.kts app/shared/src/commonMain/kotlin/com/rentzy/shared/di/AppModules.kt
git commit -m "feat(settings): scaffold settings-impl module and wire into app graph"
```

---

## Task 2: `AppSettings` interface + new `SettingsStore` fields

**Files:**
- Modify: `libraries/localstorage/src/commonMain/kotlin/com/rentzy/localstorage/SettingsStore.kt`
- Modify: `libraries/localstorage/src/commonMain/kotlin/com/rentzy/localstorage/di/LocalStorageModule.kt`

Existing concrete `koinInject<SettingsStore>()` call sites stay working — `SettingsStore` remains a concrete class and keeps all current members; we only *add* fields and an interface it implements.

- [ ] **Step 1: Add the `AppSettings` interface and new fields to `SettingsStore.kt`.**

Add this interface above the class:
```kotlin
/**
 * The subset of [SettingsStore] that first-run and settings ViewModels depend on.
 * Exists so those ViewModels can be unit-tested with an in-memory fake.
 */
interface AppSettings {
    val language: kotlinx.coroutines.flow.StateFlow<AppLanguage>
    val currencyCode: kotlinx.coroutines.flow.StateFlow<String>
    val ownerName: kotlinx.coroutines.flow.StateFlow<String>
    val ownerPhone: kotlinx.coroutines.flow.StateFlow<String>
    val onboardingCompleted: kotlinx.coroutines.flow.StateFlow<Boolean>

    fun setLanguage(language: AppLanguage)
    fun setCurrencyCode(code: String)
    fun setOwnerName(name: String)
    fun setOwnerPhone(phone: String)
    fun setOnboardingCompleted(completed: Boolean)
}
```

Change the class declaration to `class SettingsStore(private val prefs: AppPreference) : AppSettings {` and mark the existing `language`, `currencyCode`, `setLanguage`, `setCurrencyCode` members with `override`. Add the three new backing flows next to the existing ones:
```kotlin
    private val _ownerName = MutableStateFlow(prefs.getString(KEY_OWNER_NAME, ""))
    override val ownerName: StateFlow<String> = _ownerName.asStateFlow()

    private val _ownerPhone = MutableStateFlow(prefs.getString(KEY_OWNER_PHONE, ""))
    override val ownerPhone: StateFlow<String> = _ownerPhone.asStateFlow()

    private val _onboardingCompleted = MutableStateFlow(prefs.getBoolean(KEY_ONBOARDING_DONE, false))
    override val onboardingCompleted: StateFlow<Boolean> = _onboardingCompleted.asStateFlow()
```
Add the setters (mark `setLanguage`/`setCurrencyCode` `override` too):
```kotlin
    override fun setOwnerName(name: String) {
        prefs.putString(KEY_OWNER_NAME, name)
        _ownerName.value = name
    }

    override fun setOwnerPhone(phone: String) {
        prefs.putString(KEY_OWNER_PHONE, phone)
        _ownerPhone.value = phone
    }

    override fun setOnboardingCompleted(completed: Boolean) {
        prefs.putBoolean(KEY_ONBOARDING_DONE, completed)
        _onboardingCompleted.value = completed
    }
```
Add the keys to the `companion object`:
```kotlin
        const val KEY_OWNER_NAME = "settings.owner_name"
        const val KEY_OWNER_PHONE = "settings.owner_phone"
        const val KEY_ONBOARDING_DONE = "settings.onboarding_completed"
```
> Note: `reminderOffsetDays` stays on the concrete class only (not in `AppSettings`) — the reminder feature isn't built yet.

- [ ] **Step 2: Bind `AppSettings` in `LocalStorageModule.kt`** so ViewModels can inject the interface (same singleton instance):
```kotlin
import com.rentzy.localstorage.AppSettings
```
```kotlin
val localStorageModule = module {
    single { SettingsStore(get()) }
    single<AppSettings> { get<SettingsStore>() }
}
```

- [ ] **Step 3: Verify it compiles on both targets.**

Run: `./gradlew :libraries:localstorage:compileKotlinIosSimulatorArm64 :libraries:localstorage:compileDebugKotlinAndroid -q`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 4: Commit.**
```bash
git add libraries/localstorage
git commit -m "feat(settings): add owner name/phone + onboarding flag; extract AppSettings"
```

---

## Task 3: Brand mark drawable + `RentzyMark` composable

**Files:**
- Create: `libraries/design/src/commonMain/composeResources/drawable/rentzy_mark.xml`
- Create: `libraries/design/src/commonMain/kotlin/com/rentzy/design/component/RentzyMark.kt`

The mark is a single white glyph path (from `assets/rentzy-mark-white.svg`, viewport 982.9×1000). Rendered white and tintable via `ColorFilter` at the call site.

- [ ] **Step 1: Create the vector drawable.**

`libraries/design/src/commonMain/composeResources/drawable/rentzy_mark.xml`:
```xml
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="98dp"
    android:height="100dp"
    android:viewportWidth="982.9"
    android:viewportHeight="1000">
    <path
        android:fillColor="#FFFFFFFF"
        android:pathData="M463.3 10.4L470.0 14.7L581.4 169.5L571.6 166.5L473.7 106.5L466.3 105.3L466.3 584.5L361.7 648.7L361.1 255.8L356.8 255.8L249.7 321.9L235.0 328.6L233.8 151.2Z M498.2 157.9L550.8 187.3L860.5 374.5L861.7 581.4L466.3 830.5L465.1 990.2L276.0 990.2L274.2 987.8L275.4 738.1L688.5 480.4L683.6 474.9L496.9 362.9Z M325.6 309.7L330.5 311.5L331.1 321.3L330.5 668.3L243.6 723.4L243.6 989.0L11.6 990.2L9.8 987.1L11.0 955.9L101.6 955.3L101.6 446.8Z M708.7 714.8L716.0 720.9L880.0 954.1L881.9 955.9L971.8 955.9L973.1 988.4L971.2 990.2L687.3 990.2L684.8 987.8L560.0 809.1Z" />
</vector>
```

- [ ] **Step 2: Create the `RentzyMark` composable** (default renders as-is; pass `tint` to recolor).

`libraries/design/src/commonMain/kotlin/com/rentzy/design/component/RentzyMark.kt`:
```kotlin
package com.rentzy.design.component

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import org.jetbrains.compose.resources.painterResource
import rentzy.libraries.design.generated.resources.Res
import rentzy.libraries.design.generated.resources.rentzy_mark

/** The Rentzy monogram. White by default; pass [tint] to recolor (e.g. brand pink on white). */
@Composable
fun RentzyMark(
    modifier: Modifier = Modifier,
    tint: Color? = null,
) {
    Image(
        painter = painterResource(Res.drawable.rentzy_mark),
        contentDescription = "Rentzy",
        modifier = modifier,
        colorFilter = tint?.let { ColorFilter.tint(it) },
    )
}
```

- [ ] **Step 3: Verify the resource accessor generates and it compiles.**

Run: `./gradlew :libraries:design:compileKotlinIosSimulatorArm64 -q`
Expected: BUILD SUCCESSFUL (the generated `Res.drawable.rentzy_mark` resolves).

- [ ] **Step 4: Commit.**
```bash
git add libraries/design/src/commonMain/composeResources/drawable/rentzy_mark.xml libraries/design/src/commonMain/kotlin/com/rentzy/design/component/RentzyMark.kt
git commit -m "feat(design): add Rentzy brand mark drawable and RentzyMark composable"
```

---

## Task 4: `SettingsStrings` (EN/ID)

**Files:**
- Create: `features/settings/settings-impl/src/commonMain/kotlin/com/rentzy/settings_impl/presentation/SettingsStrings.kt`

Follows the in-code `t(en, id)` holder pattern used by `ShellStrings`. Covers splash, onboarding, and the settings screen.

- [ ] **Step 1: Create the strings holder.**
```kotlin
package com.rentzy.settings_impl.presentation

import com.rentzy.baseclass.domain.AppLanguage

/** EN/ID strings for the first-run flow (splash, onboarding) and the Pengaturan screen. */
class SettingsStrings(private val lang: AppLanguage) {
    // Splash
    val tagline get() = t("Manage your rentals", "Kelola sewaan Anda")
    val splashFooter get() = t("v0.1 · data stored on device", "v0.1 · data tersimpan di perangkat")

    // Onboarding — shared
    val back get() = t("Back", "Kembali")
    val next get() = t("Next", "Lanjut")
    fun stepOf(n: Int) = t("Step $n of 3", "Langkah $n dari 3")

    // Onboarding — step 1
    val welcomeTitle get() = t("Welcome to Rentzy", "Selamat datang di Rentzy")
    val welcomeSubtitle get() = t(
        "Manage properties, tenants, bills & finances — all stored on your phone.",
        "Kelola properti, penyewa, tagihan & keuangan — semua tersimpan di ponsel Anda.",
    )
    val languageLabel get() = t("LANGUAGE", "BAHASA")
    val currencyLabel get() = t("CURRENCY", "MATA UANG")
    val currencyRupiah get() = t("Indonesian Rupiah", "Rupiah Indonesia")

    // Onboarding — step 2
    val nameTitle get() = t("What's your name?", "Siapa nama Anda?")
    val nameSubtitle get() = t(
        "Used to greet you on the home screen and as the sender name on receipts.",
        "Dipakai untuk sapaan di beranda dan nama pengirim struk ke penyewa.",
    )
    val fullNameLabel get() = t("FULL NAME", "NAMA LENGKAP")
    val fullNamePlaceholder get() = t("e.g. Hendra Pratama", "cth. Hendra Pratama")
    val whatsappOptionalLabel get() = t("WHATSAPP NUMBER · optional", "NOMOR WHATSAPP · opsional")
    val phonePlaceholder get() = t("e.g. 0812 3456 7890", "cth. 0812 3456 7890")
    val nameHint get() = t(
        "You can change your name anytime in More › Profile.",
        "Nama bisa diubah kapan saja di Lainnya › Profil.",
    )

    // Onboarding — step 3
    val firstPropertyTitle get() = t("Your first property", "Properti pertama Anda")
    val firstPropertySubtitle get() = t(
        "Name the building/location, then add its units later.",
        "Beri nama gedung/lokasi, unitnya bisa ditambah nanti.",
    )
    val propertyNameLabel get() = t("PROPERTY NAME", "NAMA PROPERTI")
    val propertyNamePlaceholder get() = t("e.g. Kos Melati", "cth. Kos Melati")
    val addressLabel get() = t("ADDRESS", "ALAMAT")
    val addressPlaceholder get() = t("e.g. Jl. Melati No. 12", "cth. Jl. Melati No. 12")
    val finish get() = t("Finish & start", "Selesai & mulai")

    // Settings (Pengaturan)
    val settingsTitle get() = t("Settings", "Pengaturan")
    val prefsSection get() = t("PREFERENCES", "PREFERENSI")
    val languageRow get() = t("Language", "Bahasa")
    val currencyRow get() = t("Currency", "Mata uang")
    val dataSection get() = t("DATA", "DATA")
    val profileTitle get() = t("Profile", "Profil")
    val ownerNameLabel get() = t("USER NAME", "NAMA PENGGUNA")
    val ownerNamePlaceholder get() = t("Your name", "Nama Anda")
    val whatsappLabel get() = t("WHATSAPP NUMBER", "NOMOR WHATSAPP")
    val saveProfile get() = t("Save profile", "Simpan profil")
    val manageRentalTypes get() = t("Manage rental types", "Kelola tipe sewa")
    val allTenants get() = t("All tenants", "Semua penyewa")
    val comingSoon get() = t("Soon", "Segera")
    val remindersSection get() = t("REMINDERS", "PENGINGAT")
    val remindersComingSoon get() = t(
        "Coming soon — activates when reminder notifications are ready.",
        "Segera hadir — aktif saat pengingat notifikasi siap.",
    )
    val billDueReminder get() = t("Bill due", "Tagihan jatuh tempo")
    val billDueDetail get() = t("D-3 and on the due date", "H-3 dan pada hari-H")
    val leaseEndReminder get() = t("Lease ending", "Kontrak berakhir")
    val leaseEndDetail get() = t("D-30 before it ends", "H-30 sebelum berakhir")
    val sampleDataSection get() = t("SAMPLE DATA (DEV)", "DATA CONTOH (DEV)")
    val fillSampleData get() = t("Fill sample data", "Isi data contoh")
    val clearAllData get() = t("Clear all data", "Hapus semua data")
    val footer get() = t("Rentzy v0.1 · Data stored on this device", "Rentzy v0.1 · Data tersimpan di perangkat ini")

    private fun t(en: String, id: String) = if (lang == AppLanguage.ID) id else en
}
```

- [ ] **Step 2: Verify compile.**

Run: `./gradlew :features:settings:settings-impl:compileKotlinIosSimulatorArm64 -q`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 3: Commit.**
```bash
git add features/settings/settings-impl/src/commonMain/kotlin/com/rentzy/settings_impl/presentation/SettingsStrings.kt
git commit -m "feat(settings): add EN/ID strings for first-run flow and settings"
```

---

## Task 5: `CreateFirstProperty` use case

**Files:**
- Create: `features/settings/settings-impl/src/commonMain/kotlin/com/rentzy/settings_impl/domain/CreateFirstProperty.kt`
- Modify: `features/settings/settings-impl/.../di/SettingsModule.kt`

- [ ] **Step 1: Create the use case (interface + default impl over `PropertyDao`).**
```kotlin
package com.rentzy.settings_impl.domain

import com.rentzy.database.dao.PropertyDao
import com.rentzy.database.entity.PropertyEntity

/** Inserts the landlord's first property during onboarding. Fakeable in tests. */
fun interface CreateFirstProperty {
    /** @return the new property id. */
    suspend operator fun invoke(name: String, address: String): Long
}

class DefaultCreateFirstProperty(
    private val propertyDao: PropertyDao,
) : CreateFirstProperty {
    override suspend fun invoke(name: String, address: String): Long =
        propertyDao.upsert(PropertyEntity(name = name.trim(), address = address.trim()))
}
```

- [ ] **Step 2: Bind it in `SettingsModule.kt`.**
```kotlin
package com.rentzy.settings_impl.di

import com.rentzy.settings_impl.domain.CreateFirstProperty
import com.rentzy.settings_impl.domain.DefaultCreateFirstProperty
import org.koin.core.module.Module
import org.koin.dsl.module

val settingsModule: Module = module {
    single<CreateFirstProperty> { DefaultCreateFirstProperty(get()) }
}
```

- [ ] **Step 3: Verify compile.**

Run: `./gradlew :features:settings:settings-impl:compileKotlinIosSimulatorArm64 -q`
Expected: BUILD SUCCESSFUL (`PropertyDao`/`PropertyEntity` resolve from `libraries:database`).

- [ ] **Step 4: Commit.**
```bash
git add features/settings/settings-impl/src/commonMain/kotlin/com/rentzy/settings_impl
git commit -m "feat(settings): add CreateFirstProperty use case"
```

---

## Task 6: `OnboardingViewModel` (TDD)

**Files:**
- Create: `features/settings/.../presentation/OnboardingState.kt`
- Create: `features/settings/.../presentation/OnboardingViewModel.kt`
- Create: `features/settings/src/commonTest/kotlin/com/rentzy/settings_impl/FakeAppSettings.kt`
- Test: `features/settings/src/commonTest/kotlin/com/rentzy/settings_impl/presentation/OnboardingViewModelTest.kt`

- [ ] **Step 1: Create the state.**

`OnboardingState.kt`:
```kotlin
package com.rentzy.settings_impl.presentation

import com.rentzy.baseclass.domain.AppLanguage

data class OnboardingState(
    val step: Int = 0,                       // 0 = language/currency, 1 = profile, 2 = property
    val language: AppLanguage = AppLanguage.ID,
    val currencyCode: String = "IDR",
    val ownerName: String = "",
    val ownerPhone: String = "",
    val propertyName: String = "",
    val propertyAddress: String = "",
    val finished: Boolean = false,           // one-shot: host navigates to Beranda when true
) {
    val canAdvanceFromProfile: Boolean get() = ownerName.isNotBlank()
    val canFinish: Boolean get() = propertyName.isNotBlank()
}
```

- [ ] **Step 2: Create the test double `FakeAppSettings`.**
```kotlin
package com.rentzy.settings_impl

import com.rentzy.baseclass.domain.AppLanguage
import com.rentzy.localstorage.AppSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class FakeAppSettings(
    language: AppLanguage = AppLanguage.ID,
    currency: String = "IDR",
) : AppSettings {
    private val _language = MutableStateFlow(language)
    override val language: StateFlow<AppLanguage> = _language
    private val _currency = MutableStateFlow(currency)
    override val currencyCode: StateFlow<String> = _currency
    private val _ownerName = MutableStateFlow("")
    override val ownerName: StateFlow<String> = _ownerName
    private val _ownerPhone = MutableStateFlow("")
    override val ownerPhone: StateFlow<String> = _ownerPhone
    private val _onboarded = MutableStateFlow(false)
    override val onboardingCompleted: StateFlow<Boolean> = _onboarded

    override fun setLanguage(language: AppLanguage) { _language.value = language }
    override fun setCurrencyCode(code: String) { _currency.value = code }
    override fun setOwnerName(name: String) { _ownerName.value = name }
    override fun setOwnerPhone(phone: String) { _ownerPhone.value = phone }
    override fun setOnboardingCompleted(completed: Boolean) { _onboarded.value = completed }
}
```

- [ ] **Step 3: Write the failing test.**

`OnboardingViewModelTest.kt`:
```kotlin
package com.rentzy.settings_impl.presentation

import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.baseclass.domain.AppLanguage
import com.rentzy.settings_impl.FakeAppSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class OnboardingViewModelTest {
    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = object : CoroutineDispatchers {
        override val main = testDispatcher; override val io = testDispatcher
        override val default = testDispatcher; override val unconfined = Dispatchers.Unconfined
    }

    private class RecordingCreate : com.rentzy.settings_impl.domain.CreateFirstProperty {
        val calls = mutableListOf<Pair<String, String>>()
        override suspend fun invoke(name: String, address: String): Long {
            calls.add(name to address); return 1L
        }
    }

    private fun vm(settings: FakeAppSettings = FakeAppSettings(), create: RecordingCreate = RecordingCreate()) =
        OnboardingViewModel(settings, create, dispatchers)

    @Test fun profile_step_gates_on_blank_name() {
        val vm = vm()
        assertFalse(vm.state.value.canAdvanceFromProfile)
        vm.onName("Hendra")
        assertTrue(vm.state.value.canAdvanceFromProfile)
    }

    @Test fun selecting_language_updates_settings_live() {
        val settings = FakeAppSettings(language = AppLanguage.ID)
        val vm = vm(settings)
        vm.selectLanguage(AppLanguage.EN)
        assertEquals(AppLanguage.EN, settings.language.value)
        assertEquals(AppLanguage.EN, vm.state.value.language)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test fun finish_persists_everything_creates_property_and_signals_done() = runTest(testDispatcher) {
        val settings = FakeAppSettings()
        val create = RecordingCreate()
        val vm = vm(settings, create)
        vm.selectLanguage(AppLanguage.EN)
        vm.onName("Hendra")
        vm.onPhone("0812")
        vm.onPropertyName("Kos Melati")
        vm.onPropertyAddress("Jl. Melati 12")
        vm.finish()
        advanceUntilIdle()

        assertEquals("Hendra", settings.ownerName.value)
        assertEquals("0812", settings.ownerPhone.value)
        assertEquals(AppLanguage.EN, settings.language.value)
        assertTrue(settings.onboardingCompleted.value)
        assertEquals(listOf("Kos Melati" to "Jl. Melati 12"), create.calls)
        assertTrue(vm.state.value.finished)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test fun finish_is_noop_when_property_name_blank() = runTest(testDispatcher) {
        val settings = FakeAppSettings()
        val vm = vm(settings)
        vm.finish()
        advanceUntilIdle()
        assertFalse(settings.onboardingCompleted.value)
        assertFalse(vm.state.value.finished)
    }
}
```

- [ ] **Step 4: Run it to verify it fails (VM doesn't exist yet).**

Run: `./gradlew :features:settings:settings-impl:iosSimulatorArm64Test --tests "*OnboardingViewModelTest*" -q`
Expected: FAIL / compilation error — `OnboardingViewModel` unresolved.

- [ ] **Step 5: Implement `OnboardingViewModel`.**
```kotlin
package com.rentzy.settings_impl.presentation

import androidx.lifecycle.viewModelScope
import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.baseclass.domain.AppLanguage
import com.rentzy.baseclass.viewmodel.BaseViewModel
import com.rentzy.localstorage.AppSettings
import com.rentzy.settings_impl.domain.CreateFirstProperty
import kotlinx.coroutines.launch

class OnboardingViewModel(
    private val settings: AppSettings,
    private val createFirstProperty: CreateFirstProperty,
    private val dispatchers: CoroutineDispatchers,
) : BaseViewModel<OnboardingState>(
    OnboardingState(
        language = settings.language.value,
        currencyCode = settings.currencyCode.value,
        ownerName = settings.ownerName.value,
        ownerPhone = settings.ownerPhone.value,
    ),
) {
    fun selectLanguage(language: AppLanguage) {
        settings.setLanguage(language)                 // re-labels the whole UI live
        setState { copy(language = language) }
    }

    fun selectCurrency(code: String) = setState { copy(currencyCode = code) }
    fun onName(value: String) = setState { copy(ownerName = value) }
    fun onPhone(value: String) = setState { copy(ownerPhone = value) }
    fun onPropertyName(value: String) = setState { copy(propertyName = value) }
    fun onPropertyAddress(value: String) = setState { copy(propertyAddress = value) }

    fun next() = setState { copy(step = (step + 1).coerceAtMost(2)) }
    fun back() = setState { copy(step = (step - 1).coerceAtLeast(0)) }

    fun finish() {
        val s = currentState
        if (s.propertyName.isBlank()) return
        viewModelScope.launch(dispatchers.io) {
            settings.setLanguage(s.language)
            settings.setCurrencyCode(s.currencyCode)
            settings.setOwnerName(s.ownerName.trim())
            settings.setOwnerPhone(s.ownerPhone.trim())
            runCatching { createFirstProperty(s.propertyName, s.propertyAddress) }
            settings.setOnboardingCompleted(true)
            setState { copy(finished = true) }
        }
    }
}
```

- [ ] **Step 6: Run the tests to verify they pass.**

Run: `./gradlew :features:settings:settings-impl:iosSimulatorArm64Test --tests "*OnboardingViewModelTest*" -q`
Expected: PASS (4 tests).

- [ ] **Step 7: Commit.**
```bash
git add features/settings/settings-impl/src
git commit -m "feat(settings): OnboardingViewModel + tests"
```

---

## Task 7: `SettingsViewModel` (TDD)

**Files:**
- Create: `features/settings/.../presentation/SettingsState.kt`
- Create: `features/settings/.../presentation/SettingsViewModel.kt`
- Test: `features/settings/src/commonTest/kotlin/com/rentzy/settings_impl/presentation/SettingsViewModelTest.kt`

Uses `SampleDataSeeder` (from `libraries:database`) for the dev sample-data buttons, exactly as the old `MoreScreen` did.

- [ ] **Step 1: Create the state.**

`SettingsState.kt`:
```kotlin
package com.rentzy.settings_impl.presentation

import com.rentzy.baseclass.domain.AppLanguage

data class SettingsState(
    val language: AppLanguage = AppLanguage.ID,
    val currencyCode: String = "IDR",
    val ownerName: String = "",
    val ownerPhone: String = "",
    val busy: Boolean = false,          // sample-data seed/clear in progress
    val profileSaved: Boolean = false,  // one-shot confirmation flag
)
```

- [ ] **Step 2: Write the failing test.**

`SettingsViewModelTest.kt`:
```kotlin
package com.rentzy.settings_impl.presentation

import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.baseclass.domain.AppLanguage
import com.rentzy.settings_impl.FakeAppSettings
import kotlinx.coroutines.Dispatchers
import kotlin.test.Test
import kotlin.test.assertEquals

class SettingsViewModelTest {
    private val dispatchers = object : CoroutineDispatchers {
        override val main = Dispatchers.Unconfined; override val io = Dispatchers.Unconfined
        override val default = Dispatchers.Unconfined; override val unconfined = Dispatchers.Unconfined
    }

    private fun vm(settings: FakeAppSettings = FakeAppSettings()) =
        SettingsViewModel(settings, dispatchers)

    @Test fun edits_and_saves_profile_to_settings() {
        val settings = FakeAppSettings()
        val vm = vm(settings)
        vm.onName("Hendra")
        vm.onPhone("0812")
        vm.saveProfile()
        assertEquals("Hendra", settings.ownerName.value)
        assertEquals("0812", settings.ownerPhone.value)
    }

    @Test fun selecting_language_and_currency_updates_settings() {
        val settings = FakeAppSettings(language = AppLanguage.ID)
        val vm = vm(settings)
        vm.selectLanguage(AppLanguage.EN)
        vm.selectCurrency("USD")
        assertEquals(AppLanguage.EN, settings.language.value)
        assertEquals("USD", settings.currencyCode.value)
    }
}
```
> Note: seed/clear (`SampleDataSeeder`) aren't unit-tested here — the seeder is a concrete DB collaborator; its buttons are covered by the manual smoke test in Task 14. The VM's actions simply delegate to it.

- [ ] **Step 3: Run it to verify it fails.**

Run: `./gradlew :features:settings:settings-impl:iosSimulatorArm64Test --tests "*SettingsViewModelTest*" -q`
Expected: FAIL — `SettingsViewModel` unresolved.

- [ ] **Step 4: Implement `SettingsViewModel`.**
```kotlin
package com.rentzy.settings_impl.presentation

import androidx.lifecycle.viewModelScope
import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.baseclass.domain.AppLanguage
import com.rentzy.baseclass.viewmodel.BaseViewModel
import com.rentzy.database.SampleDataSeeder
import com.rentzy.localstorage.AppSettings
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SettingsViewModel(
    private val settings: AppSettings,
    private val dispatchers: CoroutineDispatchers,
    private val seeder: SampleDataSeeder? = null,
) : BaseViewModel<SettingsState>(
    SettingsState(
        language = settings.language.value,
        currencyCode = settings.currencyCode.value,
        ownerName = settings.ownerName.value,
        ownerPhone = settings.ownerPhone.value,
    ),
) {
    fun onName(value: String) = setState { copy(ownerName = value, profileSaved = false) }
    fun onPhone(value: String) = setState { copy(ownerPhone = value, profileSaved = false) }

    fun saveProfile() {
        val s = currentState
        settings.setOwnerName(s.ownerName.trim())
        settings.setOwnerPhone(s.ownerPhone.trim())
        setState { copy(profileSaved = true) }
    }

    fun selectLanguage(language: AppLanguage) {
        settings.setLanguage(language)
        setState { copy(language = language) }
    }

    fun selectCurrency(code: String) {
        settings.setCurrencyCode(code)
        setState { copy(currencyCode = code) }
    }

    fun seedSampleData() = runSeeder { it.seed() }
    fun clearAllData() = runSeeder { it.clear() }

    private fun runSeeder(block: suspend (SampleDataSeeder) -> Unit) {
        val s = seeder ?: return
        if (currentState.busy) return
        viewModelScope.launch {
            setState { copy(busy = true) }
            withContext(dispatchers.io) { block(s) }
            setState { copy(busy = false) }
        }
    }
}
```
> `seeder` is nullable so unit tests construct the VM without a DB; Koin always injects the real one.

- [ ] **Step 5: Run the tests to verify they pass.**

Run: `./gradlew :features:settings:settings-impl:iosSimulatorArm64Test --tests "*SettingsViewModelTest*" -q`
Expected: PASS (2 tests).

- [ ] **Step 6: Register both ViewModels in `SettingsModule.kt`.** Update to:
```kotlin
package com.rentzy.settings_impl.di

import com.rentzy.settings_impl.domain.CreateFirstProperty
import com.rentzy.settings_impl.domain.DefaultCreateFirstProperty
import com.rentzy.settings_impl.presentation.OnboardingViewModel
import com.rentzy.settings_impl.presentation.SettingsViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val settingsModule: Module = module {
    single<CreateFirstProperty> { DefaultCreateFirstProperty(get()) }
    viewModel { OnboardingViewModel(get(), get(), get()) }
    viewModel { SettingsViewModel(get(), get(), get()) }
}
```
> `SettingsViewModel(get(), get(), get())` resolves `AppSettings`, `CoroutineDispatchers`, `SampleDataSeeder`. Confirm `SampleDataSeeder` and `CoroutineDispatchers` are bound in the graph (they are — `MoreScreen`/finance already inject them).

- [ ] **Step 7: Verify compile.**

Run: `./gradlew :features:settings:settings-impl:compileKotlinIosSimulatorArm64 -q`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 8: Commit.**
```bash
git add features/settings/settings-impl/src
git commit -m "feat(settings): SettingsViewModel + tests + Koin viewModels"
```

---

## Task 8: `OnboardingScreen` UI

**Files:**
- Create: `features/settings/.../presentation/OnboardingScreen.kt`

Single composable driven by `OnboardingViewModel`; renders step 0/1/2 with a 3-dot indicator. Reuses `RentzyButton`, `RentzyLabeledField`, `RentzyGradientHeader`, `RentzyMark`. On `state.finished` it invokes `onFinished()` once.

- [ ] **Step 1: Implement the screen.**
```kotlin
package com.rentzy.settings_impl.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rentzy.baseclass.domain.AppLanguage
import com.rentzy.design.component.RentzyButton
import com.rentzy.design.component.RentzyGradientHeader
import com.rentzy.design.component.RentzyLabeledField
import com.rentzy.design.component.RentzyMark
import com.rentzy.design.theme.RentzyTheme
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun OnboardingScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: OnboardingViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val strings = SettingsStrings(state.language)

    LaunchedEffect(state.finished) { if (state.finished) onFinished() }

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        when (state.step) {
            0 -> StepLanguage(state, strings, viewModel)
            1 -> StepProfile(state, strings, viewModel)
            else -> StepProperty(state, strings, viewModel)
        }
    }
}

@Composable
private fun Dots(active: Int) {
    val tokens = RentzyTheme.tokens
    Row(
        Modifier.fillMaxWidth().padding(vertical = 16.dp),
        horizontalArrangement = Arrangement.Center,
    ) {
        repeat(3) { i ->
            Box(
                Modifier
                    .padding(horizontal = 3.dp)
                    .height(7.dp)
                    .width(if (i == active) 22.dp else 7.dp)
                    .clip(tokens.pillShape)
                    .background(if (i == active) MaterialTheme.colorScheme.primary else tokens.hairline),
            )
        }
    }
}

@Composable
private fun StepLanguage(state: OnboardingState, s: SettingsStrings, vm: OnboardingViewModel) {
    RentzyGradientHeader {
        RentzyMark(Modifier.size(44.dp))
        Spacer(Modifier.height(16.dp))
        Text(s.welcomeTitle, style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(8.dp))
        Text(s.welcomeSubtitle, style = MaterialTheme.typography.bodyMedium, color = Color.White)
    }
    Column(Modifier.fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(s.languageLabel, style = MaterialTheme.typography.labelMedium, color = RentzyTheme.tokens.faintText, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            LangChip("🇬🇧 English", state.language == AppLanguage.EN, Modifier.weight(1f)) { vm.selectLanguage(AppLanguage.EN) }
            LangChip("🇮🇩 Indonesia", state.language == AppLanguage.ID, Modifier.weight(1f)) { vm.selectLanguage(AppLanguage.ID) }
        }
        Spacer(Modifier.height(4.dp))
        Text(s.currencyLabel, style = MaterialTheme.typography.labelMedium, color = RentzyTheme.tokens.faintText, fontWeight = FontWeight.Bold)
        CurrencyCard(s.currencyRupiah, state.currencyCode)
        Spacer(Modifier.height(8.dp))
        Dots(0)
        RentzyButton(text = s.next, onClick = { vm.next() })
    }
}

@Composable
private fun StepProfile(state: OnboardingState, s: SettingsStrings, vm: OnboardingViewModel) {
    StepScaffold(step = 2, s = s, onBack = { vm.back() }) {
        Text(s.nameTitle, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
        Text(s.nameSubtitle, style = MaterialTheme.typography.bodyMedium, color = RentzyTheme.tokens.mutedText)
        Spacer(Modifier.height(8.dp))
        RentzyLabeledField(s.fullNameLabel, state.ownerName, vm::onName, placeholder = s.fullNamePlaceholder)
        RentzyLabeledField(s.whatsappOptionalLabel, state.ownerPhone, vm::onPhone, placeholder = s.phonePlaceholder, keyboardType = KeyboardType.Phone)
        InfoNote(s.nameHint)
        Spacer(Modifier.height(4.dp))
        Dots(1)
        RentzyButton(text = s.next, onClick = { vm.next() }, enabled = state.canAdvanceFromProfile)
    }
}

@Composable
private fun StepProperty(state: OnboardingState, s: SettingsStrings, vm: OnboardingViewModel) {
    StepScaffold(step = 3, s = s, onBack = { vm.back() }) {
        Text(s.firstPropertyTitle, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
        Text(s.firstPropertySubtitle, style = MaterialTheme.typography.bodyMedium, color = RentzyTheme.tokens.mutedText)
        Spacer(Modifier.height(8.dp))
        RentzyLabeledField(s.propertyNameLabel, state.propertyName, vm::onPropertyName, placeholder = s.propertyNamePlaceholder)
        RentzyLabeledField(s.addressLabel, state.propertyAddress, vm::onPropertyAddress, placeholder = s.addressPlaceholder)
        Spacer(Modifier.height(4.dp))
        Dots(2)
        RentzyButton(text = s.finish, onClick = { vm.finish() }, enabled = state.canFinish)
    }
}

@Composable
private fun StepScaffold(step: Int, s: SettingsStrings, onBack: () -> Unit, content: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 52.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(s.back, color = RentzyTheme.tokens.mutedText, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable { onBack() })
        Text(s.stepOf(step), color = RentzyTheme.tokens.faintText, fontWeight = FontWeight.SemiBold)
    }
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) { content() }
}

@Composable
private fun LangChip(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val tokens = RentzyTheme.tokens
    Box(
        modifier
            .height(56.dp)
            .clip(tokens.tileShape)
            .background(if (selected) MaterialTheme.colorScheme.primaryContainer else tokens.surfaceElevated)
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Text(label, fontWeight = FontWeight.Bold, color = if (selected) MaterialTheme.colorScheme.primary else tokens.mutedText)
    }
}

@Composable
private fun CurrencyCard(name: String, code: String) {
    val tokens = RentzyTheme.tokens
    Row(
        Modifier.fillMaxWidth().clip(tokens.tileShape).background(tokens.surfaceElevated).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
            Text("Rp", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.ExtraBold)
        }
        Column(Modifier.weight(1f)) {
            Text(name, fontWeight = FontWeight.Bold)
            Text("$code · Rp 1.000.000", style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
        }
    }
}

@Composable
private fun InfoNote(text: String) {
    val tokens = RentzyTheme.tokens
    Box(Modifier.fillMaxWidth().clip(tokens.tileShape).background(MaterialTheme.colorScheme.primaryContainer).padding(14.dp)) {
        Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
    }
}
```
> If `org.koin.compose.viewmodel.koinViewModel` import differs in this codebase, match the exact import used by an existing screen (`FinanceScreen`/`BillsListScreen`).

- [ ] **Step 2: Verify compile.**

Run: `./gradlew :features:settings:settings-impl:compileKotlinIosSimulatorArm64 -q`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 3: Commit.**
```bash
git add features/settings/settings-impl/src/commonMain/kotlin/com/rentzy/settings_impl/presentation/OnboardingScreen.kt
git commit -m "feat(settings): OnboardingScreen (3-step first-run UI)"
```

---

## Task 9: `SplashScreen` UI

**Files:**
- Create: `features/settings/.../presentation/SplashScreen.kt`

Animated Compose splash. Whole screen is tap-to-skip; a `LaunchedEffect` auto-finishes after ~2.1s. Calls `onFinished()` exactly once.

- [ ] **Step 1: Implement the screen.**
```kotlin
package com.rentzy.settings_impl.presentation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rentzy.design.component.RentzyMark
import com.rentzy.design.theme.RentzyTheme

private const val SPLASH_MS = 2100

@Composable
fun SplashScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = SettingsStrings(com.rentzy.baseclass.domain.AppLanguage.ID)
    val markScale = remember { Animatable(0.45f) }
    val progress = remember { Animatable(0f) }
    val done = remember { mutableStateOf(false) }
    fun finishOnce() { if (!done.value) { done.value = true; onFinished() } }

    LaunchedEffect(Unit) {
        markScale.animateTo(1f, tween(700))
    }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(SPLASH_MS, easing = LinearEasing))
        finishOnce()
    }

    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier
            .fillMaxSize()
            .background(RentzyTheme.tokens.headerGradient)
            .clickable(interactionSource = interaction, indication = null) { finishOnce() },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Box(
                Modifier.size(132.dp).clip(RoundedCornerShape(36.dp)).background(Color.White.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                RentzyMark(Modifier.size(74.dp).scale(markScale.value))
            }
            Text("Rentzy", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 42.sp, modifier = Modifier.padding(top = 26.dp))
            Text(strings.tagline, color = Color.White.copy(alpha = 0.9f), fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 10.dp))
        }
        Column(
            Modifier.fillMaxSize().padding(bottom = 50.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Bottom,
        ) {
            Box(Modifier.width(132.dp).height(4.dp).clip(RoundedCornerShape(3.dp)).background(Color.White.copy(alpha = 0.28f))) {
                Box(Modifier.fillMaxWidth(progress.value).height(4.dp).clip(RoundedCornerShape(3.dp)).background(Color.White))
            }
            Text(
                strings.splashFooter,
                color = Color.White.copy(alpha = 0.75f),
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 20.dp).alpha(0.9f),
            )
        }
    }
}
```
> The splash uses ID strings unconditionally (it shows before any settings read); acceptable since the tagline/footer are brand copy. If you prefer the stored language, pass it in from the host via a parameter — optional, out of scope.
> `var done = remember { false }` guards double-finish; if the compiler flags reassigning a `remember` val, switch to `remember { mutableStateOf(false) }` with `.value`.

- [ ] **Step 2: Verify compile.**

Run: `./gradlew :features:settings:settings-impl:compileKotlinIosSimulatorArm64 -q`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 3: Commit.**
```bash
git add features/settings/settings-impl/src/commonMain/kotlin/com/rentzy/settings_impl/presentation/SplashScreen.kt
git commit -m "feat(settings): animated Compose SplashScreen"
```

---

## Task 10: `SettingsScreen` (Pengaturan) UI

**Files:**
- Create: `features/settings/.../presentation/SettingsScreen.kt`

Gradient header + PREFERENSI / DATA / PENGINGAT sections per spec §5.3. Language + currency open a simple selection dialog. Reminders + rental-types + tenants are disabled "Segera" placeholders.

- [ ] **Step 1: Implement the screen.**
```kotlin
package com.rentzy.settings_impl.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rentzy.baseclass.domain.AppLanguage
import com.rentzy.design.component.RentzyButton
import com.rentzy.design.component.RentzyGradientHeader
import com.rentzy.design.component.RentzyLabeledField
import com.rentzy.design.component.RentzySecondaryButton
import com.rentzy.design.theme.RentzyTheme
import org.koin.compose.viewmodel.koinViewModel

private val CURRENCIES = listOf("IDR", "USD", "EUR", "SGD", "MYR")

@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val s = SettingsStrings(state.language)
    var showLangPicker by remember { mutableStateOf(false) }
    var showCurrencyPicker by remember { mutableStateOf(false) }

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).verticalScroll(rememberScrollState())) {
        RentzyGradientHeader {
            Text(s.settingsTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = Color.White)
        }
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {

            // PREFERENSI
            Section(s.prefsSection) {
                NavRow(s.languageRow, if (state.language == AppLanguage.ID) "Indonesia" else "English") { showLangPicker = true }
                Divider()
                NavRow(s.currencyRow, state.currencyCode) { showCurrencyPicker = true }
            }

            // DATA (profile lives here per direction)
            Section(s.dataSection) {
                Column(Modifier.padding(4.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(s.profileTitle, fontWeight = FontWeight.Bold)
                    RentzyLabeledField(s.ownerNameLabel, state.ownerName, viewModel::onName, placeholder = s.ownerNamePlaceholder)
                    RentzyLabeledField(s.whatsappLabel, state.ownerPhone, viewModel::onPhone, placeholder = "0812 3456 7890", keyboardType = KeyboardType.Phone)
                    RentzySecondaryButton(text = s.saveProfile, onClick = viewModel::saveProfile)
                }
                Divider()
                DisabledRow(s.manageRentalTypes, s.comingSoon)
                Divider()
                DisabledRow(s.allTenants, s.comingSoon)
            }

            // PENGINGAT (disabled, marked coming-soon)
            Section(s.remindersSection) {
                Text(s.remindersComingSoon, style = MaterialTheme.typography.bodySmall, color = RentzyTheme.tokens.mutedText, modifier = Modifier.padding(4.dp))
                ReminderRow(s.billDueReminder, s.billDueDetail)
                ReminderRow(s.leaseEndReminder, s.leaseEndDetail)
            }

            // SAMPLE DATA (dev tools carried over from MoreScreen)
            Section(s.sampleDataSection) {
                Column(Modifier.padding(4.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    RentzyButton(text = s.fillSampleData, onClick = viewModel::seedSampleData, enabled = !state.busy)
                    RentzySecondaryButton(text = s.clearAllData, onClick = viewModel::clearAllData, enabled = !state.busy)
                }
            }

            Text(s.footer, style = MaterialTheme.typography.bodySmall, color = RentzyTheme.tokens.faintText, modifier = Modifier.fillMaxWidth().padding(top = 4.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }
    }

    if (showLangPicker) {
        PickerDialog(
            title = s.languageRow,
            options = listOf("English" to AppLanguage.EN, "Indonesia" to AppLanguage.ID),
            onDismiss = { showLangPicker = false },
            onPick = { viewModel.selectLanguage(it); showLangPicker = false },
        )
    }
    if (showCurrencyPicker) {
        PickerDialog(
            title = s.currencyRow,
            options = CURRENCIES.map { it to it },
            onDismiss = { showCurrencyPicker = false },
            onPick = { viewModel.selectCurrency(it); showCurrencyPicker = false },
        )
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = RentzyTheme.tokens.faintText)
        Column(
            Modifier.fillMaxWidth().clip(RentzyTheme.tokens.cardShape).background(RentzyTheme.tokens.surfaceElevated).padding(12.dp),
        ) { content() }
    }
}

@Composable
private fun NavRow(label: String, value: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { onClick() }.padding(vertical = 12.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        Text("$value ›", color = RentzyTheme.tokens.mutedText, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun DisabledRow(label: String, badge: String) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, fontWeight = FontWeight.Bold, color = RentzyTheme.tokens.mutedText, modifier = Modifier.weight(1f))
        Text(badge, style = MaterialTheme.typography.labelSmall, color = RentzyTheme.tokens.faintText)
    }
}

@Composable
private fun ReminderRow(title: String, detail: String) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Bold, color = RentzyTheme.tokens.mutedText)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = RentzyTheme.tokens.faintText)
        }
        // Static, disabled toggle affordance
        Box(Modifier.height(27.dp).clip(RentzyTheme.tokens.pillShape).background(RentzyTheme.tokens.hairline).padding(horizontal = 24.dp))
    }
}

@Composable
private fun Divider() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(RentzyTheme.tokens.hairline))
}

@Composable
private fun <T> PickerDialog(title: String, options: List<Pair<String, T>>, onDismiss: () -> Unit, onPick: (T) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("×") } },
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column {
                options.forEach { (label, value) ->
                    Text(
                        label,
                        modifier = Modifier.fillMaxWidth().clickable { onPick(value) }.padding(vertical = 14.dp),
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        },
    )
}
```
> If any `RentzyTheme.tokens` field name differs (e.g. `surfaceElevated`, `hairline`, `faintText`, `mutedText`, `cardShape`, `pillShape`), match the actual names in `RentzyTokens.kt` (already confirmed present).

- [ ] **Step 2: Verify compile.**

Run: `./gradlew :features:settings:settings-impl:compileKotlinIosSimulatorArm64 -q`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 3: Commit.**
```bash
git add features/settings/settings-impl/src/commonMain/kotlin/com/rentzy/settings_impl/presentation/SettingsScreen.kt
git commit -m "feat(settings): Pengaturan (Settings) screen"
```

---

## Task 11: Launch-flow gate in `RentzyApp` + delete `MoreScreen`

**Files:**
- Modify: `app/shared/src/commonMain/kotlin/com/rentzy/shared/ui/RentzyApp.kt`
- Delete: `app/shared/src/commonMain/kotlin/com/rentzy/shared/ui/MoreScreen.kt`

- [ ] **Step 1: Add splash + onboarding routes and swap `MoreScreen`→`SettingsScreen`.**

In `RentzyApp.kt`:
1. Replace the import `import com.rentzy.shared.ui.MoreScreen`-adjacent usage. Remove any `MoreScreen` reference. Add:
```kotlin
import com.rentzy.settings_impl.presentation.OnboardingScreen
import com.rentzy.settings_impl.presentation.SettingsScreen
import com.rentzy.settings_impl.presentation.SplashScreen
import com.rentzy.localstorage.SettingsStore
```
2. Change `startDestination`:
```kotlin
            startDestination = "splash",
```
3. Add these composable routes inside the `NavHost { }` (siblings of the existing tab routes). Splash reads onboarding state to decide the next screen:
```kotlin
            composable("splash") {
                SplashScreen(
                    onFinished = {
                        val next = if (settingsStore.onboardingCompleted.value) RentzyDestination.BERANDA.route else "onboarding"
                        navController.navigate(next) {
                            popUpTo("splash") { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                )
            }
            composable("onboarding") {
                OnboardingScreen(
                    onFinished = {
                        navController.navigate(RentzyDestination.BERANDA.route) {
                            popUpTo("splash") { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                )
            }
```
4. Replace the LAINNYA route body:
```kotlin
            composable(RentzyDestination.LAINNYA.route) {
                SettingsScreen()
            }
```
5. `RentzyRoot` already injects `settingsStore: SettingsStore = koinInject()` — reuse it for the splash gate (it's already a parameter). If not in scope where the routes are defined, it is (routes are inside `RentzyRoot`).

> The `strings` param passed to the old `MoreScreen(strings = strings)` is dropped — `SettingsScreen` builds its own `SettingsStrings` from the store.
> Splash/onboarding aren't in `RentzyDestination.topLevel`, so `showBottomBar` already returns false on them — no bottom bar. No change needed to that logic.

- [ ] **Step 2: Delete `MoreScreen.kt`.**
```bash
git rm app/shared/src/commonMain/kotlin/com/rentzy/shared/ui/MoreScreen.kt
```

- [ ] **Step 3: Check whether `ShellStrings` still needs the sample-data strings.** They moved to `SettingsStrings`. Leave `ShellStrings` as-is (its `sampleData*`/`more` getters are harmless if unused); do **not** remove tab labels. No change required.

- [ ] **Step 4: Verify both targets compile.**

Run: `./gradlew :app:shared:compileKotlinIosSimulatorArm64 :app:shared:compileDebugKotlinAndroid -q`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 5: Commit.**
```bash
git add app/shared/src/commonMain/kotlin/com/rentzy/shared/ui/RentzyApp.kt
git commit -m "feat(shell): splash→onboarding→app launch gate; use SettingsScreen for Lainnya"
```

---

## Task 12: Android launcher icon + native splash frame

**Files:**
- Modify: `app/androidApp/src/main/res/drawable/ic_launcher_background.xml`
- Create: `app/androidApp/src/main/res/drawable/ic_launcher_foreground.xml`
- Modify: `app/androidApp/src/main/res/mipmap-anydpi-v26/ic_launcher.xml`, `ic_launcher_round.xml`
- Replace: `app/androidApp/src/main/res/mipmap-*/ic_launcher*.png` (legacy densities)
- Create: `app/androidApp/src/main/res/values/colors.xml`, `values/themes.xml`
- Modify: `app/androidApp/src/main/AndroidManifest.xml`

- [ ] **Step 1: Download the icon PNGs from the Design project into the repo scratch, then place legacy launcher PNGs.**

Use the design MCP to fetch `assets/rentzy-icon-1024.png` (full composed icon) and `assets/rentzy-icon-512.png` / `192.png`. Then generate the five mipmap densities (48/72/96/144/192 px for m/h/xh/xxh/xxxhdpi) from the 1024 PNG (e.g. with `sips` on macOS):
```bash
# after saving rentzy-icon-1024.png to /tmp
for d in mdpi:48 hdpi:72 xhdpi:96 xxhdpi:144 xxxhdpi:192; do
  name=${d%:*}; px=${d#*:}
  sips -z $px $px /tmp/rentzy-icon-1024.png --out app/androidApp/src/main/res/mipmap-$name/ic_launcher.png
  cp app/androidApp/src/main/res/mipmap-$name/ic_launcher.png app/androidApp/src/main/res/mipmap-$name/ic_launcher_round.png
done
```

- [ ] **Step 2: Replace the adaptive background** `ic_launcher_background.xml` with a solid brand fill (drop the green grid):
```xml
<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp" android:height="108dp"
    android:viewportWidth="108" android:viewportHeight="108">
    <path android:fillColor="#FF2E6E" android:pathData="M0,0h108v108h-108z" />
</vector>
```

- [ ] **Step 3: Create the adaptive foreground** `ic_launcher_foreground.xml` — the white mark centered in the 108dp canvas safe zone (mark viewport 982.9×1000 scaled/translated to ~40dp box centered at 54,54). Use a group transform:
```xml
<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp" android:height="108dp"
    android:viewportWidth="982.9" android:viewportHeight="1000">
    <group android:scaleX="0.5" android:scaleY="0.5" android:pivotX="491.45" android:pivotY="500">
        <path
            android:fillColor="#FFFFFFFF"
            android:pathData="M463.3 10.4L470.0 14.7L581.4 169.5L571.6 166.5L473.7 106.5L466.3 105.3L466.3 584.5L361.7 648.7L361.1 255.8L356.8 255.8L249.7 321.9L235.0 328.6L233.8 151.2Z M498.2 157.9L550.8 187.3L860.5 374.5L861.7 581.4L466.3 830.5L465.1 990.2L276.0 990.2L274.2 987.8L275.4 738.1L688.5 480.4L683.6 474.9L496.9 362.9Z M325.6 309.7L330.5 311.5L331.1 321.3L330.5 668.3L243.6 723.4L243.6 989.0L11.6 990.2L9.8 987.1L11.0 955.9L101.6 955.3L101.6 446.8Z M708.7 714.8L716.0 720.9L880.0 954.1L881.9 955.9L971.8 955.9L973.1 988.4L971.2 990.2L687.3 990.2L684.8 987.8L560.0 809.1Z" />
    </group>
</vector>
```

- [ ] **Step 4: Point the adaptive icons at the new foreground.** `mipmap-anydpi-v26/ic_launcher.xml` and `ic_launcher_round.xml` should each be:
```xml
<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@drawable/ic_launcher_background" />
    <foreground android:drawable="@drawable/ic_launcher_foreground" />
</adaptive-icon>
```

- [ ] **Step 5: Add brand color + a splash theme** to remove the white pre-Compose flash (no new dependency — just a window background).

`values/colors.xml`:
```xml
<resources>
    <color name="rentzy_brand">#FF2E6E</color>
</resources>
```
`values/themes.xml`:
```xml
<resources>
    <style name="Theme.Rentzy" parent="@android:style/Theme.Material.Light.NoActionBar">
        <item name="android:windowBackground">@color/rentzy_brand</item>
    </style>
</resources>
```
In `AndroidManifest.xml`, change the application theme from `@android:style/Theme.Material.Light.NoActionBar` to `@style/Theme.Rentzy`.

- [ ] **Step 6: Build the Android app and verify resources link.**

Run: `./gradlew :app:androidApp:assembleDebug -q`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 7: Commit.**
```bash
git add app/androidApp/src/main/res app/androidApp/src/main/AndroidManifest.xml
git commit -m "feat(android): Rentzy launcher icon (adaptive + legacy) and brand splash theme"
```

---

## Task 13: iOS AppIcon + LaunchScreen background

**Files:**
- Replace: `app/iosApp/iosApp/Assets.xcassets/AppIcon.appiconset/app-icon-1024.png`
- Modify: iOS launch background (LaunchScreen storyboard or a launch color asset) — brand pink.

- [ ] **Step 1: Replace the 1024 app icon.** Save `assets/rentzy-icon-1024.png` from the Design project over `app/iosApp/iosApp/Assets.xcassets/AppIcon.appiconset/app-icon-1024.png` (keep the existing `Contents.json` — single 1024 universal entry). Verify it's exactly 1024×1024:
```bash
sips -g pixelWidth -g pixelHeight app/iosApp/iosApp/Assets.xcassets/AppIcon.appiconset/app-icon-1024.png
```
Expected: 1024 × 1024.

- [ ] **Step 2: Set the launch background to brand pink.** Inspect the existing launch config:
```bash
ls app/iosApp/iosApp | grep -i launch; grep -rn "UILaunchStoryboardName\|UILaunchScreen" app/iosApp/iosApp/Info.plist
```
If a `LaunchScreen.storyboard` exists, set its root view `backgroundColor` to `#FF2E6E`. If launch is configured via `UILaunchScreen` in `Info.plist`, add a `UIColorName` pointing at a new color asset `Assets.xcassets/LaunchBackground.colorset` (RGB 1.0, 0.18, 0.43). Match whichever mechanism the project already uses; do not add both.

- [ ] **Step 3: Verify (build only if an iOS toolchain is available locally).** Icon/asset changes don't affect Kotlin compilation; a full iOS app build happens in Xcode. Confirm the framework still builds:

Run: `./gradlew :app:shared:linkDebugFrameworkIosSimulatorArm64 -q`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 4: Commit.**
```bash
git add app/iosApp
git commit -m "feat(ios): Rentzy AppIcon and brand launch background"
```

---

## Task 14: Full verification

- [ ] **Step 1: Run the full settings-impl test suite.**

Run: `./gradlew :features:settings:settings-impl:iosSimulatorArm64Test -q`
Expected: PASS (6 tests: 4 onboarding, 2 settings).

- [ ] **Step 2: Compile both targets across the app.**

Run: `./gradlew :app:shared:compileKotlinIosSimulatorArm64 :app:androidApp:assembleDebug -q`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 3: Manual smoke test (Android emulator or device).** Launch the app fresh (uninstall first to reset `onboardingCompleted`), and verify:
  - Splash shows the animated Rentzy mark + progress, then advances automatically (and on tap).
  - First launch → Onboarding: pick language (UI relabels live), Lanjut → name (Lanjut disabled until filled) → property name → "Selesai & mulai".
  - Lands on Beranda; the created property appears under Properti.
  - Relaunch (data present) → Splash → Beranda directly (no onboarding).
  - Lainnya tab shows Pengaturan: change language/currency (persists), edit + save profile, reminders/rental-types/tenants show "Segera", sample-data buttons still work.
  - Launcher icon shows the Rentzy mark on pink.

- [ ] **Step 4: Final commit if any fixes were needed.**
```bash
git add -A
git commit -m "test(settings): verify first-run flow, settings, and icons end-to-end"
```

---

## Notes for the implementer

- **Both targets must compile** on every task — the `iosSimulatorArm64` + `androidDebug` compile commands are the gate.
- **Zero hardcoded user-facing strings** — everything routes through `SettingsStrings` (EN/ID). The only literals left are brand copy ("Rentzy", "Rp", currency codes).
- **Koin resolution**: `SettingsViewModel(get(), get(), get())` needs `AppSettings`, `CoroutineDispatchers`, `SampleDataSeeder` all bound (they are). If a `NoBeanDefFoundException` appears at runtime, confirm the missing binding rather than editing call sites.
- **`koinViewModel` import**: copy the exact import an existing screen uses if `org.koin.compose.viewmodel.koinViewModel` doesn't resolve.
- Design source of truth: the imported `Rentzy Prototype.dc.html` screens (`SPLASH`, `ONBOARDING`, `PROFIL`, `SETUP`, `LAINNYA`).
