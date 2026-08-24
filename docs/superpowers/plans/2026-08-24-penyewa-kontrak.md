# Penyewa & Kontrak (Tenants & Leases) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build the Penyewa (Tenants) + Kontrak (Leases) feature — tenants list/detail, tenant add/edit sheet, lease-creation form, and end-lease — completing the two currently-stubbed hooks (Settings "Semua penyewa", Unit-Detail "Akhiri sewa").

**Architecture:** New `features/tenants/tenants-impl` (impl-only) with `data → domain → presentation` layers over the existing shared `libraries/database` DAOs. Lease creation triggers bill generation through a new `BillRefresher` interface hosted in a new `features/bills/bills-api` module (no `-impl → -impl` dependency). End-lease is exposed to the Property feature's Unit-Detail screen through a `LeaseEnder` interface in `property-api`, implemented by `tenants-impl` and bound in Koin. Both Android + iOS targets compile.

**Tech Stack:** Kotlin Multiplatform, Compose Multiplatform, Room KMP, Koin, kotlinx-coroutines/Flow, kotlinx-datetime. Host tests on JVM with fake DAOs.

**Spec:** `docs/superpowers/specs/2026-08-24-tenants-leases-design.md`. **Design:** Claude Design `f72a1b61…` `Rentzy.dc.html` screens 08 (tenants list), 09 (tenant detail), 10 (lease form); `Rentzy Prototype.dc.html` for flows.

**Working branch:** `feat/penyewa-kontrak` (create at execution start off `main`; the spec commit is already in `main` history).

**Conventions to follow (verified against Bills & Property features):**
- Use cases extend `BaseUseCase<P,R>` / `NoParamUseCase<R>` (`com.rentzy.baseclass.usecase`), invoked via `operator invoke`.
- ViewModels extend `BaseViewModel<S>` (`com.rentzy.baseclass.viewmodel`), update via `setState { copy(...) }`, launch on `dispatchers.io`, wrap async in `runCatching`.
- Async lists use `Resource<T>` (`com.rentzy.baseclass.state`): `Uninitialized/Loading/Success/Empty/Error`.
- Screens: `@Composable fun XScreen(..., viewModel = koinViewModel(), settingsStore = koinInject())`, read `language`/`currencyCode` from `SettingsStore`, build `TenantsStrings(language)`, `state by viewModel.state.collectAsStateWithLifecycle()`.
- Currency: `formatCurrency(amount, currencyCode)` from `com.rentzy.ktutil.format`.
- WhatsApp: `WhatsAppLink.build(phone, message)` from `com.rentzy.ktutil.share`, opened via `LocalUriHandler`.
- Today: `Clock.System.todayIn(TimeZone.currentSystemDefault())`.
- Enums live in `com.rentzy.baseclass.domain` (`BillingPeriod`, `UnitStatus`, `LeaseStatus`, `BillStatus`).
- Zero hardcoded user-facing strings — every label via `TenantsStrings`, EN + ID.
- Fakes over mocks: implement the DAO interface, throw `notUsed()` for methods a test doesn't touch (see `bills-impl` `FakeDaos.kt`).

**Design tokens / colors (from screens 08–10, matching existing `UnitDetailScreen.billStatusColors`):**
- Paid/Lunas → `tokens.successContainer` / `tokens.success` (green)
- Late/Telat → `tokens.dangerContainer` / `tokens.danger` (red)
- Partial/Sebagian and Unpaid/Belum bayar → `Color(0xFFFEF3C7)` / `Color(0xFFB45309)` (amber)
- Accent (pink `+`, primary button) → `tokens.accent`; avatar tint → `tokens.accentContainer` / `tokens.accent`.

---

## File structure

**Create:**
- `features/bills/bills-api/build.gradle.kts`
- `features/bills/bills-api/src/commonMain/kotlin/com/rentzy/bills_api/model/BillsReadModels.kt` *(moved from bills-impl)*
- `features/bills/bills-api/src/commonMain/kotlin/com/rentzy/bills_api/BillRefresher.kt`
- `features/bills/bills-impl/src/commonMain/kotlin/com/rentzy/bills_impl/data/BillRefresherImpl.kt`
- `libraries/database/src/commonMain/kotlin/com/rentzy/database/dao/UnitOptionRow.kt`
- `libraries/database/src/commonMain/kotlin/com/rentzy/database/dao/TenantListRow.kt`
- `features/property/property-api/src/commonMain/kotlin/com/rentzy/property_api/model/LeaseEnder.kt`
- `features/tenants/tenants-impl/build.gradle.kts`
- `.../tenants_impl/data/TenantMapper.kt`
- `.../tenants_impl/data/TenantRepository.kt`
- `.../tenants_impl/data/LeaseRepository.kt`
- `.../tenants_impl/data/LeaseEnderImpl.kt`
- `.../tenants_impl/domain/TenantModels.kt` (domain models)
- `.../tenants_impl/domain/TenantUseCases.kt`
- `.../tenants_impl/domain/LeaseUseCases.kt`
- `.../tenants_impl/presentation/TenantsStrings.kt`
- `.../tenants_impl/presentation/TenantsListState.kt` / `TenantsListViewModel.kt` / `TenantsListScreen.kt`
- `.../tenants_impl/presentation/TenantDetailState.kt` / `TenantDetailViewModel.kt` / `TenantDetailScreen.kt`
- `.../tenants_impl/presentation/TenantFormState.kt` / `TenantFormViewModel.kt` / `TenantFormSheet.kt`
- `.../tenants_impl/presentation/LeaseFormState.kt` / `LeaseFormViewModel.kt` / `LeaseFormScreen.kt`
- `.../tenants_impl/di/TenantsModule.kt`
- `features/tenants/tenants-impl/src/commonTest/kotlin/com/rentzy/tenants_impl/...` (fakes + tests)

**Modify:**
- `settings.gradle.kts` (include `:features:bills:bills-api`, `:features:tenants:tenants-impl`)
- `features/bills/bills-impl/build.gradle.kts` (+`implementation(project(":features:bills:bills-api"))`)
- `features/bills/bills-impl/.../di/BillsModule.kt` (bind `BillRefresher`)
- `libraries/database/.../dao/UnitDao.kt` (+`observeVacantOptions`)
- `libraries/database/.../dao/TenantDao.kt` (+`observeTenantListRows`)
- `app/shared/build.gradle.kts` (+`implementation(project(":features:tenants:tenants-impl"))`)
- `app/shared/.../di/AppModules.kt` (+`tenantsModule`)
- `app/shared/.../ui/RentzyApp.kt` (routes: `tenants`, `tenantDetail/{id}`, `leaseForm?unitId=`; pass `onOpenTenants` to `SettingsScreen`; pass `onNewLease`/`onEndLease`/`onOpenTenant` to `UnitDetailScreen`)
- `features/settings/.../presentation/SettingsScreen.kt` (add `onOpenTenants` param; "Semua penyewa" `NavRow`)
- `features/property/.../presentation/UnitDetailScreen.kt` + `UnitDetailViewModel.kt` (enable end-lease/new-lease/tenant nav)

**No database schema change / no version bump** — `TenantEntity` and `LeaseEntity` already exist; this plan only adds `@Query` read methods and query-result POJOs.

---

## Task 1: Create `bills-api` module, host `BillRefresher`, keep bills green

**Files:**
- Create: `settings.gradle.kts` (modify — add include)
- Create: `features/bills/bills-api/build.gradle.kts`
- Move: `features/bills/bills-impl/src/commonMain/kotlin/com/rentzy/bills_api/model/BillsReadModels.kt` → `features/bills/bills-api/src/commonMain/kotlin/com/rentzy/bills_api/model/BillsReadModels.kt` (package stays `com.rentzy.bills_api.model`, so no import changes in bills-impl)
- Create: `features/bills/bills-api/src/commonMain/kotlin/com/rentzy/bills_api/BillRefresher.kt`
- Modify: `features/bills/bills-impl/build.gradle.kts`
- Create: `features/bills/bills-impl/src/commonMain/kotlin/com/rentzy/bills_impl/data/BillRefresherImpl.kt`
- Modify: `features/bills/bills-impl/src/commonMain/kotlin/com/rentzy/bills_impl/di/BillsModule.kt`

- [ ] **Step 1: Add the module to `settings.gradle.kts`.** Insert directly above the `bills-impl` include:

```kotlin
include(":features:bills:bills-api")
include(":features:bills:bills-impl")
```

- [ ] **Step 2: Create `features/bills/bills-api/build.gradle.kts`** (mirror `property-api`, namespace `com.rentzy.bills_api`):

```kotlin
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
}

kotlin {
    iosArm64()
    iosSimulatorArm64()

    android {
        namespace = "com.rentzy.bills_api"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()
        compilerOptions {
            jvmTarget = JvmTarget.JVM_11
        }
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":libraries:baseclass"))
            api(libs.kotlinx.datetime)
        }
    }
}
```

- [ ] **Step 3: Move `BillsReadModels.kt`** from `bills-impl` to the new module.

Run:
```bash
mkdir -p features/bills/bills-api/src/commonMain/kotlin/com/rentzy/bills_api/model
git mv features/bills/bills-impl/src/commonMain/kotlin/com/rentzy/bills_api/model/BillsReadModels.kt \
       features/bills/bills-api/src/commonMain/kotlin/com/rentzy/bills_api/model/BillsReadModels.kt
```
The file's `package com.rentzy.bills_api.model` is unchanged, so every `import com.rentzy.bills_api.model.*` in bills-impl still resolves — once bills-impl depends on bills-api (Step 5).

- [ ] **Step 4: Create `features/bills/bills-api/src/commonMain/kotlin/com/rentzy/bills_api/BillRefresher.kt`:**

```kotlin
package com.rentzy.bills_api

/**
 * Cross-feature contract: (idempotently) generate any missing recurring bills for active leases.
 * Implemented by the Bills feature and injected into other features (e.g. lease creation) so they
 * never depend on `bills-impl` directly.
 */
interface BillRefresher {
    suspend fun refresh()
}
```

- [ ] **Step 5: Make bills-impl depend on bills-api.** In `features/bills/bills-impl/build.gradle.kts`, inside `commonMain.dependencies`, add next to the other `project(...)` lines:

```kotlin
            implementation(project(":features:bills:bills-api"))
```

- [ ] **Step 6: Create `BillRefresherImpl`** in `features/bills/bills-impl/src/commonMain/kotlin/com/rentzy/bills_impl/data/BillRefresherImpl.kt`:

```kotlin
package com.rentzy.bills_impl.data

import com.rentzy.bills_api.BillRefresher
import com.rentzy.bills_impl.domain.RefreshBillsUseCase

/** Adapts the Bills feature's [RefreshBillsUseCase] to the cross-feature [BillRefresher] contract. */
class BillRefresherImpl(private val refreshBills: RefreshBillsUseCase) : BillRefresher {
    override suspend fun refresh() {
        refreshBills()
    }
}
```

- [ ] **Step 7: Bind it in Koin.** In `BillsModule.kt`, add the import and a binding inside `module { … }` (after `single { RefreshBillsUseCase(get()) }`):

```kotlin
import com.rentzy.bills_api.BillRefresher
import com.rentzy.bills_impl.data.BillRefresherImpl
```
```kotlin
    single<BillRefresher> { BillRefresherImpl(get()) }
```

- [ ] **Step 8: Verify bills still build & pass.**

Run: `./gradlew :features:bills:bills-api:compileKotlinIosSimulatorArm64 :features:bills:bills-impl:testAndroidHostTest`
Expected: BUILD SUCCESSFUL; existing bills tests still pass; no unresolved `com.rentzy.bills_api.model.*` imports.

- [ ] **Step 9: Commit.**

```bash
git add settings.gradle.kts features/bills
git commit -m "feat(bills): extract bills-api module + BillRefresher contract"
```

---

## Task 2: Add DAO read methods for the tenants list & vacant-unit picker

No schema change — only new `@Query` methods and their result POJOs.

**Files:**
- Create: `libraries/database/src/commonMain/kotlin/com/rentzy/database/dao/UnitOptionRow.kt`
- Create: `libraries/database/src/commonMain/kotlin/com/rentzy/database/dao/TenantListRow.kt`
- Modify: `libraries/database/src/commonMain/kotlin/com/rentzy/database/dao/UnitDao.kt`
- Modify: `libraries/database/src/commonMain/kotlin/com/rentzy/database/dao/TenantDao.kt`

- [ ] **Step 1: Create `UnitOptionRow.kt`** — a vacant unit as a pickable option, carrying the base rent/period so the lease form can prefill:

```kotlin
package com.rentzy.database.dao

import com.rentzy.baseclass.domain.BillingPeriod

/** A vacant unit as a pickable option for the lease form, with its property name and base terms. */
data class UnitOptionRow(
    val unitId: Long,
    val label: String,
    val propertyName: String,
    val baseRentAmount: Double,
    val billingPeriod: BillingPeriod,
)
```

- [ ] **Step 2: Create `TenantListRow.kt`** — one tenant row for screen 08, pre-joined to their active lease's unit + latest bill status (all nullable when the tenant has no active lease):

```kotlin
package com.rentzy.database.dao

import com.rentzy.baseclass.domain.BillStatus

/** A tenant row for the list (08): current unit/property + latest bill status of the active lease. */
data class TenantListRow(
    val tenantId: Long,
    val name: String,
    val phone: String,
    val unitLabel: String?,
    val propertyName: String?,
    val latestBillStatus: BillStatus?,
)
```

- [ ] **Step 3: Add `observeVacantOptions()` to `UnitDao.kt`** (import `Flow` already present). Add:

```kotlin
    @Query(
        """
        SELECT u.id AS unitId, u.label AS label, p.name AS propertyName,
               u.baseRentAmount AS baseRentAmount, u.billingPeriod AS billingPeriod
        FROM units u
        JOIN properties p ON u.propertyId = p.id
        WHERE u.status = 'VACANT'
        ORDER BY p.name COLLATE NOCASE ASC, u.label COLLATE NOCASE ASC
        """,
    )
    fun observeVacantOptions(): Flow<List<UnitOptionRow>>
```

- [ ] **Step 4: Add `observeTenantListRows(query)` to `TenantDao.kt`.** Add:

```kotlin
    @Query(
        """
        SELECT t.id AS tenantId, t.name AS name, t.phone AS phone,
               u.label AS unitLabel, p.name AS propertyName,
               (SELECT b.status FROM bills b WHERE b.leaseId = l.id
                ORDER BY b.periodStart DESC LIMIT 1) AS latestBillStatus
        FROM tenants t
        LEFT JOIN leases l ON l.tenantId = t.id AND l.status = 'ACTIVE'
        LEFT JOIN units u ON l.unitId = u.id
        LEFT JOIN properties p ON u.propertyId = p.id
        WHERE t.name LIKE '%' || :query || '%' OR t.phone LIKE '%' || :query || '%'
        ORDER BY t.name COLLATE NOCASE ASC
        """,
    )
    fun observeTenantListRows(query: String): Flow<List<TenantListRow>>
```

Note: `latestBillStatus` is `BillStatus?`; Room maps it through the existing `RentzyConverters`. Confirm `RentzyConverters` has a `BillStatus` converter (it must — `BillEntity.status` is `BillStatus`). No converter change needed.

- [ ] **Step 5: Verify the database module compiles (KSP generates the DAO impls).**

Run: `./gradlew :libraries:database:compileKotlinIosSimulatorArm64`
Expected: BUILD SUCCESSFUL (Room KSP accepts both queries).

- [ ] **Step 6: Commit.**

```bash
git add libraries/database
git commit -m "feat(db): tenant-list + vacant-unit-option DAO reads"
```

---

## Task 3: Scaffold `tenants-impl` module + `LeaseEnder` contract + strings

**Files:**
- Modify: `settings.gradle.kts`
- Create: `features/tenants/tenants-impl/build.gradle.kts`
- Create: `features/property/property-api/src/commonMain/kotlin/com/rentzy/property_api/model/LeaseEnder.kt`
- Create: `features/tenants/tenants-impl/src/commonMain/kotlin/com/rentzy/tenants_impl/presentation/TenantsStrings.kt`
- Create: `features/tenants/tenants-impl/src/commonMain/kotlin/com/rentzy/tenants_impl/di/TenantsModule.kt` (empty stub — filled in Task 6)

- [ ] **Step 1: Add the module to `settings.gradle.kts`** (after the property includes or at the end of the features block):

```kotlin
include(":features:tenants:tenants-impl")
```

- [ ] **Step 2: Create `features/tenants/tenants-impl/build.gradle.kts`** (mirror `bills-impl`, add `bills-api` + `property-api`):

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
        namespace = "com.rentzy.tenants_impl"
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
            implementation(project(":features:bills:bills-api"))
            implementation(project(":features:property:property-api"))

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

- [ ] **Step 3: Create the `LeaseEnder` contract in `property-api`** (the capability Unit-Detail needs from outside; implemented by tenants-impl, per the repo's "-api interface bound in Koin" rule):

```kotlin
package com.rentzy.property_api.model

/**
 * Cross-feature contract: end an active lease (mark it ENDED and free its unit).
 * Implemented by the Tenants/Leases feature and injected into the Property feature's
 * Unit-Detail screen so `property-impl` never depends on `tenants-impl`.
 */
interface LeaseEnder {
    suspend fun endLease(leaseId: Long)
}
```

- [ ] **Step 4: Create `TenantsStrings.kt`** (EN/ID, mirrors `BillsStrings`; includes a short-date + a payment-status label helper). Full file:

```kotlin
package com.rentzy.tenants_impl.presentation

import com.rentzy.baseclass.domain.AppLanguage
import com.rentzy.baseclass.domain.BillStatus
import com.rentzy.baseclass.domain.BillingPeriod
import kotlinx.datetime.LocalDate

/** In-code EN/ID strings + formatting for the Tenants & Leases feature (mirrors BillsStrings). */
class TenantsStrings(private val lang: AppLanguage) {

    // Tenants list (08)
    val title get() = t("Tenants", "Penyewa")
    val searchHint get() = t("Search name or number…", "Cari nama atau nomor…")
    val emptyTitle get() = t("No tenants yet", "Belum ada penyewa")
    val emptyBody get() = t("Create a lease to add your first tenant.", "Buat kontrak untuk menambah penyewa pertama.")
    val errorTitle get() = t("Couldn't load tenants", "Gagal memuat penyewa")
    val noActiveLease get() = t("No active lease", "Tidak ada sewa aktif")

    // Tenant detail (09)
    val chatWhatsApp get() = t("Chat via WhatsApp", "Chat via WhatsApp")
    val phoneLabel get() = t("Phone", "Telepon")
    val emergencyLabel get() = t("Emergency contact", "Kontak darurat")
    val idLabel get() = t("ID number", "No. KTP")
    val activeLeaseSection get() = t("ACTIVE LEASE", "SEWA AKTIF")
    val notesSection get() = t("NOTES", "CATATAN")
    val editTenant get() = t("Edit tenant", "Ubah penyewa")
    val now get() = t("now", "sekarang")

    // Tenant form sheet
    val addTenantTitle get() = t("New tenant", "Penyewa baru")
    val editTenantTitle get() = t("Edit tenant", "Ubah penyewa")
    val nameLabel get() = t("NAME", "NAMA")
    val phoneField get() = t("PHONE", "TELEPON")
    val emergencyField get() = t("EMERGENCY CONTACT", "KONTAK DARURAT")
    val idField get() = t("ID NUMBER", "NO. KTP")
    val notesField get() = t("NOTES", "CATATAN")
    val saveTenant get() = t("Save tenant", "Simpan penyewa")

    // Lease form (10)
    val newLeaseTitle get() = t("New lease", "Sewa baru")
    val fieldUnit get() = t("UNIT", "UNIT")
    val fieldTenant get() = t("TENANT", "PENYEWA")
    val selectUnit get() = t("Select a vacant unit", "Pilih unit kosong")
    val selectTenant get() = t("Pick or add a tenant", "Pilih atau tambah penyewa")
    val addNew get() = t("+ New", "+ Baru")
    val fieldRent get() = t("RENT AMOUNT", "NILAI SEWA")
    val fieldPeriod get() = t("PERIOD", "PERIODE")
    val fieldDueDay get() = t("DUE DAY", "HARI JATUH TEMPO")
    val fieldDeposit get() = t("DEPOSIT", "DEPOSIT")
    val fieldStart get() = t("START", "MULAI")
    val fieldEnd get() = t("END", "BERAKHIR")
    val optional get() = t("Optional", "Opsional")
    val leaseInfo get() = t(
        "Monthly bills are generated automatically per the period & due day.",
        "Tagihan bulanan akan dibuat otomatis sesuai periode & hari jatuh tempo.",
    )
    val createLease get() = t("Create lease", "Buat kontrak")
    fun dueDayValue(day: Int) = t("Day $day", "Tanggal $day")

    // End lease (Unit Detail confirm)
    val endLeaseTitle get() = t("End this lease?", "Akhiri sewa ini?")
    val endLeaseBody get() = t("The unit will become vacant.", "Unit akan menjadi kosong.")
    val endLeaseConfirm get() = t("End lease", "Akhiri sewa")
    val cancel get() = t("Cancel", "Batal")

    fun periodLabel(p: BillingPeriod): String = when (p) {
        BillingPeriod.MONTHLY -> t("Monthly", "Bulanan")
        BillingPeriod.YEARLY -> t("Yearly", "Tahunan")
        BillingPeriod.CUSTOM -> t("Custom", "Khusus")
    }

    fun rentSuffix(p: BillingPeriod): String = when (p) {
        BillingPeriod.MONTHLY -> t("/mo", "/bln")
        BillingPeriod.YEARLY -> t("/yr", "/thn")
        BillingPeriod.CUSTOM -> ""
    }

    /** Design status labels for the tenant-list dot (08). Null status → no lease. */
    fun paymentStatusLabel(status: BillStatus?): String? = when (status) {
        BillStatus.PAID -> t("Paid", "Lunas")
        BillStatus.LATE -> t("Late", "Telat")
        BillStatus.PARTIAL -> t("Partial", "Sebagian")
        BillStatus.UNPAID -> t("Unpaid", "Belum bayar")
        null -> null
    }

    private val monthsEn = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    private val monthsId = listOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des")

    /** e.g. "22 Feb 2026". */
    fun shortDate(date: LocalDate): String {
        val months = if (lang == AppLanguage.ID) monthsId else monthsEn
        return "${date.dayOfMonth} ${months[date.monthNumber - 1]} ${date.year}"
    }

    private fun t(en: String, id: String) = if (lang == AppLanguage.ID) id else en
}
```

- [ ] **Step 5: Create an empty Koin module stub** at `.../di/TenantsModule.kt` (filled in Task 6) so the module has a valid graph symbol referenced later:

```kotlin
package com.rentzy.tenants_impl.di

import org.koin.core.module.Module
import org.koin.dsl.module

val tenantsModule: Module = module {
    // populated in Task 6
}
```

- [ ] **Step 6: Verify the new module compiles.**

Run: `./gradlew :features:tenants:tenants-impl:compileKotlinIosSimulatorArm64 :features:property:property-api:compileKotlinIosSimulatorArm64`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 7: Commit.**

```bash
git add settings.gradle.kts features/tenants features/property/property-api
git commit -m "feat(tenants): scaffold tenants-impl module + LeaseEnder contract + strings"
```

---

## Task 4: Domain models + `TenantMapper` (pure) — TDD

**Files:**
- Create: `.../tenants_impl/domain/TenantModels.kt`
- Create: `.../tenants_impl/data/TenantMapper.kt`
- Test: `features/tenants/tenants-impl/src/commonTest/kotlin/com/rentzy/tenants_impl/data/TenantMapperTest.kt`

- [ ] **Step 1: Create the domain models** in `TenantModels.kt`:

```kotlin
package com.rentzy.tenants_impl.domain

import com.rentzy.baseclass.domain.BillStatus
import com.rentzy.baseclass.domain.BillingPeriod
import kotlinx.datetime.LocalDate

/** A tenant, as edited in the add/edit sheet. */
data class Tenant(
    val id: Long = 0,
    val name: String,
    val phone: String = "",
    val emergencyContact: String? = null,
    val idNumber: String? = null,
    val notes: String? = null,
)

/** One row on the tenants list (08). [unitLabel] null ⇒ no active lease. */
data class TenantListItem(
    val tenantId: Long,
    val name: String,
    val initials: String,
    val unitLabel: String?,
    val paymentStatus: BillStatus?,
)

/** The active lease shown on the tenant detail (09). */
data class ActiveLease(
    val leaseId: Long,
    val unitLabel: String,
    val rentAmount: Double,
    val billingPeriod: BillingPeriod,
    val startDate: LocalDate,
)

/** Everything the tenant-detail screen (09) shows. */
data class TenantDetail(
    val tenant: Tenant,
    val unitSubtitle: String?,
    val activeLease: ActiveLease?,
)

/** A vacant unit option for the lease form (10). */
data class UnitOption(
    val unitId: Long,
    val label: String,
    val baseRentAmount: Double,
    val billingPeriod: BillingPeriod,
)

/** A tenant option for the lease-form picker. */
data class TenantOption(val tenantId: Long, val name: String)

/** Input for creating a lease (10). */
data class NewLeaseInput(
    val unitId: Long,
    val tenantId: Long,
    val rentAmount: Double,
    val billingPeriod: BillingPeriod,
    val dueDayOfPeriod: Int,
    val depositAmount: Double,
    val startDate: LocalDate,
    val endDate: LocalDate?,
)
```

- [ ] **Step 2: Write the failing mapper test** in `TenantMapperTest.kt`:

```kotlin
package com.rentzy.tenants_impl.data

import com.rentzy.baseclass.domain.BillStatus
import com.rentzy.database.dao.TenantListRow
import com.rentzy.database.entity.TenantEntity
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TenantMapperTest {
    private val mapper = TenantMapper()

    @Test
    fun list_row_with_active_lease_maps_unit_and_status_and_initials() {
        val row = TenantListRow(
            tenantId = 3, name = "Siti Rahayu", phone = "0812",
            unitLabel = "Kamar A3", propertyName = "Kos Melati", latestBillStatus = BillStatus.UNPAID,
        )
        val item = mapper.toListItem(row)
        assertEquals(3, item.tenantId)
        assertEquals("Kamar A3 · Kos Melati", item.unitLabel)
        assertEquals(BillStatus.UNPAID, item.paymentStatus)
        assertEquals("SR", item.initials)
    }

    @Test
    fun list_row_without_lease_has_null_unit_and_status() {
        val row = TenantListRow(
            tenantId = 9, name = "Andi", phone = "", unitLabel = null, propertyName = null, latestBillStatus = null,
        )
        val item = mapper.toListItem(row)
        assertNull(item.unitLabel)
        assertNull(item.paymentStatus)
        assertEquals("A", item.initials)
    }

    @Test
    fun entity_maps_to_domain_and_back() {
        val entity = TenantEntity(id = 5, name = "Budi", phone = "0813", emergencyContact = "0811", idNumber = "327", notes = "x")
        val domain = mapper.toDomain(entity)
        assertEquals("Budi", domain.name)
        assertEquals(entity, mapper.toEntity(domain))
    }
}
```

- [ ] **Step 3: Run the test to verify it fails.**

Run: `./gradlew :features:tenants:tenants-impl:testAndroidHostTest --tests "*TenantMapperTest*"`
Expected: FAIL / compile error — `TenantMapper` unresolved.

- [ ] **Step 4: Create `TenantMapper.kt`:**

```kotlin
package com.rentzy.tenants_impl.data

import com.rentzy.database.dao.TenantListRow
import com.rentzy.database.entity.TenantEntity
import com.rentzy.tenants_impl.domain.Tenant
import com.rentzy.tenants_impl.domain.TenantListItem

/** Pure entity/row ↔ domain conversions for the Tenants feature. */
class TenantMapper {

    fun toListItem(row: TenantListRow): TenantListItem = TenantListItem(
        tenantId = row.tenantId,
        name = row.name,
        initials = initials(row.name),
        unitLabel = unitSubtitle(row.unitLabel, row.propertyName),
        paymentStatus = row.latestBillStatus,
    )

    fun toDomain(entity: TenantEntity): Tenant = Tenant(
        id = entity.id,
        name = entity.name,
        phone = entity.phone,
        emergencyContact = entity.emergencyContact,
        idNumber = entity.idNumber,
        notes = entity.notes,
    )

    fun toEntity(tenant: Tenant): TenantEntity = TenantEntity(
        id = tenant.id,
        name = tenant.name,
        phone = tenant.phone,
        emergencyContact = tenant.emergencyContact,
        idNumber = tenant.idNumber,
        notes = tenant.notes,
    )

    companion object {
        /** "Kamar A3" + "Kos Melati" → "Kamar A3 · Kos Melati"; null when there's no unit. */
        fun unitSubtitle(unitLabel: String?, propertyName: String?): String? {
            if (unitLabel == null) return null
            return listOfNotNull(unitLabel, propertyName).joinToString(" · ")
        }

        fun initials(name: String): String =
            name.trim().split(" ").filter { it.isNotBlank() }
                .take(2).joinToString("") { it.first().uppercase() }.ifEmpty { "?" }
    }
}
```

- [ ] **Step 5: Run the test to verify it passes.**

Run: `./gradlew :features:tenants:tenants-impl:testAndroidHostTest --tests "*TenantMapperTest*"`
Expected: PASS.

- [ ] **Step 6: Commit.**

```bash
git add features/tenants/tenants-impl
git commit -m "feat(tenants): domain models + TenantMapper (TDD)"
```

---

## Task 5: Test fakes for tenants-impl

**Files:**
- Create: `features/tenants/tenants-impl/src/commonTest/kotlin/com/rentzy/tenants_impl/data/FakeDaos.kt`

- [ ] **Step 1: Create the fakes.** Implement each DAO interface fully; unused methods throw `notUsed()`. (Check the current `TenantDao`/`LeaseDao`/`UnitDao` interfaces and implement every member — the set below matches the interfaces at plan time.)

```kotlin
package com.rentzy.tenants_impl.data

import com.rentzy.bills_api.BillRefresher
import com.rentzy.database.dao.LeaseDao
import com.rentzy.database.dao.LeaseOptionRow
import com.rentzy.database.dao.TenantDao
import com.rentzy.database.dao.TenantListRow
import com.rentzy.database.dao.UnitDao
import com.rentzy.database.dao.UnitOptionRow
import com.rentzy.database.entity.LeaseEntity
import com.rentzy.database.entity.TenantEntity
import com.rentzy.database.entity.UnitEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeTenantDao(
    initial: List<TenantEntity> = emptyList(),
    private val listRows: List<TenantListRow> = emptyList(),
) : TenantDao {
    val tenants = initial.associateBy { it.id }.toMutableMap()
    val upserts = mutableListOf<TenantEntity>()
    private val rowsFlow = MutableStateFlow(listRows)

    override suspend fun upsert(tenant: TenantEntity): Long {
        upserts += tenant
        val id = tenant.id.takeIf { it != 0L } ?: ((tenants.keys.maxOrNull() ?: 0L) + 1)
        tenants[id] = tenant.copy(id = id)
        return id
    }
    override suspend fun getById(id: Long): TenantEntity? = tenants[id]
    override fun observeTenantListRows(query: String): Flow<List<TenantListRow>> = rowsFlow

    override fun observeAll(): Flow<List<TenantEntity>> = MutableStateFlow(tenants.values.toList())
    override fun search(query: String): Flow<List<TenantEntity>> = notUsed()
    override suspend fun delete(tenant: TenantEntity) = notUsed()
    override suspend fun deleteAll() = notUsed()
}

class FakeLeaseDao(
    initial: List<LeaseEntity> = emptyList(),
) : LeaseDao {
    val leases = initial.associateBy { it.id }.toMutableMap()
    val upserts = mutableListOf<LeaseEntity>()
    private val byTenant = MutableStateFlow(initial)

    override suspend fun upsert(lease: LeaseEntity): Long {
        upserts += lease
        val id = lease.id.takeIf { it != 0L } ?: ((leases.keys.maxOrNull() ?: 0L) + 1)
        leases[id] = lease.copy(id = id)
        byTenant.value = leases.values.toList()
        return id
    }
    override suspend fun getById(id: Long): LeaseEntity? = leases[id]
    override fun observeByTenant(tenantId: Long): Flow<List<LeaseEntity>> =
        MutableStateFlow(leases.values.filter { it.tenantId == tenantId })

    override fun observeAll(): Flow<List<LeaseEntity>> = MutableStateFlow(leases.values.toList())
    override fun observeByUnit(unitId: Long): Flow<List<LeaseEntity>> =
        MutableStateFlow(leases.values.filter { it.unitId == unitId })
    override fun observeExpiringBefore(until: String): Flow<List<LeaseEntity>> = notUsed()
    override suspend fun activeLeases(): List<LeaseEntity> = leases.values.filter { it.status.name == "ACTIVE" }
    override fun observeActiveLeaseOptions(): Flow<List<LeaseOptionRow>> = notUsed()
    override suspend fun delete(lease: LeaseEntity) = notUsed()
    override suspend fun deleteAll() = notUsed()
}

class FakeUnitDao(
    initial: List<UnitEntity> = emptyList(),
    private val vacantOptions: List<UnitOptionRow> = emptyList(),
) : UnitDao {
    val units = initial.associateBy { it.id }.toMutableMap()
    val upserts = mutableListOf<UnitEntity>()
    private val vacantFlow = MutableStateFlow(vacantOptions)

    override suspend fun upsert(unit: UnitEntity): Long {
        upserts += unit
        val id = unit.id.takeIf { it != 0L } ?: ((units.keys.maxOrNull() ?: 0L) + 1)
        units[id] = unit.copy(id = id)
        return id
    }
    override suspend fun getById(id: Long): UnitEntity? = units[id]
    override fun observeVacantOptions(): Flow<List<UnitOptionRow>> = vacantFlow

    override fun observeAll(): Flow<List<UnitEntity>> = notUsed()
    override fun observeByProperty(propertyId: Long): Flow<List<UnitEntity>> = notUsed()
    override suspend fun count(): Int = notUsed()
    override suspend fun countOccupied(): Int = notUsed()
    override suspend fun delete(unit: UnitEntity) = notUsed()
    override suspend fun deleteAll() = notUsed()
}

/** Records whether a bill refresh was requested. */
class FakeBillRefresher : BillRefresher {
    var refreshCount = 0
        private set
    override suspend fun refresh() { refreshCount++ }
}

private fun notUsed(): Nothing = throw NotImplementedError("not used in this test")
```

- [ ] **Step 2: Verify the test source compiles** (no test yet references them; this just checks the fakes implement the interfaces).

Run: `./gradlew :features:tenants:tenants-impl:compileTestKotlinAndroid` (or `:compileTestKotlinIosSimulatorArm64`)
Expected: BUILD SUCCESSFUL. If it fails on a missing override, add the method the interface declares.

- [ ] **Step 3: Commit.**

```bash
git add features/tenants/tenants-impl/src/commonTest
git commit -m "test(tenants): DAO fakes + fake BillRefresher"
```

---

## Task 6: `TenantRepository` + `LeaseRepository` + `LeaseEnderImpl` + DI — TDD

**Files:**
- Create: `.../tenants_impl/data/TenantRepository.kt`
- Create: `.../tenants_impl/data/LeaseRepository.kt`
- Create: `.../tenants_impl/data/LeaseEnderImpl.kt`
- Create: `.../tenants_impl/domain/TenantUseCases.kt`
- Create: `.../tenants_impl/domain/LeaseUseCases.kt`
- Modify: `.../tenants_impl/di/TenantsModule.kt`
- Test: `.../commonTest/kotlin/com/rentzy/tenants_impl/data/TenantRepositoryTest.kt`
- Test: `.../commonTest/kotlin/com/rentzy/tenants_impl/data/LeaseRepositoryTest.kt`

- [ ] **Step 1: Write the failing repository tests.**

`TenantRepositoryTest.kt`:

```kotlin
package com.rentzy.tenants_impl.data

import com.rentzy.baseclass.domain.BillStatus
import com.rentzy.baseclass.domain.BillingPeriod
import com.rentzy.baseclass.domain.LeaseStatus
import com.rentzy.database.dao.TenantListRow
import com.rentzy.database.entity.LeaseEntity
import com.rentzy.database.entity.TenantEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TenantRepositoryTest {

    private fun repo(
        tenantDao: FakeTenantDao = FakeTenantDao(),
        leaseDao: FakeLeaseDao = FakeLeaseDao(),
    ) = TenantRepository(tenantDao, leaseDao, TenantMapper())

    @Test
    fun tenant_list_maps_rows() = runTest {
        val row = TenantListRow(1, "Siti Rahayu", "0812", "Kamar A3", "Kos Melati", BillStatus.LATE)
        val repo = repo(tenantDao = FakeTenantDao(listRows = listOf(row)))
        val item = repo.observeTenantList("").first().single()
        assertEquals("Kamar A3 · Kos Melati", item.unitLabel)
        assertEquals(BillStatus.LATE, item.paymentStatus)
    }

    @Test
    fun save_tenant_upserts_and_returns_id() = runTest {
        val dao = FakeTenantDao()
        val repo = repo(tenantDao = dao)
        val id = repo.saveTenant(com.rentzy.tenants_impl.domain.Tenant(name = "Budi", phone = "0813"))
        assertEquals("Budi", dao.upserts.single().name)
        assertEquals(dao.tenants.keys.single(), id)
    }

    @Test
    fun tenant_detail_includes_active_lease() = runTest {
        val tenant = TenantEntity(id = 1, name = "Siti", phone = "0812")
        val lease = LeaseEntity(
            id = 7, unitId = 4, tenantId = 1, startDate = LocalDate(2026, 2, 22),
            rentAmount = 850_000.0, billingPeriod = BillingPeriod.MONTHLY, status = LeaseStatus.ACTIVE,
        )
        val repo = repo(FakeTenantDao(initial = listOf(tenant)), FakeLeaseDao(initial = listOf(lease)))
        val detail = repo.getTenantDetail(1)!!
        assertEquals("Siti", detail.tenant.name)
        assertEquals(7, detail.activeLease!!.leaseId)
        assertEquals(850_000.0, detail.activeLease!!.rentAmount)
    }

    @Test
    fun tenant_detail_null_when_missing() = runTest {
        assertNull(repo().getTenantDetail(99))
    }
}
```

`LeaseRepositoryTest.kt`:

```kotlin
package com.rentzy.tenants_impl.data

import com.rentzy.baseclass.domain.BillingPeriod
import com.rentzy.baseclass.domain.LeaseStatus
import com.rentzy.baseclass.domain.UnitStatus
import com.rentzy.database.entity.LeaseEntity
import com.rentzy.database.entity.UnitEntity
import com.rentzy.tenants_impl.domain.NewLeaseInput
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class LeaseRepositoryTest {

    private fun vacantUnit(id: Long) = UnitEntity(
        id = id, propertyId = 1, label = "A2", rentalTypeId = null,
        baseRentAmount = 850_000.0, billingPeriod = BillingPeriod.MONTHLY, status = UnitStatus.VACANT,
    )

    private fun repo(
        leaseDao: FakeLeaseDao = FakeLeaseDao(),
        unitDao: FakeUnitDao = FakeUnitDao(),
        refresher: FakeBillRefresher = FakeBillRefresher(),
    ) = LeaseRepository(leaseDao, unitDao, refresher)

    @Test
    fun create_lease_inserts_active_lease_occupies_unit_and_refreshes() = runTest {
        val leaseDao = FakeLeaseDao()
        val unitDao = FakeUnitDao(initial = listOf(vacantUnit(4)))
        val refresher = FakeBillRefresher()
        val repo = repo(leaseDao, unitDao, refresher)

        repo.createLease(
            NewLeaseInput(
                unitId = 4, tenantId = 1, rentAmount = 850_000.0, billingPeriod = BillingPeriod.MONTHLY,
                dueDayOfPeriod = 5, depositAmount = 850_000.0, startDate = LocalDate(2026, 9, 1), endDate = null,
            ),
        )

        val lease = leaseDao.leases.values.single()
        assertEquals(LeaseStatus.ACTIVE, lease.status)
        assertEquals(4, lease.unitId)
        assertEquals(UnitStatus.OCCUPIED, unitDao.units[4]!!.status)
        assertEquals(1, refresher.refreshCount)
    }

    @Test
    fun end_lease_marks_ended_and_frees_unit() = runTest {
        val lease = LeaseEntity(
            id = 7, unitId = 4, tenantId = 1, startDate = LocalDate(2026, 2, 22),
            rentAmount = 850_000.0, billingPeriod = BillingPeriod.MONTHLY, status = LeaseStatus.ACTIVE,
        )
        val leaseDao = FakeLeaseDao(initial = listOf(lease))
        val unitDao = FakeUnitDao(
            initial = listOf(vacantUnit(4).copy(status = UnitStatus.OCCUPIED)),
        )
        val repo = repo(leaseDao, unitDao)

        repo.endLease(7)

        assertEquals(LeaseStatus.ENDED, leaseDao.leases[7]!!.status)
        assertEquals(UnitStatus.VACANT, unitDao.units[4]!!.status)
    }
}
```

Note: confirm the `UnitEntity` constructor argument names (`rentalTypeId` may be non-null or named differently). Open `libraries/database/.../entity/UnitEntity.kt` and match its exact fields when writing `vacantUnit`.

- [ ] **Step 2: Run the tests to verify they fail.**

Run: `./gradlew :features:tenants:tenants-impl:testAndroidHostTest --tests "*RepositoryTest*"`
Expected: FAIL — `TenantRepository`/`LeaseRepository` unresolved.

- [ ] **Step 3: Create `TenantRepository.kt`:**

```kotlin
package com.rentzy.tenants_impl.data

import com.rentzy.baseclass.domain.LeaseStatus
import com.rentzy.database.dao.LeaseDao
import com.rentzy.database.dao.TenantDao
import com.rentzy.tenants_impl.domain.ActiveLease
import com.rentzy.tenants_impl.domain.Tenant
import com.rentzy.tenants_impl.domain.TenantDetail
import com.rentzy.tenants_impl.domain.TenantListItem
import com.rentzy.tenants_impl.domain.TenantOption
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class TenantRepository(
    private val tenantDao: TenantDao,
    private val leaseDao: LeaseDao,
    private val mapper: TenantMapper,
) {
    fun observeTenantList(query: String): Flow<List<TenantListItem>> =
        tenantDao.observeTenantListRows(query).map { rows -> rows.map(mapper::toListItem) }

    fun observeTenantOptions(): Flow<List<TenantOption>> =
        tenantDao.observeAll().map { list -> list.map { TenantOption(it.id, it.name) } }

    suspend fun getTenant(id: Long): Tenant? = tenantDao.getById(id)?.let(mapper::toDomain)

    suspend fun saveTenant(tenant: Tenant): Long = tenantDao.upsert(mapper.toEntity(tenant))

    suspend fun getTenantDetail(id: Long): TenantDetail? {
        val entity = tenantDao.getById(id) ?: return null
        val tenant = mapper.toDomain(entity)
        val active = leaseDao.observeByTenant(id).first().firstOrNull { it.status == LeaseStatus.ACTIVE }
        val activeLease = active?.let {
            ActiveLease(
                leaseId = it.id,
                unitLabel = "", // filled by the ViewModel/screen if a unit label is needed; see note
                rentAmount = it.rentAmount,
                billingPeriod = it.billingPeriod,
                startDate = it.startDate,
            )
        }
        return TenantDetail(
            tenant = tenant,
            unitSubtitle = null,
            activeLease = activeLease,
        )
    }
}
```

Note on unit labels in the detail: the `ActiveLease.unitLabel` and `TenantDetail.unitSubtitle` need the unit's label + property name. To keep `TenantRepository` free of `UnitDao`/`PropertyDao` fan-out, resolve them via a dedicated DAO read instead. Add to this task: a `TenantDao` co-located read is overkill; instead inject `UnitDao` + `PropertyDao` is also overkill. **Chosen:** reuse the tenant-list row join — add a `getTenantDetailRow(id)` `@Query` to `TenantDao` returning a `TenantListRow` for a single tenant, and use its `unitLabel`/`propertyName` for both `unitSubtitle` and `ActiveLease.unitLabel`. Update `getTenantDetail` to read that row. (Add the query in Step 3a below.)

- [ ] **Step 3a: Add the single-tenant detail-row query** to `TenantDao.kt` (reuses the same join as the list, filtered by id):

```kotlin
    @Query(
        """
        SELECT t.id AS tenantId, t.name AS name, t.phone AS phone,
               u.label AS unitLabel, p.name AS propertyName,
               (SELECT b.status FROM bills b WHERE b.leaseId = l.id
                ORDER BY b.periodStart DESC LIMIT 1) AS latestBillStatus
        FROM tenants t
        LEFT JOIN leases l ON l.tenantId = t.id AND l.status = 'ACTIVE'
        LEFT JOIN units u ON l.unitId = u.id
        LEFT JOIN properties p ON u.propertyId = p.id
        WHERE t.id = :id
        """,
    )
    suspend fun getTenantDetailRow(id: Long): com.rentzy.database.dao.TenantListRow?
```

Then finalize `getTenantDetail` to use it:

```kotlin
    suspend fun getTenantDetail(id: Long): TenantDetail? {
        val entity = tenantDao.getById(id) ?: return null
        val tenant = mapper.toDomain(entity)
        val row = tenantDao.getTenantDetailRow(id)
        val subtitle = TenantMapper.unitSubtitle(row?.unitLabel, row?.propertyName)
        val active = leaseDao.observeByTenant(id).first().firstOrNull { it.status == LeaseStatus.ACTIVE }
        val activeLease = active?.let {
            ActiveLease(
                leaseId = it.id,
                unitLabel = subtitle ?: "",
                rentAmount = it.rentAmount,
                billingPeriod = it.billingPeriod,
                startDate = it.startDate,
            )
        }
        return TenantDetail(tenant = tenant, unitSubtitle = subtitle, activeLease = activeLease)
    }
```

Add `getTenantDetailRow` to `FakeTenantDao` (returns the first `listRows` entry, or a row derived from `tenants[id]`):

```kotlin
    override suspend fun getTenantDetailRow(id: Long): TenantListRow? =
        listRows.firstOrNull { it.tenantId == id }
            ?: tenants[id]?.let { TenantListRow(it.id, it.name, it.phone, null, null, null) }
```

Update `TenantRepositoryTest.tenant_detail_includes_active_lease` to seed a matching `listRows` entry if it asserts on `unitSubtitle` (it currently doesn't, so the fallback row is fine).

- [ ] **Step 4: Create `LeaseRepository.kt`:**

```kotlin
package com.rentzy.tenants_impl.data

import com.rentzy.baseclass.domain.LeaseStatus
import com.rentzy.baseclass.domain.UnitStatus
import com.rentzy.bills_api.BillRefresher
import com.rentzy.database.dao.LeaseDao
import com.rentzy.database.dao.UnitDao
import com.rentzy.database.entity.LeaseEntity
import com.rentzy.tenants_impl.domain.NewLeaseInput
import com.rentzy.tenants_impl.domain.UnitOption
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class LeaseRepository(
    private val leaseDao: LeaseDao,
    private val unitDao: UnitDao,
    private val billRefresher: BillRefresher,
) {
    fun observeVacantUnits(): Flow<List<UnitOption>> =
        unitDao.observeVacantOptions().map { rows ->
            rows.map { UnitOption(it.unitId, "${it.label} · ${it.propertyName}", it.baseRentAmount, it.billingPeriod) }
        }

    suspend fun createLease(input: NewLeaseInput): Long {
        val id = leaseDao.upsert(
            LeaseEntity(
                unitId = input.unitId,
                tenantId = input.tenantId,
                startDate = input.startDate,
                endDate = input.endDate,
                rentAmount = input.rentAmount,
                billingPeriod = input.billingPeriod,
                dueDayOfPeriod = input.dueDayOfPeriod,
                depositAmount = input.depositAmount,
                status = LeaseStatus.ACTIVE,
            ),
        )
        unitDao.getById(input.unitId)?.let { unit ->
            if (unit.status != UnitStatus.OCCUPIED) unitDao.upsert(unit.copy(status = UnitStatus.OCCUPIED))
        }
        billRefresher.refresh()
        return id
    }

    suspend fun endLease(leaseId: Long) {
        val lease = leaseDao.getById(leaseId) ?: return
        leaseDao.upsert(lease.copy(status = LeaseStatus.ENDED))
        unitDao.getById(lease.unitId)?.let { unit ->
            if (unit.status != UnitStatus.VACANT) unitDao.upsert(unit.copy(status = UnitStatus.VACANT))
        }
    }
}
```

- [ ] **Step 5: Create `LeaseEnderImpl.kt`** (binds the `property-api` contract to `LeaseRepository`):

```kotlin
package com.rentzy.tenants_impl.data

import com.rentzy.property_api.model.LeaseEnder

class LeaseEnderImpl(private val leaseRepository: LeaseRepository) : LeaseEnder {
    override suspend fun endLease(leaseId: Long) = leaseRepository.endLease(leaseId)
}
```

- [ ] **Step 6: Create use cases** (`TenantUseCases.kt` + `LeaseUseCases.kt`):

`TenantUseCases.kt`:
```kotlin
package com.rentzy.tenants_impl.domain

import com.rentzy.baseclass.usecase.BaseUseCase
import com.rentzy.baseclass.usecase.NoParamUseCase
import com.rentzy.tenants_impl.data.TenantRepository
import kotlinx.coroutines.flow.Flow

class ObserveTenantListUseCase(private val repository: TenantRepository) :
    BaseUseCase<String, Flow<List<TenantListItem>>>() {
    override suspend fun execute(params: String): Flow<List<TenantListItem>> =
        repository.observeTenantList(params)
}

class ObserveTenantOptionsUseCase(private val repository: TenantRepository) :
    NoParamUseCase<Flow<List<TenantOption>>>() {
    override suspend fun execute(): Flow<List<TenantOption>> = repository.observeTenantOptions()
}

class GetTenantDetailUseCase(private val repository: TenantRepository) :
    BaseUseCase<Long, TenantDetail?>() {
    override suspend fun execute(params: Long): TenantDetail? = repository.getTenantDetail(params)
}

class GetTenantUseCase(private val repository: TenantRepository) :
    BaseUseCase<Long, Tenant?>() {
    override suspend fun execute(params: Long): Tenant? = repository.getTenant(params)
}

class SaveTenantUseCase(private val repository: TenantRepository) :
    BaseUseCase<Tenant, Long>() {
    override suspend fun execute(params: Tenant): Long = repository.saveTenant(params)
}
```

`LeaseUseCases.kt`:
```kotlin
package com.rentzy.tenants_impl.domain

import com.rentzy.baseclass.usecase.BaseUseCase
import com.rentzy.baseclass.usecase.NoParamUseCase
import com.rentzy.tenants_impl.data.LeaseRepository
import kotlinx.coroutines.flow.Flow

class ObserveVacantUnitsUseCase(private val repository: LeaseRepository) :
    NoParamUseCase<Flow<List<UnitOption>>>() {
    override suspend fun execute(): Flow<List<UnitOption>> = repository.observeVacantUnits()
}

class CreateLeaseUseCase(private val repository: LeaseRepository) :
    BaseUseCase<NewLeaseInput, Long>() {
    override suspend fun execute(params: NewLeaseInput): Long = repository.createLease(params)
}
```

- [ ] **Step 7: Fill in `TenantsModule.kt`:**

```kotlin
package com.rentzy.tenants_impl.di

import com.rentzy.property_api.model.LeaseEnder
import com.rentzy.tenants_impl.data.LeaseEnderImpl
import com.rentzy.tenants_impl.data.LeaseRepository
import com.rentzy.tenants_impl.data.TenantMapper
import com.rentzy.tenants_impl.data.TenantRepository
import com.rentzy.tenants_impl.domain.CreateLeaseUseCase
import com.rentzy.tenants_impl.domain.GetTenantDetailUseCase
import com.rentzy.tenants_impl.domain.GetTenantUseCase
import com.rentzy.tenants_impl.domain.ObserveTenantListUseCase
import com.rentzy.tenants_impl.domain.ObserveTenantOptionsUseCase
import com.rentzy.tenants_impl.domain.ObserveVacantUnitsUseCase
import com.rentzy.tenants_impl.domain.SaveTenantUseCase
import com.rentzy.tenants_impl.presentation.LeaseFormViewModel
import com.rentzy.tenants_impl.presentation.TenantDetailViewModel
import com.rentzy.tenants_impl.presentation.TenantFormViewModel
import com.rentzy.tenants_impl.presentation.TenantsListViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val tenantsModule: Module = module {
    single { TenantMapper() }
    single { TenantRepository(get(), get(), get()) }
    single { LeaseRepository(get(), get(), get()) }
    single<LeaseEnder> { LeaseEnderImpl(get()) }

    single { ObserveTenantListUseCase(get()) }
    single { ObserveTenantOptionsUseCase(get()) }
    single { GetTenantDetailUseCase(get()) }
    single { GetTenantUseCase(get()) }
    single { SaveTenantUseCase(get()) }
    single { ObserveVacantUnitsUseCase(get()) }
    single { CreateLeaseUseCase(get()) }

    viewModelOf(::TenantsListViewModel)
    viewModel { (tenantId: Long) -> TenantDetailViewModel(get(), get(), tenantId) }
    viewModel { (tenantId: Long) -> TenantFormViewModel(get(), get(), get(), tenantId) }
    viewModel { (unitId: Long) -> LeaseFormViewModel(get(), get(), get(), get(), unitId) }
}
```

(The ViewModel constructors referenced here are created in Tasks 7–8; this module won't compile until those exist. Keep the `viewModel { … }` lines commented until Task 8, then uncomment. If you prefer a compiling checkpoint now, comment out the four ViewModel bindings and their imports.)

- [ ] **Step 8: Run the repository tests to verify they pass** (comment out the ViewModel bindings/imports in `TenantsModule` for this checkpoint):

Run: `./gradlew :features:tenants:tenants-impl:testAndroidHostTest --tests "*RepositoryTest*"`
Expected: PASS.

- [ ] **Step 9: Commit.**

```bash
git add features/tenants/tenants-impl libraries/database
git commit -m "feat(tenants): tenant + lease repositories, use cases, DI (TDD)"
```

---

## Task 7: ViewModels + States — TDD

**Files:**
- Create: `.../presentation/TenantsListState.kt` / `TenantsListViewModel.kt`
- Create: `.../presentation/TenantDetailState.kt` / `TenantDetailViewModel.kt`
- Create: `.../presentation/TenantFormState.kt` / `TenantFormViewModel.kt`
- Create: `.../presentation/LeaseFormState.kt` / `LeaseFormViewModel.kt`
- Test: `.../commonTest/.../presentation/TenantsListViewModelTest.kt`, `TenantDetailViewModelTest.kt`, `TenantFormViewModelTest.kt`, `LeaseFormViewModelTest.kt`

- [ ] **Step 1: Create the four State classes.**

`TenantsListState.kt`:
```kotlin
package com.rentzy.tenants_impl.presentation

import com.rentzy.baseclass.state.Resource
import com.rentzy.tenants_impl.domain.TenantListItem

data class TenantsListState(
    val query: String = "",
    val items: Resource<List<TenantListItem>> = Resource.Uninitialized,
)
```

`TenantDetailState.kt`:
```kotlin
package com.rentzy.tenants_impl.presentation

import com.rentzy.baseclass.state.Resource
import com.rentzy.tenants_impl.domain.TenantDetail

data class TenantDetailState(
    val detail: Resource<TenantDetail> = Resource.Uninitialized,
)
```

`TenantFormState.kt`:
```kotlin
package com.rentzy.tenants_impl.presentation

data class TenantFormState(
    val name: String = "",
    val phone: String = "",
    val emergencyContact: String = "",
    val idNumber: String = "",
    val notes: String = "",
    val isSaving: Boolean = false,
    val savedTenantId: Long? = null,
) {
    val canSave: Boolean get() = name.isNotBlank() && !isSaving
}
```

`LeaseFormState.kt`:
```kotlin
package com.rentzy.tenants_impl.presentation

import com.rentzy.baseclass.domain.BillingPeriod
import com.rentzy.tenants_impl.domain.TenantOption
import com.rentzy.tenants_impl.domain.UnitOption
import kotlinx.datetime.LocalDate

data class LeaseFormState(
    val unitOptions: List<UnitOption> = emptyList(),
    val tenantOptions: List<TenantOption> = emptyList(),
    val unitId: Long? = null,
    val tenantId: Long? = null,
    val rentText: String = "",
    val period: BillingPeriod = BillingPeriod.MONTHLY,
    val dueDay: Int = 1,
    val depositText: String = "",
    val startDate: LocalDate? = null,
    val endDate: LocalDate? = null,
    val isSaving: Boolean = false,
    val saved: Boolean = false,
) {
    val rentAmount: Double get() = rentText.toDoubleOrNull() ?: 0.0
    val depositAmount: Double get() = depositText.toDoubleOrNull() ?: 0.0
    val canSave: Boolean
        get() = unitId != null && tenantId != null && rentAmount > 0.0 && startDate != null && !isSaving
}
```

- [ ] **Step 2: Write the failing ViewModel tests.**

`TenantsListViewModelTest.kt`:
```kotlin
package com.rentzy.tenants_impl.presentation

import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.baseclass.domain.BillStatus
import com.rentzy.baseclass.state.Resource
import com.rentzy.database.dao.TenantListRow
import com.rentzy.tenants_impl.data.FakeTenantDao
import com.rentzy.tenants_impl.data.TenantMapper
import com.rentzy.tenants_impl.data.TenantRepository
import com.rentzy.tenants_impl.domain.ObserveTenantListUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TenantsListViewModelTest {
    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = object : CoroutineDispatchers {
        override val main = testDispatcher
        override val io = testDispatcher
        override val default = testDispatcher
        override val unconfined = testDispatcher
    }

    @BeforeTest fun setup() = Dispatchers.setMain(testDispatcher)
    @AfterTest fun teardown() = Dispatchers.resetMain()

    private fun vm(rows: List<TenantListRow>): TenantsListViewModel {
        val repo = TenantRepository(FakeTenantDao(listRows = rows), com.rentzy.tenants_impl.data.FakeLeaseDao(), TenantMapper())
        return TenantsListViewModel(dispatchers, ObserveTenantListUseCase(repo))
    }

    @Test
    fun emits_success_when_tenants_present() = runTest {
        val vm = vm(listOf(TenantListRow(1, "Siti", "0812", "A3", "Kos Melati", BillStatus.PAID)))
        advanceUntilIdle()
        val items = vm.state.value.items
        assertTrue(items is Resource.Success)
        assertEquals(1, (items as Resource.Success).data.size)
    }

    @Test
    fun emits_empty_when_no_tenants() = runTest {
        val vm = vm(emptyList())
        advanceUntilIdle()
        assertEquals(Resource.Empty, vm.state.value.items)
    }
}
```

(`Dispatchers.setMain`/`resetMain` come from `kotlinx-coroutines-test`, already a test dep.)

`TenantFormViewModelTest.kt`:
```kotlin
package com.rentzy.tenants_impl.presentation

import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.tenants_impl.data.FakeLeaseDao
import com.rentzy.tenants_impl.data.FakeTenantDao
import com.rentzy.tenants_impl.data.TenantMapper
import com.rentzy.tenants_impl.data.TenantRepository
import com.rentzy.tenants_impl.domain.GetTenantUseCase
import com.rentzy.tenants_impl.domain.SaveTenantUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull

class TenantFormViewModelTest {
    private val d = StandardTestDispatcher()
    private val dispatchers = object : CoroutineDispatchers {
        override val main = d; override val io = d; override val default = d; override val unconfined = d
    }
    @BeforeTest fun s() = Dispatchers.setMain(d)
    @AfterTest fun t() = Dispatchers.resetMain()

    private fun vm(tenantId: Long = 0): Pair<TenantFormViewModel, FakeTenantDao> {
        val dao = FakeTenantDao()
        val repo = TenantRepository(dao, FakeLeaseDao(), TenantMapper())
        return TenantFormViewModel(dispatchers, GetTenantUseCase(repo), SaveTenantUseCase(repo), tenantId) to dao
    }

    @Test
    fun blank_name_cannot_save() {
        val (vm, _) = vm()
        assertFalse(vm.state.value.canSave)
    }

    @Test
    fun save_upserts_and_exposes_new_id() = runTest {
        val (vm, dao) = vm()
        vm.onNameChange("Budi")
        vm.onPhoneChange("0813")
        vm.onSave()
        advanceUntilIdle()
        assertEquals("Budi", dao.upserts.single().name)
        assertNotNull(vm.state.value.savedTenantId)
    }
}
```

`LeaseFormViewModelTest.kt`:
```kotlin
package com.rentzy.tenants_impl.presentation

import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.baseclass.domain.BillingPeriod
import com.rentzy.baseclass.domain.UnitStatus
import com.rentzy.database.dao.UnitOptionRow
import com.rentzy.database.entity.UnitEntity
import com.rentzy.tenants_impl.data.FakeBillRefresher
import com.rentzy.tenants_impl.data.FakeLeaseDao
import com.rentzy.tenants_impl.data.FakeTenantDao
import com.rentzy.tenants_impl.data.FakeUnitDao
import com.rentzy.tenants_impl.data.LeaseRepository
import com.rentzy.tenants_impl.data.TenantMapper
import com.rentzy.tenants_impl.data.TenantRepository
import com.rentzy.tenants_impl.domain.CreateLeaseUseCase
import com.rentzy.tenants_impl.domain.ObserveTenantOptionsUseCase
import com.rentzy.tenants_impl.domain.ObserveVacantUnitsUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LeaseFormViewModelTest {
    private val d = StandardTestDispatcher()
    private val dispatchers = object : CoroutineDispatchers {
        override val main = d; override val io = d; override val default = d; override val unconfined = d
    }
    @BeforeTest fun s() = Dispatchers.setMain(d)
    @AfterTest fun t() = Dispatchers.resetMain()

    private fun vm(preselectUnitId: Long = 0): Triple<LeaseFormViewModel, FakeLeaseDao, FakeUnitDao> {
        val unit = UnitEntity(id = 4, propertyId = 1, label = "A2", rentalTypeId = null,
            baseRentAmount = 850_000.0, billingPeriod = BillingPeriod.MONTHLY, status = UnitStatus.VACANT)
        val unitDao = FakeUnitDao(
            initial = listOf(unit),
            vacantOptions = listOf(UnitOptionRow(4, "A2", "Kos Melati", 850_000.0, BillingPeriod.MONTHLY)),
        )
        val leaseDao = FakeLeaseDao()
        val leaseRepo = LeaseRepository(leaseDao, unitDao, FakeBillRefresher())
        val tenantRepo = TenantRepository(FakeTenantDao(), FakeLeaseDao(), TenantMapper())
        val vm = LeaseFormViewModel(
            dispatchers,
            ObserveVacantUnitsUseCase(leaseRepo),
            ObserveTenantOptionsUseCase(tenantRepo),
            CreateLeaseUseCase(leaseRepo),
            preselectUnitId,
        )
        return Triple(vm, leaseDao, unitDao)
    }

    @Test
    fun preselected_unit_prefills_rent_and_period() = runTest {
        val (vm, _, _) = vm(preselectUnitId = 4)
        advanceUntilIdle()
        assertEquals(4, vm.state.value.unitId)
        assertEquals("850000", vm.state.value.rentText)
        assertEquals(BillingPeriod.MONTHLY, vm.state.value.period)
    }

    @Test
    fun save_creates_active_lease_and_occupies_unit() = runTest {
        val (vm, leaseDao, unitDao) = vm(preselectUnitId = 4)
        advanceUntilIdle()
        vm.onTenantSelected(1)
        vm.onSave()
        advanceUntilIdle()
        assertTrue(vm.state.value.saved)
        assertEquals(1, leaseDao.upserts.count { it.status.name == "ACTIVE" })
        assertEquals(UnitStatus.OCCUPIED, unitDao.units[4]!!.status)
    }
}
```

`TenantDetailViewModelTest.kt`:
```kotlin
package com.rentzy.tenants_impl.presentation

import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.baseclass.state.Resource
import com.rentzy.database.entity.TenantEntity
import com.rentzy.tenants_impl.data.FakeLeaseDao
import com.rentzy.tenants_impl.data.FakeTenantDao
import com.rentzy.tenants_impl.data.TenantMapper
import com.rentzy.tenants_impl.data.TenantRepository
import com.rentzy.tenants_impl.domain.GetTenantDetailUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertTrue

class TenantDetailViewModelTest {
    private val d = StandardTestDispatcher()
    private val dispatchers = object : CoroutineDispatchers {
        override val main = d; override val io = d; override val default = d; override val unconfined = d
    }
    @BeforeTest fun s() = Dispatchers.setMain(d)
    @AfterTest fun t() = Dispatchers.resetMain()

    @Test
    fun loads_tenant_detail_success() = runTest {
        val repo = TenantRepository(FakeTenantDao(initial = listOf(TenantEntity(id = 1, name = "Siti", phone = "0812"))), FakeLeaseDao(), TenantMapper())
        val vm = TenantDetailViewModel(dispatchers, GetTenantDetailUseCase(repo), 1)
        advanceUntilIdle()
        assertTrue(vm.state.value.detail is Resource.Success)
    }
}
```

- [ ] **Step 3: Run to verify they fail.**

Run: `./gradlew :features:tenants:tenants-impl:testAndroidHostTest --tests "*ViewModelTest*"`
Expected: FAIL — ViewModels unresolved.

- [ ] **Step 4: Create `TenantsListViewModel.kt`** (subscribe on init; cancel + re-subscribe whenever the query changes):

```kotlin
package com.rentzy.tenants_impl.presentation

import androidx.lifecycle.viewModelScope
import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.baseclass.state.Resource
import com.rentzy.baseclass.viewmodel.BaseViewModel
import com.rentzy.tenants_impl.domain.ObserveTenantListUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class TenantsListViewModel(
    private val dispatchers: CoroutineDispatchers,
    private val observeTenantList: ObserveTenantListUseCase,
) : BaseViewModel<TenantsListState>(TenantsListState()) {

    private var job: Job? = null

    init { subscribe("") }

    private fun subscribe(query: String) {
        job?.cancel()
        setState { copy(items = Resource.Loading) }
        job = viewModelScope.launch(dispatchers.io) {
            runCatching {
                observeTenantList(query).collectLatest { list ->
                    setState { copy(items = if (list.isEmpty()) Resource.Empty else Resource.Success(list)) }
                }
            }.onFailure { e -> setState { copy(items = Resource.Error(e)) } }
        }
    }

    fun onQueryChange(query: String) {
        setState { copy(query = query) }
        subscribe(query)
    }
}
```

- [ ] **Step 5: Create `TenantDetailViewModel.kt`:**

```kotlin
package com.rentzy.tenants_impl.presentation

import androidx.lifecycle.viewModelScope
import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.baseclass.state.Resource
import com.rentzy.baseclass.viewmodel.BaseViewModel
import com.rentzy.tenants_impl.domain.GetTenantDetailUseCase
import kotlinx.coroutines.launch

class TenantDetailViewModel(
    private val dispatchers: CoroutineDispatchers,
    private val getTenantDetail: GetTenantDetailUseCase,
    private val tenantId: Long,
) : BaseViewModel<TenantDetailState>(TenantDetailState()) {

    init { load() }

    fun load() {
        setState { copy(detail = Resource.Loading) }
        viewModelScope.launch(dispatchers.io) {
            runCatching { getTenantDetail(tenantId) }
                .onSuccess { d -> setState { copy(detail = if (d == null) Resource.Empty else Resource.Success(d)) } }
                .onFailure { e -> setState { copy(detail = Resource.Error(e)) } }
        }
    }
}
```

- [ ] **Step 6: Create `TenantFormViewModel.kt`:**

```kotlin
package com.rentzy.tenants_impl.presentation

import androidx.lifecycle.viewModelScope
import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.baseclass.viewmodel.BaseViewModel
import com.rentzy.tenants_impl.domain.GetTenantUseCase
import com.rentzy.tenants_impl.domain.SaveTenantUseCase
import com.rentzy.tenants_impl.domain.Tenant
import kotlinx.coroutines.launch

class TenantFormViewModel(
    private val dispatchers: CoroutineDispatchers,
    private val getTenant: GetTenantUseCase,
    private val saveTenant: SaveTenantUseCase,
    private val tenantId: Long,
) : BaseViewModel<TenantFormState>(TenantFormState()) {

    init {
        if (tenantId != 0L) {
            viewModelScope.launch(dispatchers.io) {
                getTenant(tenantId)?.let { t ->
                    setState {
                        copy(
                            name = t.name, phone = t.phone,
                            emergencyContact = t.emergencyContact.orEmpty(),
                            idNumber = t.idNumber.orEmpty(), notes = t.notes.orEmpty(),
                        )
                    }
                }
            }
        }
    }

    fun onNameChange(v: String) = setState { copy(name = v) }
    fun onPhoneChange(v: String) = setState { copy(phone = v) }
    fun onEmergencyChange(v: String) = setState { copy(emergencyContact = v) }
    fun onIdChange(v: String) = setState { copy(idNumber = v) }
    fun onNotesChange(v: String) = setState { copy(notes = v) }

    fun onSave() {
        val s = currentState
        if (!s.canSave) return
        setState { copy(isSaving = true) }
        viewModelScope.launch(dispatchers.io) {
            val id = runCatching {
                saveTenant(
                    Tenant(
                        id = tenantId,
                        name = s.name.trim(),
                        phone = s.phone.trim(),
                        emergencyContact = s.emergencyContact.trim().ifBlank { null },
                        idNumber = s.idNumber.trim().ifBlank { null },
                        notes = s.notes.trim().ifBlank { null },
                    ),
                )
            }.getOrNull()
            setState { copy(isSaving = false, savedTenantId = id) }
        }
    }
}
```

- [ ] **Step 7: Create `LeaseFormViewModel.kt`:**

```kotlin
package com.rentzy.tenants_impl.presentation

import androidx.lifecycle.viewModelScope
import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.baseclass.domain.BillingPeriod
import com.rentzy.baseclass.viewmodel.BaseViewModel
import com.rentzy.tenants_impl.domain.CreateLeaseUseCase
import com.rentzy.tenants_impl.domain.NewLeaseInput
import com.rentzy.tenants_impl.domain.ObserveTenantOptionsUseCase
import com.rentzy.tenants_impl.domain.ObserveVacantUnitsUseCase
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlin.time.Clock

class LeaseFormViewModel(
    private val dispatchers: CoroutineDispatchers,
    private val observeVacantUnits: ObserveVacantUnitsUseCase,
    private val observeTenantOptions: ObserveTenantOptionsUseCase,
    private val createLease: CreateLeaseUseCase,
    private val preselectedUnitId: Long,
) : BaseViewModel<LeaseFormState>(LeaseFormState()) {

    init {
        val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
        setState { copy(startDate = today, dueDay = today.dayOfMonth) }

        viewModelScope.launch(dispatchers.io) {
            observeVacantUnits().collect { units ->
                setState {
                    val chosen = unitId ?: preselectedUnitId.takeIf { it != 0L }
                    val prefill = units.firstOrNull { it.unitId == chosen }
                    copy(
                        unitOptions = units,
                        unitId = chosen,
                        rentText = if (rentText.isBlank() && prefill != null) prefill.baseRentAmount.toLong().toString() else rentText,
                        period = prefill?.billingPeriod ?: period,
                    )
                }
            }
        }
        viewModelScope.launch(dispatchers.io) {
            observeTenantOptions().collect { options -> setState { copy(tenantOptions = options) } }
        }
    }

    fun onUnitSelected(id: Long) = setState {
        val prefill = unitOptions.firstOrNull { it.unitId == id }
        copy(
            unitId = id,
            rentText = prefill?.baseRentAmount?.toLong()?.toString() ?: rentText,
            period = prefill?.billingPeriod ?: period,
        )
    }
    fun onTenantSelected(id: Long) = setState { copy(tenantId = id) }
    fun onRentChange(v: String) = setState { copy(rentText = v.filter { it.isDigit() }) }
    fun onPeriodChange(p: BillingPeriod) = setState { copy(period = p) }
    fun onDueDayChange(day: Int) = setState { copy(dueDay = day.coerceIn(1, 31)) }
    fun onDepositChange(v: String) = setState { copy(depositText = v.filter { it.isDigit() }) }
    fun onStartChange(d: LocalDate) = setState { copy(startDate = d) }
    fun onEndChange(d: LocalDate?) = setState { copy(endDate = d) }

    fun onSave() {
        val s = currentState
        if (!s.canSave) return
        setState { copy(isSaving = true) }
        viewModelScope.launch(dispatchers.io) {
            runCatching {
                createLease(
                    NewLeaseInput(
                        unitId = s.unitId!!,
                        tenantId = s.tenantId!!,
                        rentAmount = s.rentAmount,
                        billingPeriod = s.period,
                        dueDayOfPeriod = s.dueDay,
                        depositAmount = s.depositAmount,
                        startDate = s.startDate!!,
                        endDate = s.endDate,
                    ),
                )
            }
            setState { copy(isSaving = false, saved = true) }
        }
    }
}
```

- [ ] **Step 8: Run the ViewModel tests to verify they pass.**

Run: `./gradlew :features:tenants:tenants-impl:testAndroidHostTest --tests "*ViewModelTest*"`
Expected: PASS. (If `LeaseFormViewModelTest.preselected_unit_prefills_rent_and_period` expects `"850000"`, ensure the prefill uses `baseRentAmount.toLong().toString()`.)

- [ ] **Step 9: Commit.**

```bash
git add features/tenants/tenants-impl
git commit -m "feat(tenants): list/detail/form/lease ViewModels + states (TDD)"
```

---

## Task 8: Screens (08 list, 09 detail, tenant sheet, 10 lease form) + uncomment DI ViewModels

Follow the design pixel-intent from screens 08–10 and reuse existing components. All user-facing text via `TenantsStrings`. Read the exact signatures of `RentzyFormScaffold`, `RentzyDropdownField`, `RentzyLabeledField`, `RentzySearchField`, `RentzyButton`, `RentzyWhatsAppButton`, `RentzyLoading`, `RentzyEmptyState`, and `RentzyTheme.tokens` before writing (they're in `libraries/design`).

**Files:**
- Create: `.../presentation/TenantsListScreen.kt`
- Create: `.../presentation/TenantDetailScreen.kt`
- Create: `.../presentation/TenantFormSheet.kt`
- Create: `.../presentation/LeaseFormScreen.kt`
- Modify: `.../di/TenantsModule.kt` (uncomment the four `viewModel { … }` bindings + imports)

- [ ] **Step 1: `TenantsListScreen.kt` (screen 08).** Structure: status-bar-padded header with title `strings.title` + pink `+` button (`onNewLease`); `RentzySearchField(state.query, viewModel::onQueryChange, strings.searchHint)`; a `LazyColumn` of tenant cards; `RentzyLoading` / `RentzyEmptyState(strings.emptyTitle, strings.emptyBody)` per `Resource`. Each card: 46dp rounded avatar (`tokens.accentContainer` bg / `tokens.accent` text, `item.initials`), name (`item.name`, bold), unit (`item.unitLabel ?: strings.noActiveLease`, muted), and a right-aligned status dot+label built from `item.paymentStatus`. Card `clickable { onOpenTenant(item.tenantId) }`.

```kotlin
package com.rentzy.tenants_impl.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rentzy.baseclass.domain.BillStatus
import com.rentzy.baseclass.state.Resource
import com.rentzy.design.component.RentzyEmptyState
import com.rentzy.design.component.RentzyIcons
import com.rentzy.design.component.RentzyLoading
import com.rentzy.design.component.RentzySearchField
import com.rentzy.design.theme.RentzyTheme
import com.rentzy.localstorage.SettingsStore
import com.rentzy.tenants_impl.domain.TenantListItem
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun TenantsListScreen(
    modifier: Modifier = Modifier,
    onOpenTenant: (Long) -> Unit = {},
    onNewLease: () -> Unit = {},
    settingsStore: SettingsStore = koinInject(),
    viewModel: TenantsListViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val language by settingsStore.language.collectAsStateWithLifecycle()
    val strings = TenantsStrings(language)
    val tokens = RentzyTheme.tokens

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        Column(Modifier.background(MaterialTheme.colorScheme.surface).windowInsetsPadding(WindowInsets.statusBars).padding(horizontal = 20.dp, vertical = 8.dp)) {
            Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(strings.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(tokens.accent).clickable { onNewLease() }, contentAlignment = Alignment.Center) {
                    Icon(RentzyIcons.Plus, contentDescription = strings.newLeaseTitle, tint = Color.White, modifier = Modifier.size(22.dp))
                }
            }
            RentzySearchField(state.query, viewModel::onQueryChange, strings.searchHint)
        }
        when (val items = state.items) {
            Resource.Uninitialized, Resource.Loading -> RentzyLoading(Modifier.fillMaxSize())
            Resource.Empty -> RentzyEmptyState(title = strings.emptyTitle, body = strings.emptyBody, modifier = Modifier.fillMaxSize())
            is Resource.Error -> RentzyEmptyState(title = strings.errorTitle, body = "", modifier = Modifier.fillMaxSize())
            is Resource.Success -> LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(items.data, key = { it.tenantId }) { item ->
                    TenantCard(item, strings, tokens, onClick = { onOpenTenant(item.tenantId) })
                }
            }
        }
    }
}

@Composable
private fun TenantCard(item: TenantListItem, strings: TenantsStrings, tokens: com.rentzy.design.theme.RentzyTokens, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(tokens.surfaceElevated).clickable { onClick() }.padding(13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(tokens.accentContainer), contentAlignment = Alignment.Center) {
            Text(item.initials, fontWeight = FontWeight.ExtraBold, color = tokens.accent, style = MaterialTheme.typography.titleMedium)
        }
        Column(Modifier.weight(1f).padding(horizontal = 13.dp)) {
            Text(item.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
            Text(item.unitLabel ?: strings.noActiveLease, style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
        }
        val label = strings.paymentStatusLabel(item.paymentStatus)
        if (label != null) {
            val dot = statusDotColor(item.paymentStatus!!, tokens)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(dot))
                Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = dot)
            }
        }
    }
}

private fun statusDotColor(status: BillStatus, tokens: com.rentzy.design.theme.RentzyTokens): Color = when (status) {
    BillStatus.PAID -> tokens.success
    BillStatus.LATE -> tokens.danger
    BillStatus.PARTIAL, BillStatus.UNPAID -> Color(0xFFB45309)
}
```

Verify `RentzyIcons.Plus` exists (open `RentzyIcons.kt`); if the add glyph has another name, use it. Verify `RentzyEmptyState` param names (`title`/`body`) against `RentzyStateViews.kt` and adjust.

- [ ] **Step 2: `TenantDetailScreen.kt` (screen 09).** Back + edit (pencil) top bar; centered avatar + name + `detail.unitSubtitle`; green `RentzyWhatsAppButton`-style CTA (or the full-width green button with `strings.chatWhatsApp`) opening `WhatsAppLink.build(tenant.phone, "")` via `LocalUriHandler`; a contact card (`phoneLabel`/`emergencyLabel`/`idLabel` with masked ID); `activeLeaseSection` card when `detail.activeLease != null` (unit · `formatCurrency(rent)` + `rentSuffix`, `shortDate(start)` – `now`); `notesSection` card when notes present. Pencil opens `TenantFormSheet` in edit mode; on sheet save, call `viewModel.load()`.

```kotlin
package com.rentzy.tenants_impl.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rentzy.baseclass.state.Resource
import com.rentzy.design.component.RentzyIcons
import com.rentzy.design.component.RentzyLoading
import com.rentzy.design.component.RentzyWhatsAppButton
import com.rentzy.design.theme.RentzyTheme
import com.rentzy.ktutil.format.formatCurrency
import com.rentzy.ktutil.share.WhatsAppLink
import com.rentzy.localstorage.SettingsStore
import com.rentzy.tenants_impl.domain.TenantDetail
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun TenantDetailScreen(
    tenantId: Long,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    settingsStore: SettingsStore = koinInject(),
    viewModel: TenantDetailViewModel = koinViewModel { parametersOf(tenantId) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val language by settingsStore.language.collectAsStateWithLifecycle()
    val currency by settingsStore.currencyCode.collectAsStateWithLifecycle()
    val strings = TenantsStrings(language)
    var showEdit by remember { mutableStateOf(false) }

    Column(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars).padding(start = 8.dp, end = 20.dp, top = 6.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(RentzyIcons.ChevronLeft, contentDescription = "Back", tint = MaterialTheme.colorScheme.onSurface) }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = { showEdit = true }, enabled = state.detail is Resource.Success) {
                Icon(RentzyIcons.Edit, contentDescription = strings.editTenant, tint = RentzyTheme.tokens.mutedText)
            }
        }
        when (val d = state.detail) {
            Resource.Uninitialized, Resource.Loading -> RentzyLoading(Modifier.fillMaxSize())
            is Resource.Error, Resource.Empty -> Box(Modifier.fillMaxSize())
            is Resource.Success -> TenantDetailBody(d.data, currency, strings, Modifier.weight(1f))
        }
    }

    if (showEdit) {
        TenantFormSheet(
            tenantId = tenantId,
            onDismiss = { showEdit = false },
            onSaved = { showEdit = false; viewModel.load() },
        )
    }
}

@Composable
private fun TenantDetailBody(detail: TenantDetail, currency: String, strings: TenantsStrings, modifier: Modifier) {
    val tokens = RentzyTheme.tokens
    val uriHandler = LocalUriHandler.current
    val t = detail.tenant
    Column(modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {

        // avatar + name + subtitle
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(82.dp).clip(RoundedCornerShape(26.dp)).background(tokens.accentContainer), contentAlignment = Alignment.Center) {
                Text(initials(t.name), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold, color = tokens.accent)
            }
            Text(t.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = 8.dp))
            detail.unitSubtitle?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = tokens.mutedText) }
        }

        if (t.phone.isNotBlank()) {
            RentzyWhatsAppButton(onClick = { uriHandler.openUri(WhatsAppLink.build(t.phone, "")) }, modifier = Modifier.fillMaxWidth())
        }

        // contact card
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(tokens.surfaceElevated).padding(horizontal = 16.dp, vertical = 4.dp)) {
            InfoRow(strings.phoneLabel, t.phone.ifBlank { "—" }, divider = t.emergencyContact != null || t.idNumber != null)
            t.emergencyContact?.let { InfoRow(strings.emergencyLabel, it, divider = t.idNumber != null) }
            t.idNumber?.let { InfoRow(strings.idLabel, maskId(it), divider = false) }
        }

        // active lease
        detail.activeLease?.let { lease ->
            SectionLabel(strings.activeLeaseSection)
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(tokens.surfaceElevated).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.width(8.dp).height(36.dp).clip(RoundedCornerShape(5.dp)).background(tokens.success))
                Column(Modifier.padding(start = 12.dp)) {
                    Text("${lease.unitLabel} · ${formatCurrency(lease.rentAmount, currency)}${strings.rentSuffix(lease.billingPeriod)}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    Text("${strings.shortDate(lease.startDate)} – ${strings.now}", style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
                }
            }
        }

        // notes
        t.notes?.takeIf { it.isNotBlank() }?.let { notes ->
            SectionLabel(strings.notesSection)
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(tokens.surfaceElevated).padding(14.dp)) {
                Text(notes, style = MaterialTheme.typography.bodyMedium, color = tokens.mutedText)
            }
        }
    }
}

@Composable private fun SectionLabel(text: String) =
    Text(text, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = RentzyTheme.tokens.faintText)

@Composable
private fun InfoRow(label: String, value: String, divider: Boolean) {
    val tokens = RentzyTheme.tokens
    Column {
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = tokens.mutedText)
            Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
        }
        if (divider) Box(Modifier.fillMaxWidth().height(1.dp).background(tokens.hairline))
    }
}

private fun initials(name: String): String =
    name.trim().split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }.ifEmpty { "?" }

/** Show first 4 + last 4, mask the middle (design: 3273••••••••0004). */
private fun maskId(id: String): String {
    val digits = id.filter { it.isLetterOrDigit() }
    if (digits.length <= 8) return id
    return digits.take(4) + "•".repeat(8) + digits.takeLast(4)
}
```

Verify `RentzyIcons.Edit` / `RentzyIcons.ChevronLeft` / `RentzyIcons.Plus` names against `RentzyIcons.kt`; substitute the actual property names. `RentzyWhatsAppButton` currently takes `(onClick, modifier)` and renders the green pill — good.

- [ ] **Step 3: `TenantFormSheet.kt`.** A `ModalBottomSheet` (pattern from `RecordPaymentSheet`) with `RentzyLabeledField`s for name/phone/emergency/ID/notes and a `RentzyButton(strings.saveTenant, enabled = state.canSave)`. `LaunchedEffect(state.savedTenantId) { state.savedTenantId?.let(onSaved) }`.

```kotlin
package com.rentzy.tenants_impl.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rentzy.design.component.RentzyButton
import com.rentzy.design.component.RentzyLabeledField
import com.rentzy.localstorage.SettingsStore
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TenantFormSheet(
    tenantId: Long,
    onDismiss: () -> Unit,
    onSaved: (Long) -> Unit,
    settingsStore: SettingsStore = koinInject(),
    viewModel: TenantFormViewModel = koinViewModel { parametersOf(tenantId) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val language by settingsStore.language.collectAsStateWithLifecycle()
    val strings = TenantsStrings(language)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(state.savedTenantId) { state.savedTenantId?.let(onSaved) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(
                if (tenantId == 0L) strings.addTenantTitle else strings.editTenantTitle,
                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold,
            )
            RentzyLabeledField(strings.nameLabel, state.name, viewModel::onNameChange)
            RentzyLabeledField(strings.phoneField, state.phone, viewModel::onPhoneChange, keyboardType = KeyboardType.Phone)
            RentzyLabeledField(strings.emergencyField, state.emergencyContact, viewModel::onEmergencyChange, keyboardType = KeyboardType.Phone)
            RentzyLabeledField(strings.idField, state.idNumber, viewModel::onIdChange)
            RentzyLabeledField(strings.notesField, state.notes, viewModel::onNotesChange)
            RentzyButton(strings.saveTenant, onClick = viewModel::onSave, enabled = state.canSave)
        }
    }
}
```

- [ ] **Step 4: `LeaseFormScreen.kt` (screen 10).** Use `RentzyFormScaffold(title = strings.newLeaseTitle, onBack, actionLabel = strings.createLease, onAction = viewModel::onSave, actionEnabled = state.canSave)`. Inside: `RentzyDropdownField` for UNIT (options = `unitOptions.map { it.label }`, `onSelect` by index → `onUnitSelected(unitOptions[i].unitId)`); `RentzyDropdownField` for TENANT with `extraActionLabel = strings.addNew`, `onExtraAction = { showAddTenant = true }`; `RentzyLabeledField` for rent (numeric) + a period dropdown; a due-day field + deposit field; start + end (optional) — dates via the app's existing date-field approach (reuse whatever `NewBillScreen` uses for dates; if it uses a simple picker, mirror it). `LaunchedEffect(state.saved) { if (state.saved) onSaved() }`. Include an info banner with `strings.leaseInfo`. When `showAddTenant`, render `TenantFormSheet(tenantId = 0, onDismiss = { showAddTenant = false }, onSaved = { id -> showAddTenant = false; viewModel.onTenantSelected(id) })`.

```kotlin
package com.rentzy.tenants_impl.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rentzy.baseclass.domain.BillingPeriod
import com.rentzy.design.component.RentzyDropdownField
import com.rentzy.design.component.RentzyFormScaffold
import com.rentzy.design.component.RentzyLabeledField
import com.rentzy.design.theme.RentzyTheme
import com.rentzy.localstorage.SettingsStore
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun LeaseFormScreen(
    unitId: Long,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    onSaved: () -> Unit = {},
    settingsStore: SettingsStore = koinInject(),
    viewModel: LeaseFormViewModel = koinViewModel { parametersOf(unitId) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val language by settingsStore.language.collectAsStateWithLifecycle()
    val strings = TenantsStrings(language)
    val tokens = RentzyTheme.tokens
    var showAddTenant by remember { mutableStateOf(false) }

    LaunchedEffect(state.saved) { if (state.saved) onSaved() }

    RentzyFormScaffold(
        title = strings.newLeaseTitle,
        onBack = onBack,
        actionLabel = strings.createLease,
        onAction = viewModel::onSave,
        actionEnabled = state.canSave,
        modifier = modifier,
    ) {
        Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp), verticalArrangement = Arrangement.spacedBy(15.dp)) {

            val unitLabels = state.unitOptions.map { it.label }
            val selectedUnitLabel = state.unitOptions.firstOrNull { it.unitId == state.unitId }?.label ?: ""
            RentzyDropdownField(
                label = strings.fieldUnit,
                selectedText = selectedUnitLabel,
                options = unitLabels,
                onSelect = { i -> viewModel.onUnitSelected(state.unitOptions[i].unitId) },
                placeholder = strings.selectUnit,
            )

            val tenantNames = state.tenantOptions.map { it.name }
            val selectedTenantName = state.tenantOptions.firstOrNull { it.tenantId == state.tenantId }?.name ?: ""
            RentzyDropdownField(
                label = strings.fieldTenant,
                selectedText = selectedTenantName,
                options = tenantNames,
                onSelect = { i -> viewModel.onTenantSelected(state.tenantOptions[i].tenantId) },
                placeholder = strings.selectTenant,
                extraActionLabel = strings.addNew,
                onExtraAction = { showAddTenant = true },
            )

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                RentzyLabeledField(strings.fieldRent, state.rentText, viewModel::onRentChange, modifier = Modifier.weight(1f), keyboardType = KeyboardType.Number)
                RentzyDropdownField(
                    label = strings.fieldPeriod,
                    selectedText = strings.periodLabel(state.period),
                    options = BillingPeriod.entries.map { strings.periodLabel(it) },
                    onSelect = { i -> viewModel.onPeriodChange(BillingPeriod.entries[i]) },
                    modifier = Modifier.width(140.dp),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                RentzyLabeledField(strings.fieldDueDay, state.dueDay.toString(), { v -> v.toIntOrNull()?.let(viewModel::onDueDayChange) }, modifier = Modifier.weight(1f), keyboardType = KeyboardType.Number)
                RentzyLabeledField(strings.fieldDeposit, state.depositText, viewModel::onDepositChange, modifier = Modifier.weight(1f), keyboardType = KeyboardType.Number)
            }

            // Start / end dates: reuse the same date control NewBillScreen uses.
            // If NewBillScreen renders a tappable field opening a date picker, mirror it here,
            // wiring onStartChange / onEndChange. Placeholder read-only display until wired:
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                LeaseDateField(strings.fieldStart, state.startDate?.let(strings::shortDate) ?: "", Modifier.weight(1f))
                LeaseDateField(strings.fieldEnd, state.endDate?.let(strings::shortDate) ?: strings.optional, Modifier.weight(1f))
            }

            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(tokens.accentContainer).padding(14.dp)) {
                Text(strings.leaseInfo, style = MaterialTheme.typography.bodySmall, color = tokens.accent)
            }
            Spacer(Modifier.height(4.dp))
        }
    }

    if (showAddTenant) {
        TenantFormSheet(
            tenantId = 0,
            onDismiss = { showAddTenant = false },
            onSaved = { id -> showAddTenant = false; viewModel.onTenantSelected(id) },
        )
    }
}

@Composable
private fun LeaseDateField(label: String, value: String, modifier: Modifier) {
    // Minimal read-only date field matching RentzyLabeledField's chrome.
    // Replace with the project's date-picker control (see NewBillScreen) during implementation.
    RentzyLabeledField(label = label, value = value, onValueChange = {}, modifier = modifier)
}
```

**Date picker note:** before finalizing, open `NewBillScreen.kt` and reuse whatever date control it uses for `dueDate`/`period` (the app already picks dates there). Wire `onStartChange`/`onEndChange` to it and delete the placeholder `LeaseDateField`. Start defaults to today (set in the VM); end stays optional/nullable.

- [ ] **Step 5: Uncomment the four ViewModel bindings + imports in `TenantsModule.kt`.**

- [ ] **Step 6: Verify the module compiles on both targets.**

Run: `./gradlew :features:tenants:tenants-impl:compileKotlinIosSimulatorArm64 :features:tenants:tenants-impl:compileDebugKotlinAndroid`
Expected: BUILD SUCCESSFUL. Fix any component signature / icon-name mismatches surfaced here.

- [ ] **Step 7: Run the full tenants test suite.**

Run: `./gradlew :features:tenants:tenants-impl:testAndroidHostTest`
Expected: PASS (all mapper/repository/viewmodel tests).

- [ ] **Step 8: Commit.**

```bash
git add features/tenants/tenants-impl
git commit -m "feat(tenants): tenants list/detail/form + lease form screens"
```

---

## Task 9: Wire into the app — Koin graph, navigation, Settings entry

**Files:**
- Modify: `app/shared/build.gradle.kts`
- Modify: `app/shared/src/commonMain/kotlin/com/rentzy/shared/di/AppModules.kt`
- Modify: `app/shared/src/commonMain/kotlin/com/rentzy/shared/ui/RentzyApp.kt`
- Modify: `features/settings/settings-impl/src/commonMain/kotlin/com/rentzy/settings_impl/presentation/SettingsScreen.kt`

- [ ] **Step 1: Add the module dependency** in `app/shared/build.gradle.kts` (next to the other feature `implementation`s):

```kotlin
            implementation(project(":features:tenants:tenants-impl"))
```

- [ ] **Step 2: Register `tenantsModule`** in `AppModules.kt`: add the import and list entry:

```kotlin
import com.rentzy.tenants_impl.di.tenantsModule
```
```kotlin
    tenantsModule,
```
(place after `billsModule,` in the Features block).

- [ ] **Step 3: Add `onOpenTenants` to `SettingsScreen`.** Change the signature and swap the stubbed row:

```kotlin
@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    onOpenTenants: () -> Unit = {},
    viewModel: SettingsViewModel = koinViewModel(),
) {
```
In the `Section(s.dataSection)` block, replace `DisabledRow(s.allTenants, s.comingSoon)` with:
```kotlin
                NavRow(s.allTenants, "") { onOpenTenants() }
```
(`NavRow(label, value, onClick)` renders `"$value ›"`; passing `""` shows just the chevron — matching the design's plain "Semua penyewa ›" row. Keep `DisabledRow(s.manageRentalTypes, s.comingSoon)`.)

- [ ] **Step 4: Add the three routes + wire Settings/Unit-Detail callbacks in `RentzyApp.kt`.**

Add imports:
```kotlin
import com.rentzy.tenants_impl.presentation.TenantsListScreen
import com.rentzy.tenants_impl.presentation.TenantDetailScreen
import com.rentzy.tenants_impl.presentation.LeaseFormScreen
```
Change the `LAINNYA` destination to pass the callback:
```kotlin
            composable(RentzyDestination.LAINNYA.route) {
                SettingsScreen(onOpenTenants = { navController.navigate("tenants") })
            }
```
Add pushed routes (after the existing pushed screens, before the closing brace of `NavHost`):
```kotlin
            composable("tenants") {
                TenantsListScreen(
                    onOpenTenant = { id -> navController.navigate("tenantDetail/$id") },
                    onNewLease = { navController.navigate("leaseForm?unitId=0") },
                )
            }
            composable(
                route = "tenantDetail/{tenantId}",
                arguments = listOf(navArgument("tenantId") { type = NavType.LongType }),
            ) { entry ->
                val tenantId = entry.arguments?.read { getLong("tenantId") } ?: 0L
                TenantDetailScreen(tenantId = tenantId, onBack = { navController.popBackStack() })
            }
            composable(
                route = "leaseForm?unitId={unitId}",
                arguments = listOf(navArgument("unitId") { type = NavType.LongType; defaultValue = 0L }),
            ) { entry ->
                val unitId = entry.arguments?.read { getLong("unitId") } ?: 0L
                LeaseFormScreen(
                    unitId = unitId,
                    onBack = { navController.popBackStack() },
                    onSaved = { navController.popBackStack() },
                )
            }
```

- [ ] **Step 5: Verify the app assembles (both targets) and the DI graph resolves.**

Run: `./gradlew :app:shared:compileKotlinIosSimulatorArm64 :app:androidApp:assembleDebug`
Expected: BUILD SUCCESSFUL. (Koin `LeaseEnder`/`BillRefresher` bindings resolve at runtime — verified functionally in Task 11.)

- [ ] **Step 6: Commit.**

```bash
git add app features/settings
git commit -m "feat(app): wire tenants routes + Settings 'Semua penyewa' entry"
```

---

## Task 10: Enable Unit-Detail actions (end lease / new lease / open tenant)

**Files:**
- Modify: `features/property/property-impl/.../presentation/UnitDetailViewModel.kt`
- Modify: `features/property/property-impl/.../presentation/UnitDetailScreen.kt`
- Modify: `app/shared/.../ui/RentzyApp.kt` (pass the new callbacks)
- Test: `features/property/property-impl/src/commonTest/.../UnitDetailViewModelTest.kt` (extend)

- [ ] **Step 1: Inject `LeaseEnder` into `UnitDetailViewModel` + add `endLease`.**

```kotlin
package com.rentzy.property_impl.presentation

import androidx.lifecycle.viewModelScope
import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.baseclass.state.Resource
import com.rentzy.baseclass.viewmodel.BaseViewModel
import com.rentzy.property_api.model.LeaseEnder
import com.rentzy.property_impl.domain.GetUnitDetailUseCase
import kotlinx.coroutines.launch

class UnitDetailViewModel(
    private val dispatchers: CoroutineDispatchers,
    private val getUnitDetail: GetUnitDetailUseCase,
    private val leaseEnder: LeaseEnder,
    private val unitId: Long,
) : BaseViewModel<UnitDetailState>(UnitDetailState()) {

    init { load() }

    fun load() {
        setState { copy(detail = Resource.Loading) }
        viewModelScope.launch(dispatchers.io) {
            runCatching { getUnitDetail(unitId) }
                .onSuccess { d -> setState { copy(detail = if (d == null) Resource.Empty else Resource.Success(d)) } }
                .onFailure { e -> setState { copy(detail = Resource.Error(e)) } }
        }
    }

    fun endLease(leaseId: Long) {
        viewModelScope.launch(dispatchers.io) {
            runCatching { leaseEnder.endLease(leaseId) }
            load()
        }
    }
}
```

Update the `propertyModule` Koin binding for `UnitDetailViewModel` to pass the extra `get()` for `LeaseEnder` (open `features/property/property-impl/.../di/PropertyModule.kt` and add `get()` in the correct constructor position: `viewModel { (unitId: Long) -> UnitDetailViewModel(get(), get(), get(), unitId) }`).

- [ ] **Step 2: Wire the Unit-Detail screen actions.** In `UnitDetailScreen.kt`:
  - Add params: `onNewLease: (Long) -> Unit = {}`, `onOpenTenant: (Long) -> Unit = {}` (tenant id).
  - The active tenant needs an id to open the detail — `UnitDetail.tenant` (`TenantContact`) currently has only name/phone. Add `tenantId: Long` to the active-lease context: either extend `TenantContact` with `id`, or use `UnitDetail.activeLeaseId` to look up. Simplest: add `val tenantId: Long?` to `UnitDetail` (populated in `PropertyRepository.getUnitDetail` from `activeLease?.tenantId`). Wire the tenant card `Modifier.clickable { detail.tenantId?.let(onOpenTenant) }`.
  - Replace the disabled end-lease button:
    ```kotlin
    if (lease != null && detail.activeLeaseId != null) {
        RentzySecondaryButton(text = strings.endLease, onClick = { showEndConfirm = true }, modifier = Modifier.weight(1f))
    }
    ```
    Add a confirm dialog (Material `AlertDialog`) gated on `showEndConfirm` that calls `viewModel.endLease(detail.activeLeaseId!!)`. Use `PropertyStrings` for the confirm text (add `endLeaseConfirmTitle`/`endLeaseConfirmBody`/`endLeaseConfirm`/`cancel` to `PropertyStrings` if not present).
  - When vacant, add a primary/secondary "New lease" action calling `onNewLease(detail.unit.id)`. Remove the "coming soon" caption once both actions are live.
  - Thread `viewModel.endLease` and pass `onNewLease`/`onOpenTenant` down from `UnitDetailScreen` into `UnitDetailBody`.

- [ ] **Step 3: Populate `UnitDetail.tenantId`** in `PropertyRepository.getUnitDetail`: set `tenantId = activeLease?.tenantId`. Add the field to the `UnitDetail` data class in `property-api`.

- [ ] **Step 4: Pass the new callbacks in `RentzyApp.kt`** `unitDetail/{unitId}` composable:
```kotlin
                UnitDetailScreen(
                    unitId = unitId,
                    onBack = { navController.popBackStack() },
                    onNewBill = { leaseId -> navController.navigate("billForm?leaseId=$leaseId") },
                    onNewLease = { uId -> navController.navigate("leaseForm?unitId=$uId") },
                    onOpenTenant = { tId -> navController.navigate("tenantDetail/$tId") },
                )
```

- [ ] **Step 5: Extend `UnitDetailViewModelTest`** with a fake `LeaseEnder` and a test that `endLease` calls it and reloads:

```kotlin
    private class FakeLeaseEnder : com.rentzy.property_api.model.LeaseEnder {
        var endedId: Long? = null
        override suspend fun endLease(leaseId: Long) { endedId = leaseId }
    }
```
Add a test: construct the VM with `FakeLeaseEnder`, call `endLease(7)`, `advanceUntilIdle()`, assert `endedId == 7L` and `state.value.detail` reloaded. Update the existing VM construction in that test file to pass the new `leaseEnder` argument.

- [ ] **Step 6: Verify property tests + both targets compile.**

Run: `./gradlew :features:property:property-impl:testAndroidHostTest :features:property:property-impl:compileKotlinIosSimulatorArm64`
Expected: PASS + BUILD SUCCESSFUL.

- [ ] **Step 7: Commit.**

```bash
git add features/property app
git commit -m "feat(property): enable Unit-Detail end-lease / new-lease / open-tenant"
```

---

## Task 11: Full verification (both targets + all tests + functional smoke)

**Files:** none (verification only).

- [ ] **Step 1: Run the entire JVM host test suite.**

Run: `./gradlew testAndroidHostTest`
Expected: BUILD SUCCESSFUL; all feature test suites pass (home, property, bills, tenants).

- [ ] **Step 2: Compile both platform targets end-to-end.**

Run: `./gradlew :app:androidApp:assembleDebug :app:shared:compileKotlinIosSimulatorArm64`
Expected: BUILD SUCCESSFUL for Android + iOS.

- [ ] **Step 3: Functional smoke (simulator or device via the `run` skill).** Verify:
  1. Lainnya → Pengaturan → "Semua penyewa" opens the tenants list (seed sample data first if empty).
  2. A tenant row opens the detail; WhatsApp button builds a `wa.me` link; ID is masked.
  3. Properti → a property → a **vacant** unit → "New lease" opens the lease form with the unit preselected and rent/period prefilled; "+ Baru" adds a tenant inline; "Buat kontrak" returns and the unit now shows **Terisi/Occupied**.
  4. Open the same (now occupied) unit → "Akhiri sewa" → confirm → unit returns to **Vacant**.
  5. After creating a lease, a bill for the current period appears in Tagihan (BillRefresher ran).
  6. Toggle language to English in Settings → all tenant/lease screens re-label with no leftover Indonesian.

- [ ] **Step 4: Final commit (if any smoke-fix changes were needed).**

```bash
git add -A
git commit -m "chore(tenants): verification fixes"
```

- [ ] **Step 5:** Hand off to the `superpowers:finishing-a-development-branch` skill to merge/PR `feat/penyewa-kontrak`.

---

## Self-review notes (author)

- **Spec coverage:** Tenants list/search (Task 8 §1) ✓; tenant detail incl. WhatsApp + masked ID + active lease + notes (Task 8 §2) ✓; tenant add/edit sheet (Task 8 §3) ✓; lease form create → unit OCCUPIED + bill refresh (Tasks 6–8) ✓; end lease → unit VACANT (Tasks 6, 10) ✓; Settings "Semua penyewa" entry (Task 9) ✓; Unit-Detail new-lease/end-lease/open-tenant (Task 10) ✓; `bills-api` `BillRefresher` (Task 1) ✓; `LeaseEnder` via `property-api` (Tasks 3, 6, 10) ✓; i18n `TenantsStrings` EN/ID (Task 3) ✓; tests per layer (Tasks 4–7, 10) ✓. "Kelola tipe sewa" intentionally stays stubbed (out of scope) ✓.
- **Deviation from spec §5 wiring:** the spec described the shell running the end-lease use case; this plan uses the cleaner, equivalent `LeaseEnder` interface (property-api) injected straight into `UnitDetailViewModel`, so the screen reloads locally after ending. Same Koin-bound-interface principle, no `-impl → -impl` coupling.
- **Type consistency:** `NewLeaseInput`, `TenantListItem`, `UnitOption`, `TenantOption`, `TenantDetail`, `ActiveLease` are defined once (Task 4) and used unchanged in repos/VMs/screens. DAO POJOs `UnitOptionRow`/`TenantListRow` (Task 2) match their `@Query` column aliases.
- **Verify-before-writing reminders embedded in tasks:** exact `UnitEntity` constructor fields (Task 6/7), `RentzyIcons` property names (Task 8), `RentzyEmptyState` params (Task 8), the date-picker control from `NewBillScreen` (Task 8 §4), and the `UnitDetailViewModel` Koin arg order (Task 10).
- **No schema/version bump** — only additive `@Query` reads on existing tables.
