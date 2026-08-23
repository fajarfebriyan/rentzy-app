# Tagihan (Bills) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build the Tagihan (Bills & payments) feature — bills list, record-payment sheet, manual bill form, and a full auto-generation engine — on the existing design system, replacing the `TAGIHAN` tab placeholder.

**Architecture:** New `features/bills/bills-api` (read-models) + `bills-impl` (data → domain → presentation) mirroring the Property feature. Reuse shared `libraries/database` DAOs read-only. Auto-generation is a pure `BillScheduleGenerator` driven by an idempotent `RefreshBillsUseCase` run at app root + screen load. i18n via in-code `BillsStrings(AppLanguage)`. Both Android + iOS targets compile.

**Tech Stack:** Kotlin Multiplatform, Compose Multiplatform, Room KMP, Koin, kotlinx-coroutines/Flow, kotlinx-datetime. Host tests on JVM with fake DAOs.

**Spec:** `docs/superpowers/specs/2026-08-23-bills-design.md`. **Design:** Claude Design `f72a1b61…` `Rentzy.dc.html` screens 11/12/13.

**Working branch:** `feat/tagihan-bills` (already created; the spec commit is its first commit).

**Conventions to follow (verified against Property feature):**
- Use cases extend `BaseUseCase<P,R>` / `NoParamUseCase<R>` (`com.rentzy.baseclass.usecase`), invoked via `operator invoke`.
- ViewModels extend `BaseViewModel<S>` (`com.rentzy.baseclass.viewmodel`), update via `setState { copy(...) }`, launch on `dispatchers.io`, wrap async in `runCatching`.
- Async lists use `Resource<T>` (`com.rentzy.baseclass.state`): `Uninitialized/Loading/Success/Empty/Error`.
- Screens: `@Composable fun XScreen(..., viewModel = koinViewModel(), settingsStore = koinInject())`, read `language` + build `BillsStrings(language)`, `state by viewModel.state.collectAsStateWithLifecycle()`.
- Currency: `formatCurrency(amount, currencyCode)` from `com.rentzy.ktutil.format`.
- Today: `Clock.System.todayIn(TimeZone.currentSystemDefault())`.
- Zero hardcoded user-facing strings — every label via `BillsStrings`.

---

## File structure

**Create:**
- `libraries/ktutil/src/commonMain/kotlin/com/rentzy/ktutil/share/WhatsAppLink.kt` (moved from property-impl)
- `libraries/ktutil/src/commonTest/kotlin/com/rentzy/ktutil/share/WhatsAppLinkTest.kt` (moved)
- `libraries/database/src/commonMain/kotlin/com/rentzy/database/dao/BillListRow.kt`
- `libraries/database/src/commonMain/kotlin/com/rentzy/database/dao/LeaseOptionRow.kt`
- `features/bills/bills-api/build.gradle.kts`
- `features/bills/bills-api/src/commonMain/kotlin/com/rentzy/bills_api/model/BillsReadModels.kt`
- `features/bills/bills-impl/build.gradle.kts`
- `features/bills/bills-impl/src/commonMain/kotlin/com/rentzy/bills_impl/domain/BillScheduleGenerator.kt`
- `.../bills_impl/data/BillMapper.kt`
- `.../bills_impl/data/BillRepository.kt`
- `.../bills_impl/domain/BillUseCases.kt`
- `.../bills_impl/presentation/BillsStrings.kt`
- `.../bills_impl/presentation/BillsListState.kt` / `BillsListViewModel.kt` / `BillsListScreen.kt`
- `.../bills_impl/presentation/RecordPaymentState.kt` / `RecordPaymentViewModel.kt` / `RecordPaymentSheet.kt`
- `.../bills_impl/presentation/NewBillState.kt` / `NewBillViewModel.kt` / `NewBillScreen.kt`
- `.../bills_impl/di/BillsModule.kt`
- `features/bills/bills-impl/src/commonTest/kotlin/com/rentzy/bills_impl/...` (fakes + tests)

**Modify:**
- `settings.gradle.kts` (include the two new modules)
- `libraries/database/.../entity/BillEntity.kt` (+`description`)
- `libraries/database/.../RentzyDatabase.kt` (version 2 + destructive fallback)
- `libraries/database/.../dao/BillDao.kt` (+queries)
- `libraries/database/.../dao/LeaseDao.kt` (+`activeLeases`, +`activeLeaseOptions`)
- `app/shared/.../di/AppModules.kt` (+`billsModule`)
- `app/shared/.../ui/RentzyApp.kt` (nav wiring + root refresh)
- Property: `property-impl` — update `WhatsAppLink` import in `UnitDetailScreen.kt` + its test; expose active `leaseId` on `UnitDetailState`/`UnitDetail`; enable "+ Tagihan".

---

## Task 1: Relocate WhatsAppLink to ktutil (shared, unblocks reuse)

**Files:**
- Create: `libraries/ktutil/src/commonMain/kotlin/com/rentzy/ktutil/share/WhatsAppLink.kt`
- Create: `libraries/ktutil/src/commonTest/kotlin/com/rentzy/ktutil/share/WhatsAppLinkTest.kt`
- Delete: `features/property/property-impl/src/commonMain/kotlin/com/rentzy/property_impl/util/WhatsAppLink.kt`
- Delete: `features/property/property-impl/src/commonTest/kotlin/com/rentzy/property_impl/util/WhatsAppLinkTest.kt`
- Modify: `features/property/property-impl/.../presentation/UnitDetailScreen.kt` (import)

- [ ] **Step 1: Create the moved util.** Copy the existing `WhatsAppLink` object verbatim into the new file, changing only the package to `com.rentzy.ktutil.share`:

```kotlin
package com.rentzy.ktutil.share

/** Builds `wa.me` deep links from a raw tenant phone number. Pure so it can be unit-tested;
 *  the screen opens the result via Compose `LocalUriHandler`. */
object WhatsAppLink {

    /** Reduces a phone string to bare digits and normalizes an Indonesian leading 0 to 62. */
    fun normalizeNumber(phone: String): String {
        val digits = phone.filter { it.isDigit() }
        return if (digits.startsWith("0")) "62" + digits.drop(1) else digits
    }

    /** `https://wa.me/<digits>?text=<url-encoded message>`. */
    fun build(phone: String, message: String): String {
        val number = normalizeNumber(phone)
        return "https://wa.me/$number?text=${encode(message)}"
    }

    private fun encode(text: String): String = buildString {
        for (ch in text) {
            val isUnreserved = ch.isLetterOrDigit() || ch == '-' || ch == '_' || ch == '.' || ch == '~'
            if (isUnreserved) {
                append(ch)
            } else {
                for (byte in ch.toString().encodeToByteArray()) {
                    append('%')
                    append(((byte.toInt() and 0xFF) shr 4).toString(16).uppercase())
                    append((byte.toInt() and 0x0F).toString(16).uppercase())
                }
            }
        }
    }
}
```

- [ ] **Step 2: Move the test.** Copy the old `WhatsAppLinkTest.kt` content into the new path, changing the package to `com.rentzy.ktutil.share` and the import of `WhatsAppLink` accordingly (the test body is unchanged). Then delete both old files.

Run: `git rm features/property/property-impl/src/commonMain/kotlin/com/rentzy/property_impl/util/WhatsAppLink.kt features/property/property-impl/src/commonTest/kotlin/com/rentzy/property_impl/util/WhatsAppLinkTest.kt`

- [ ] **Step 3: Update the Property import.** In `UnitDetailScreen.kt`, replace `import com.rentzy.property_impl.util.WhatsAppLink` with `import com.rentzy.ktutil.share.WhatsAppLink`.

Run: `grep -rn "property_impl.util.WhatsAppLink" features` — Expected: no matches.

- [ ] **Step 4: Verify ktutil test + property still compile.**

Run: `./gradlew :libraries:ktutil:testAndroidHostTest :features:property:property-impl:testAndroidHostTest`
Expected: BUILD SUCCESSFUL, WhatsAppLink tests pass in ktutil.

- [ ] **Step 5: Commit.**

```bash
git add -A
git commit -m "refactor(share): move WhatsAppLink from property-impl to ktutil"
```

---

## Task 2: Schema — add `description` to BillEntity + bump DB to v2

**Files:**
- Modify: `libraries/database/src/commonMain/kotlin/com/rentzy/database/entity/BillEntity.kt`
- Modify: `libraries/database/src/commonMain/kotlin/com/rentzy/database/RentzyDatabase.kt`

- [ ] **Step 1: Add the column.** Append a nullable `description` field (default null keeps every existing positional/named constructor call valid, incl. the seeder):

```kotlin
data class BillEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val leaseId: Long,
    val periodStart: LocalDate,
    val periodEnd: LocalDate,
    val dueDate: LocalDate,
    val amount: Double,
    val status: BillStatus = BillStatus.UNPAID,
    val source: BillSource = BillSource.AUTO,
    val description: String? = null,
)
```

- [ ] **Step 2: Bump the DB version + add destructive fallback.** In `RentzyDatabase.kt` change `version = 1` to `version = 2`, and add the fallback in `buildRentzyDatabase`:

```kotlin
fun buildRentzyDatabase(builder: RoomDatabase.Builder<RentzyDatabase>): RentzyDatabase =
    builder
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(platformIoDispatcher)
        .fallbackToDestructiveMigration(dropAllTables = true)
        .build()
```

(Also change `@Database(... version = 1 ...)` → `version = 2`.)

- [ ] **Step 3: Verify the schema compiles + regenerates.**

Run: `./gradlew :libraries:database:compileDebugKotlinAndroid`
Expected: BUILD SUCCESSFUL. (An updated `schemas/…/2.json` is generated because `exportSchema = true`; add it if produced.)

- [ ] **Step 4: Commit.**

```bash
git add -A
git commit -m "feat(db): add BillEntity.description; bump schema to v2 with destructive fallback"
```

---

## Task 3: Add DAO queries for bills list + generation

**Files:**
- Create: `libraries/database/src/commonMain/kotlin/com/rentzy/database/dao/BillListRow.kt`
- Create: `libraries/database/src/commonMain/kotlin/com/rentzy/database/dao/LeaseOptionRow.kt`
- Modify: `libraries/database/.../dao/BillDao.kt`
- Modify: `libraries/database/.../dao/LeaseDao.kt`

- [ ] **Step 1: Create the projection rows.**

`BillListRow.kt`:
```kotlin
package com.rentzy.database.dao

import com.rentzy.baseclass.domain.BillStatus
import kotlinx.datetime.LocalDate

/** One bills-list row joined to its lease's tenant + unit, with total paid. */
data class BillListRow(
    val billId: Long,
    val leaseId: Long,
    val tenantName: String,
    val unitLabel: String,
    val phone: String,
    val amount: Double,
    val paid: Double,
    val status: BillStatus,
    val periodStart: LocalDate,
    val dueDate: LocalDate,
    val description: String?,
)
```

`LeaseOptionRow.kt`:
```kotlin
package com.rentzy.database.dao

/** An active lease as a pickable option (tenant + unit) for the manual-bill form. */
data class LeaseOptionRow(
    val leaseId: Long,
    val tenantName: String,
    val unitLabel: String,
)
```

- [ ] **Step 2: Add BillDao queries.** Append inside `BillDao`:

```kotlin
    @Query(
        """
        SELECT b.id AS billId, b.leaseId AS leaseId, t.name AS tenantName, u.label AS unitLabel,
               t.phone AS phone, b.amount AS amount, COALESCE(SUM(p.amount), 0.0) AS paid,
               b.status AS status, b.periodStart AS periodStart, b.dueDate AS dueDate,
               b.description AS description
        FROM bills b
        JOIN leases l ON b.leaseId = l.id
        JOIN units u ON l.unitId = u.id
        JOIN tenants t ON l.tenantId = t.id
        LEFT JOIN payments p ON p.billId = b.id
        GROUP BY b.id
        ORDER BY b.dueDate ASC
        """,
    )
    fun observeBillListRows(): Flow<List<BillListRow>>

    @Query("SELECT * FROM bills WHERE leaseId = :leaseId")
    suspend fun forLease(leaseId: Long): List<BillEntity>

    @Query("SELECT * FROM bills WHERE status IN ('UNPAID','PARTIAL') AND dueDate < :today")
    suspend fun overdueUnpaid(today: String): List<BillEntity>
```

- [ ] **Step 3: Add LeaseDao queries.** Append inside `LeaseDao`:

```kotlin
    @Query("SELECT * FROM leases WHERE status = 'ACTIVE'")
    suspend fun activeLeases(): List<LeaseEntity>

    @Query(
        """
        SELECT l.id AS leaseId, t.name AS tenantName, u.label AS unitLabel
        FROM leases l
        JOIN units u ON l.unitId = u.id
        JOIN tenants t ON l.tenantId = t.id
        WHERE l.status = 'ACTIVE'
        ORDER BY t.name ASC
        """,
    )
    fun observeActiveLeaseOptions(): Flow<List<LeaseOptionRow>>
```

(Add `import com.rentzy.database.dao.LeaseOptionRow` is unnecessary — same package. `LocalDate` args are passed as `String` per the existing `dueDate <= :until` pattern; Room's `LocalDate` type converter handles the column, and callers format `today` via `.toString()` as elsewhere in this DAO.)

- [ ] **Step 4: Verify DAOs compile (KSP regenerates `_Impl`s).**

Run: `./gradlew :libraries:database:compileDebugKotlinAndroid`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 5: Commit.**

```bash
git add -A
git commit -m "feat(db): bills-list join query + active-lease queries for Tagihan"
```

---

## Task 4: Create bills-api module + read-models

**Files:**
- Modify: `settings.gradle.kts`
- Create: `features/bills/bills-api/build.gradle.kts`
- Create: `features/bills/bills-api/src/commonMain/kotlin/com/rentzy/bills_api/model/BillsReadModels.kt`

- [ ] **Step 1: Register the module.** In `settings.gradle.kts`, under `// --- Features ---`, add:

```kotlin
include(":features:bills:bills-api")
include(":features:bills:bills-impl")
```

- [ ] **Step 2: Create `bills-api/build.gradle.kts`** (copy of `property-api`'s, namespace changed):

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

- [ ] **Step 3: Create the read-models.** `BillsReadModels.kt` — note `BillListItem`/`PaymentTarget` carry raw `LocalDate`s (the screen formats them via `BillsStrings`, matching Property's `BillHistoryItem`):

```kotlin
package com.rentzy.bills_api.model

import com.rentzy.baseclass.domain.BillStatus
import kotlinx.datetime.LocalDate

/** Status filter chips on the bills list (Semua / Belum bayar / Sebagian / Telat). */
enum class BillFilter { ALL, UNPAID, PARTIAL, LATE }

/** How a payment was received. Stable keys; labels localized in BillsStrings. */
enum class PaymentMethod { CASH, TRANSFER, OTHER }

/** One row on the bills list (11). */
data class BillListItem(
    val id: Long,
    val leaseId: Long,
    val tenant: String,
    val unit: String,
    val phone: String,
    val amount: Double,
    val paid: Double,
    val status: BillStatus,
    val periodStart: LocalDate,
    val dueDate: LocalDate,
    val description: String?,
) {
    val remaining: Double get() = (amount - paid).coerceAtLeast(0.0)
    val actionable: Boolean get() = status != BillStatus.PAID
}

/** Drives the record-payment sheet (12). */
data class PaymentTarget(
    val billId: Long,
    val leaseId: Long,
    val tenant: String,
    val unit: String,
    val periodStart: LocalDate,
    val amount: Double,
    val alreadyPaid: Double,
) {
    val remaining: Double get() = (amount - alreadyPaid).coerceAtLeast(0.0)
}

/** An active lease pickable in the manual-bill form (13). */
data class LeaseOption(
    val leaseId: Long,
    val tenant: String,
    val unit: String,
)
```

- [ ] **Step 4: Verify it compiles.**

Run: `./gradlew :features:bills:bills-api:compileDebugKotlinAndroid`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 5: Commit.**

```bash
git add -A
git commit -m "feat(bills-api): read-models (BillListItem, PaymentTarget, LeaseOption, filters)"
```

---

## Task 5: Create bills-impl module skeleton

**Files:**
- Create: `features/bills/bills-impl/build.gradle.kts`

- [ ] **Step 1: Create `bills-impl/build.gradle.kts`** (copy of `property-impl`'s, `api` pointing at bills-api, namespace changed):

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
        namespace = "com.rentzy.bills_impl"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()
        compilerOptions {
            jvmTarget = JvmTarget.JVM_11
        }
        withHostTest {}
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":features:bills:bills-api"))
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

- [ ] **Step 2: Verify Gradle sees the module.**

Run: `./gradlew :features:bills:bills-impl:tasks --group=build > /dev/null && echo OK`
Expected: `OK` (module configures; no sources yet).

- [ ] **Step 3: Commit.**

```bash
git add -A
git commit -m "chore(bills-impl): module build config"
```

---

## Task 6: BillScheduleGenerator (pure) — TDD

The heart of the auto engine. Pure, no DAOs, fully unit-testable.

**Files:**
- Create: `features/bills/bills-impl/src/commonMain/kotlin/com/rentzy/bills_impl/domain/BillScheduleGenerator.kt`
- Test: `features/bills/bills-impl/src/commonTest/kotlin/com/rentzy/bills_impl/domain/BillScheduleGeneratorTest.kt`

- [ ] **Step 1: Write the failing test.**

```kotlin
package com.rentzy.bills_impl.domain

import com.rentzy.baseclass.domain.BillSource
import com.rentzy.baseclass.domain.BillStatus
import com.rentzy.baseclass.domain.BillingPeriod
import com.rentzy.baseclass.domain.LeaseStatus
import com.rentzy.database.entity.LeaseEntity
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BillScheduleGeneratorTest {

    private val gen = BillScheduleGenerator()

    private fun lease(
        id: Long = 1,
        start: LocalDate,
        period: BillingPeriod = BillingPeriod.MONTHLY,
        dueDay: Int = 5,
        rent: Double = 1_000_000.0,
        end: LocalDate? = null,
    ) = LeaseEntity(
        id = id, unitId = 1, tenantId = 1, startDate = start, endDate = end,
        rentAmount = rent, billingPeriod = period, dueDayOfPeriod = dueDay,
        status = LeaseStatus.ACTIVE,
    )

    @Test
    fun monthly_generates_one_bill_per_period_up_to_and_including_current() {
        val bills = gen.billsToGenerate(
            lease = lease(start = LocalDate(2026, 6, 1)),
            today = LocalDate(2026, 8, 15),
            existingPeriodStarts = emptySet(),
        )
        // Jun, Jul, Aug
        assertEquals(3, bills.size)
        assertEquals(listOf(LocalDate(2026, 6, 1), LocalDate(2026, 7, 1), LocalDate(2026, 8, 1)), bills.map { it.periodStart })
        val jun = bills.first()
        assertEquals(LocalDate(2026, 6, 5), jun.dueDate)            // dueDay applied
        assertEquals(LocalDate(2026, 6, 30), jun.periodEnd)         // period end = last day
        assertEquals(1_000_000.0, jun.amount)
        assertEquals(BillStatus.UNPAID, jun.status)
        assertEquals(BillSource.AUTO, jun.source)
        assertEquals(1L, jun.leaseId)
    }

    @Test
    fun skips_periods_that_already_have_a_bill() {
        val bills = gen.billsToGenerate(
            lease = lease(start = LocalDate(2026, 6, 1)),
            today = LocalDate(2026, 8, 15),
            existingPeriodStarts = setOf(LocalDate(2026, 6, 1), LocalDate(2026, 7, 1)),
        )
        assertEquals(listOf(LocalDate(2026, 8, 1)), bills.map { it.periodStart })
    }

    @Test
    fun due_day_is_clamped_to_month_length() {
        val bills = gen.billsToGenerate(
            lease = lease(start = LocalDate(2026, 2, 1), dueDay = 31),
            today = LocalDate(2026, 2, 10),
            existingPeriodStarts = emptySet(),
        )
        assertEquals(LocalDate(2026, 2, 28), bills.single().dueDate)
    }

    @Test
    fun yearly_steps_by_year() {
        val bills = gen.billsToGenerate(
            lease = lease(start = LocalDate(2024, 1, 10), period = BillingPeriod.YEARLY, dueDay = 10),
            today = LocalDate(2026, 6, 1),
            existingPeriodStarts = emptySet(),
        )
        assertEquals(listOf(LocalDate(2024, 1, 10), LocalDate(2025, 1, 10), LocalDate(2026, 1, 10)), bills.map { it.periodStart })
    }

    @Test
    fun custom_period_generates_nothing() {
        val bills = gen.billsToGenerate(
            lease = lease(start = LocalDate(2026, 1, 1), period = BillingPeriod.CUSTOM),
            today = LocalDate(2026, 8, 1),
            existingPeriodStarts = emptySet(),
        )
        assertTrue(bills.isEmpty())
    }

    @Test
    fun stops_at_lease_end_date() {
        val bills = gen.billsToGenerate(
            lease = lease(start = LocalDate(2026, 1, 1), end = LocalDate(2026, 3, 15)),
            today = LocalDate(2026, 8, 1),
            existingPeriodStarts = emptySet(),
        )
        assertEquals(listOf(LocalDate(2026, 1, 1), LocalDate(2026, 2, 1), LocalDate(2026, 3, 1)), bills.map { it.periodStart })
    }
}
```

- [ ] **Step 2: Run it to verify failure.**

Run: `./gradlew :features:bills:bills-impl:testAndroidHostTest --tests "*BillScheduleGeneratorTest*"`
Expected: FAIL — `BillScheduleGenerator` unresolved.

- [ ] **Step 3: Implement the generator.**

```kotlin
package com.rentzy.bills_impl.domain

import com.rentzy.baseclass.domain.BillSource
import com.rentzy.baseclass.domain.BillStatus
import com.rentzy.baseclass.domain.BillingPeriod
import com.rentzy.database.entity.BillEntity
import com.rentzy.database.entity.LeaseEntity
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/**
 * Pure derivation of the recurring rent bills a lease should have by [today].
 * MONTHLY steps by month, YEARLY by year; CUSTOM has no derivable interval and
 * yields nothing (manual bills only). Generation is bounded by the lease end date.
 */
class BillScheduleGenerator {

    fun billsToGenerate(
        lease: LeaseEntity,
        today: LocalDate,
        existingPeriodStarts: Set<LocalDate>,
    ): List<BillEntity> {
        val step: DateTimeUnit.DateBased = when (lease.billingPeriod) {
            BillingPeriod.MONTHLY -> DateTimeUnit.MONTH
            BillingPeriod.YEARLY -> DateTimeUnit.YEAR
            BillingPeriod.CUSTOM -> return emptyList()
        }
        val result = mutableListOf<BillEntity>()
        var periodStart = lease.startDate
        while (periodStart <= today && (lease.endDate == null || periodStart <= lease.endDate)) {
            val nextStart = periodStart.plus(1, step)
            if (periodStart !in existingPeriodStarts) {
                result += BillEntity(
                    leaseId = lease.id,
                    periodStart = periodStart,
                    periodEnd = nextStart.minus(1, DateTimeUnit.DAY),
                    dueDate = dueDateFor(periodStart, lease.dueDayOfPeriod),
                    amount = lease.rentAmount,
                    status = BillStatus.UNPAID,
                    source = BillSource.AUTO,
                    description = null,
                )
            }
            periodStart = nextStart
        }
        return result
    }

    private fun dueDateFor(periodStart: LocalDate, dueDay: Int): LocalDate {
        val lastDay = lastDayOfMonth(periodStart)
        val day = dueDay.coerceIn(1, lastDay)
        return LocalDate(periodStart.year, periodStart.monthNumber, day)
    }

    private fun lastDayOfMonth(d: LocalDate): Int {
        val firstOfMonth = LocalDate(d.year, d.monthNumber, 1)
        return firstOfMonth.plus(1, DateTimeUnit.MONTH).minus(1, DateTimeUnit.DAY).dayOfMonth
    }
}
```

- [ ] **Step 4: Run tests to verify they pass.**

Run: `./gradlew :features:bills:bills-impl:testAndroidHostTest --tests "*BillScheduleGeneratorTest*"`
Expected: PASS (6 tests).

- [ ] **Step 5: Commit.**

```bash
git add -A
git commit -m "feat(bills): pure BillScheduleGenerator with tests"
```

---

## Task 7: Test fakes for bills-impl

Shared fakes for repository/VM tests, mirroring Property's `FakeDaos.kt`. In-memory and mutation-recording so we can assert writes.

**Files:**
- Create: `features/bills/bills-impl/src/commonTest/kotlin/com/rentzy/bills_impl/data/FakeDaos.kt`

- [ ] **Step 1: Create the fakes.** These implement only the methods bills-impl uses; everything else throws `notUsed()`.

```kotlin
package com.rentzy.bills_impl.data

import com.rentzy.database.dao.BillDao
import com.rentzy.database.dao.BillListRow
import com.rentzy.database.dao.LeaseDao
import com.rentzy.database.dao.LeaseOptionRow
import com.rentzy.database.dao.PaymentDao
import com.rentzy.database.dao.UpcomingBillRow
import com.rentzy.database.entity.BillEntity
import com.rentzy.database.entity.LeaseEntity
import com.rentzy.database.entity.PaymentEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/** Records upserts and lets tests read them back. Backing bills are mutable so status recompute is observable. */
class FakeBillDao(
    initial: List<BillEntity> = emptyList(),
    private val listRows: List<BillListRow> = emptyList(),
) : BillDao {
    val bills = initial.associateBy { it.id }.toMutableMap()
    val upserts = mutableListOf<BillEntity>()
    private val rowsFlow = MutableStateFlow(listRows)

    override suspend fun upsert(bill: BillEntity): Long {
        upserts += bill
        val id = bill.id.takeIf { it != 0L } ?: ((bills.keys.maxOrNull() ?: 0L) + 1)
        bills[id] = bill.copy(id = id)
        return id
    }
    override suspend fun getById(id: Long): BillEntity? = bills[id]
    override suspend fun forLease(leaseId: Long): List<BillEntity> = bills.values.filter { it.leaseId == leaseId }
    override suspend fun overdueUnpaid(today: String): List<BillEntity> = emptyList()
    override fun observeBillListRows(): Flow<List<BillListRow>> = rowsFlow

    override fun observeAll(): Flow<List<BillEntity>> = notUsed()
    override fun observeByStatus(status: String): Flow<List<BillEntity>> = notUsed()
    override fun observeByLease(leaseId: Long): Flow<List<BillEntity>> = notUsed()
    override fun observeDueBefore(until: String): Flow<List<BillEntity>> = notUsed()
    override suspend fun totalOutstanding(): Double = notUsed()
    override suspend fun countOverdue(today: String): Int = notUsed()
    override suspend fun overdueAmount(today: String): Double = notUsed()
    override suspend fun upcomingWithTenantUnit(until: String, limit: Int): List<UpcomingBillRow> = notUsed()
    override suspend fun delete(bill: BillEntity) = notUsed()
    override suspend fun deleteAll() = notUsed()
}

class FakePaymentDao(
    private val paidByBill: MutableMap<Long, Double> = mutableMapOf(),
) : PaymentDao {
    val upserts = mutableListOf<PaymentEntity>()
    override suspend fun upsert(payment: PaymentEntity): Long {
        upserts += payment
        payment.billId?.let { paidByBill[it] = (paidByBill[it] ?: 0.0) + payment.amount }
        return 1L
    }
    override suspend fun totalPaidForBill(billId: Long): Double = paidByBill[billId] ?: 0.0
    override fun observeByBill(billId: Long): Flow<List<PaymentEntity>> = notUsed()
    override fun observeAll(): Flow<List<PaymentEntity>> = notUsed()
    override suspend fun totalIncomeBetween(start: String, end: String): Double = notUsed()
    override suspend fun getById(id: Long): PaymentEntity? = notUsed()
    override suspend fun delete(payment: PaymentEntity) = notUsed()
    override suspend fun deleteAll() = notUsed()
}

class FakeLeaseDao(
    private val active: List<LeaseEntity> = emptyList(),
    private val options: List<LeaseOptionRow> = emptyList(),
) : LeaseDao {
    private val optionsFlow = kotlinx.coroutines.flow.MutableStateFlow(options)
    override suspend fun activeLeases(): List<LeaseEntity> = active
    override fun observeActiveLeaseOptions(): Flow<List<LeaseOptionRow>> = optionsFlow
    override suspend fun getById(id: Long): LeaseEntity? = active.firstOrNull { it.id == id }
    override fun observeAll(): Flow<List<LeaseEntity>> = notUsed()
    override fun observeByUnit(unitId: Long): Flow<List<LeaseEntity>> = notUsed()
    override fun observeByTenant(tenantId: Long): Flow<List<LeaseEntity>> = notUsed()
    override fun observeExpiringBefore(until: String): Flow<List<LeaseEntity>> = notUsed()
    override suspend fun upsert(lease: LeaseEntity): Long = notUsed()
    override suspend fun delete(lease: LeaseEntity) = notUsed()
    override suspend fun deleteAll() = notUsed()
}

private fun notUsed(): Nothing = throw NotImplementedError("not used in this test")
```

- [ ] **Step 2: Verify it compiles against the real DAO interfaces.**

Run: `./gradlew :features:bills:bills-impl:compileDebugUnitTestKotlinAndroid` (or the module's host-test compile)
Expected: BUILD SUCCESSFUL. If a DAO method signature differs, align the fake to it.

- [ ] **Step 3: Commit.**

```bash
git add -A
git commit -m "test(bills): in-memory DAO fakes"
```

---

## Task 8: BillMapper + BillRepository — TDD

**Files:**
- Create: `.../bills_impl/data/BillMapper.kt`
- Create: `.../bills_impl/data/BillRepository.kt`
- Test: `.../commonTest/kotlin/com/rentzy/bills_impl/data/BillRepositoryTest.kt`

- [ ] **Step 1: Write the failing repository test** (covers mapping, payment recompute, manual bill, refresh generation).

```kotlin
package com.rentzy.bills_impl.data

import com.rentzy.baseclass.domain.BillSource
import com.rentzy.baseclass.domain.BillStatus
import com.rentzy.baseclass.domain.BillingPeriod
import com.rentzy.baseclass.domain.LeaseStatus
import com.rentzy.bills_api.model.PaymentMethod
import com.rentzy.bills_impl.domain.BillScheduleGenerator
import com.rentzy.database.dao.BillListRow
import com.rentzy.database.entity.BillEntity
import com.rentzy.database.entity.LeaseEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BillRepositoryTest {

    private fun repo(
        billDao: FakeBillDao = FakeBillDao(),
        paymentDao: FakePaymentDao = FakePaymentDao(),
        leaseDao: FakeLeaseDao = FakeLeaseDao(),
    ) = BillRepository(billDao, paymentDao, leaseDao, BillMapper(), BillScheduleGenerator())

    @Test
    fun maps_list_rows_to_items_with_remaining_and_actionable() = runTest {
        val row = BillListRow(
            billId = 7, leaseId = 1, tenantName = "Rudi", unitLabel = "A1", phone = "0812",
            amount = 850_000.0, paid = 450_000.0, status = BillStatus.PARTIAL,
            periodStart = LocalDate(2026, 8, 1), dueDate = LocalDate(2026, 8, 5), description = null,
        )
        val repo = repo(billDao = FakeBillDao(listRows = listOf(row)))
        val item = repo.observeBills().first().single()
        assertEquals(400_000.0, item.remaining)
        assertTrue(item.actionable)
        assertEquals("Rudi", item.tenant)
    }

    @Test
    fun record_partial_payment_sets_status_partial() = runTest {
        val bill = BillEntity(id = 7, leaseId = 1, periodStart = LocalDate(2026, 8, 1),
            periodEnd = LocalDate(2026, 8, 31), dueDate = LocalDate(2026, 8, 5), amount = 850_000.0,
            status = BillStatus.UNPAID)
        val billDao = FakeBillDao(initial = listOf(bill))
        val paymentDao = FakePaymentDao()
        val repo = repo(billDao, paymentDao)
        repo.recordPayment(billId = 7, amount = 450_000.0, date = LocalDate(2026, 8, 6),
            method = PaymentMethod.TRANSFER, note = null, today = LocalDate(2026, 8, 6))
        assertEquals(450_000.0, paymentDao.upserts.single().amount)
        assertEquals(BillStatus.PARTIAL, billDao.bills[7]!!.status)
    }

    @Test
    fun cumulative_full_payment_sets_status_paid() = runTest {
        val bill = BillEntity(id = 7, leaseId = 1, periodStart = LocalDate(2026, 8, 1),
            periodEnd = LocalDate(2026, 8, 31), dueDate = LocalDate(2026, 8, 5), amount = 850_000.0,
            status = BillStatus.PARTIAL)
        val billDao = FakeBillDao(initial = listOf(bill))
        val paymentDao = FakePaymentDao(mutableMapOf(7L to 450_000.0))
        val repo = repo(billDao, paymentDao)
        repo.recordPayment(7, 400_000.0, LocalDate(2026, 8, 7), PaymentMethod.CASH, null, LocalDate(2026, 8, 7))
        assertEquals(BillStatus.PAID, billDao.bills[7]!!.status)
    }

    @Test
    fun create_manual_bill_persists_manual_source_with_description() = runTest {
        val billDao = FakeBillDao()
        val repo = repo(billDao)
        repo.createManualBill(leaseId = 3, description = "Denda", amount = 150_000.0,
            dueDate = LocalDate(2026, 8, 25), periodStart = LocalDate(2026, 8, 1), periodEnd = LocalDate(2026, 8, 31))
        val saved = billDao.upserts.single()
        assertEquals(BillSource.MANUAL, saved.source)
        assertEquals("Denda", saved.description)
        assertEquals(BillStatus.UNPAID, saved.status)
    }

    @Test
    fun refresh_generates_missing_bills_for_active_leases() = runTest {
        val lease = LeaseEntity(id = 1, unitId = 1, tenantId = 1, startDate = LocalDate(2026, 6, 1),
            rentAmount = 1_000_000.0, billingPeriod = BillingPeriod.MONTHLY, dueDayOfPeriod = 5,
            status = LeaseStatus.ACTIVE)
        val billDao = FakeBillDao()
        val repo = repo(billDao, leaseDao = FakeLeaseDao(active = listOf(lease)))
        repo.refreshBills(today = LocalDate(2026, 8, 15))
        // Jun/Jul/Aug generated
        assertEquals(3, billDao.upserts.count { it.source == BillSource.AUTO })
    }

    @Test
    fun refresh_is_idempotent() = runTest {
        val lease = LeaseEntity(id = 1, unitId = 1, tenantId = 1, startDate = LocalDate(2026, 8, 1),
            rentAmount = 1_000_000.0, billingPeriod = BillingPeriod.MONTHLY, dueDayOfPeriod = 5,
            status = LeaseStatus.ACTIVE)
        val existing = BillEntity(id = 1, leaseId = 1, periodStart = LocalDate(2026, 8, 1),
            periodEnd = LocalDate(2026, 8, 31), dueDate = LocalDate(2026, 8, 5), amount = 1_000_000.0)
        val billDao = FakeBillDao(initial = listOf(existing))
        val repo = repo(billDao, leaseDao = FakeLeaseDao(active = listOf(lease)))
        repo.refreshBills(today = LocalDate(2026, 8, 15))
        assertTrue(billDao.upserts.none { it.source == BillSource.AUTO })
    }

    @Test
    fun payment_target_reads_amount_and_already_paid() = runTest {
        val bill = BillEntity(id = 7, leaseId = 1, periodStart = LocalDate(2026, 8, 1),
            periodEnd = LocalDate(2026, 8, 31), dueDate = LocalDate(2026, 8, 5), amount = 850_000.0)
        val lease = LeaseEntity(id = 1, unitId = 1, tenantId = 1, startDate = LocalDate(2026, 8, 1),
            rentAmount = 850_000.0, status = LeaseStatus.ACTIVE)
        val repo = repo(FakeBillDao(initial = listOf(bill)), FakePaymentDao(mutableMapOf(7L to 100_000.0)),
            FakeLeaseDao(active = listOf(lease)))
        // tenant/unit come from the list-row join in production; target uses bill+lease+paid only here
        val target = repo.getPaymentTarget(7)!!
        assertEquals(850_000.0, target.amount)
        assertEquals(100_000.0, target.alreadyPaid)
        assertEquals(750_000.0, target.remaining)
    }

    @Test
    fun payment_target_null_for_missing_bill() = runTest {
        assertNull(repo().getPaymentTarget(999))
    }
}
```

Note: `getPaymentTarget` needs tenant/unit for the sheet header. Source them from the list-row join keyed by billId (the sheet is always opened from a list item). In these tests the join list is empty, so tenant/unit fall back to empty strings — assertions above only check amounts. Production wiring passes the tapped `BillListItem`'s tenant/unit into the sheet VM directly (see Task 12), so the header is always populated; `getPaymentTarget` supplies amounts/paid.

- [ ] **Step 2: Run to verify failure.**

Run: `./gradlew :features:bills:bills-impl:testAndroidHostTest --tests "*BillRepositoryTest*"`
Expected: FAIL — `BillRepository`/`BillMapper` unresolved.

- [ ] **Step 3: Implement `BillMapper`.**

```kotlin
package com.rentzy.bills_impl.data

import com.rentzy.bills_api.model.BillListItem
import com.rentzy.database.dao.BillListRow

/** Pure entity/row → read-model conversions for the Bills feature. */
class BillMapper {
    fun toListItem(row: BillListRow): BillListItem = BillListItem(
        id = row.billId,
        leaseId = row.leaseId,
        tenant = row.tenantName,
        unit = row.unitLabel,
        phone = row.phone,
        amount = row.amount,
        paid = row.paid,
        status = row.status,
        periodStart = row.periodStart,
        dueDate = row.dueDate,
        description = row.description,
    )
}
```

- [ ] **Step 4: Implement `BillRepository`.**

```kotlin
package com.rentzy.bills_impl.data

import com.rentzy.baseclass.domain.BillSource
import com.rentzy.baseclass.domain.BillStatus
import com.rentzy.bills_api.model.BillListItem
import com.rentzy.bills_api.model.LeaseOption
import com.rentzy.bills_api.model.PaymentMethod
import com.rentzy.bills_api.model.PaymentTarget
import com.rentzy.bills_impl.domain.BillScheduleGenerator
import com.rentzy.database.dao.BillDao
import com.rentzy.database.dao.LeaseDao
import com.rentzy.database.dao.PaymentDao
import com.rentzy.database.entity.BillEntity
import com.rentzy.database.entity.PaymentEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate

class BillRepository(
    private val billDao: BillDao,
    private val paymentDao: PaymentDao,
    private val leaseDao: LeaseDao,
    private val mapper: BillMapper,
    private val generator: BillScheduleGenerator,
) {
    // ---- List (11) ----

    fun observeBills(): Flow<List<BillListItem>> =
        billDao.observeBillListRows().map { rows -> rows.map(mapper::toListItem) }

    fun observeLeaseOptions(): Flow<List<LeaseOption>> =
        leaseDao.observeActiveLeaseOptions().map { rows ->
            rows.map { LeaseOption(leaseId = it.leaseId, tenant = it.tenantName, unit = it.unitLabel) }
        }

    // ---- Record payment (12) ----

    suspend fun getPaymentTarget(billId: Long): PaymentTarget? {
        val bill = billDao.getById(billId) ?: return null
        val paid = paymentDao.totalPaidForBill(billId)
        val row = billDao.observeBillListRows().first().firstOrNull { it.billId == billId }
        return PaymentTarget(
            billId = bill.id,
            leaseId = bill.leaseId,
            tenant = row?.tenantName.orEmpty(),
            unit = row?.unitLabel.orEmpty(),
            periodStart = bill.periodStart,
            amount = bill.amount,
            alreadyPaid = paid,
        )
    }

    suspend fun recordPayment(
        billId: Long,
        amount: Double,
        date: LocalDate,
        method: PaymentMethod,
        note: String?,
        today: LocalDate,
    ) {
        val bill = billDao.getById(billId) ?: return
        paymentDao.upsert(
            PaymentEntity(
                leaseId = bill.leaseId,
                billId = billId,
                date = date,
                amount = amount,
                method = method.name,
                note = note,
            ),
        )
        val totalPaid = paymentDao.totalPaidForBill(billId)
        billDao.upsert(bill.copy(status = statusFor(totalPaid, bill.amount, bill.dueDate, today)))
    }

    private fun statusFor(paid: Double, amount: Double, dueDate: LocalDate, today: LocalDate): BillStatus = when {
        paid >= amount -> BillStatus.PAID
        paid > 0.0 -> BillStatus.PARTIAL
        dueDate < today -> BillStatus.LATE
        else -> BillStatus.UNPAID
    }

    // ---- Manual bill (13) ----

    suspend fun createManualBill(
        leaseId: Long,
        description: String?,
        amount: Double,
        dueDate: LocalDate,
        periodStart: LocalDate,
        periodEnd: LocalDate,
    ): Long = billDao.upsert(
        BillEntity(
            leaseId = leaseId,
            periodStart = periodStart,
            periodEnd = periodEnd,
            dueDate = dueDate,
            amount = amount,
            status = BillStatus.UNPAID,
            source = BillSource.MANUAL,
            description = description?.takeIf { it.isNotBlank() },
        ),
    )

    // ---- Auto engine ----

    suspend fun refreshBills(today: LocalDate) {
        for (lease in leaseDao.activeLeases()) {
            val existing = billDao.forLease(lease.id).map { it.periodStart }.toSet()
            generator.billsToGenerate(lease, today, existing).forEach { billDao.upsert(it) }
        }
        billDao.overdueUnpaid(today.toString()).forEach { bill ->
            billDao.upsert(bill.copy(status = BillStatus.LATE))
        }
    }
}
```

- [ ] **Step 5: Run tests to verify they pass.**

Run: `./gradlew :features:bills:bills-impl:testAndroidHostTest --tests "*BillRepositoryTest*"`
Expected: PASS (8 tests).

- [ ] **Step 6: Commit.**

```bash
git add -A
git commit -m "feat(bills): BillMapper + BillRepository (list, payment recompute, manual, refresh) with tests"
```

---

## Task 9: Use cases + Koin module

**Files:**
- Create: `.../bills_impl/domain/BillUseCases.kt`
- Create: `.../bills_impl/di/BillsModule.kt`

- [ ] **Step 1: Create the use cases.**

```kotlin
package com.rentzy.bills_impl.domain

import com.rentzy.baseclass.usecase.BaseUseCase
import com.rentzy.baseclass.usecase.NoParamUseCase
import com.rentzy.bills_api.model.BillListItem
import com.rentzy.bills_api.model.LeaseOption
import com.rentzy.bills_api.model.PaymentMethod
import com.rentzy.bills_api.model.PaymentTarget
import com.rentzy.bills_impl.data.BillRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn

/** Streams all bills joined to tenant/unit for the list (11). */
class ObserveBillsUseCase(private val repository: BillRepository) :
    NoParamUseCase<Flow<List<BillListItem>>>() {
    override suspend fun execute(): Flow<List<BillListItem>> = repository.observeBills()
}

/** Streams active leases for the manual-bill dropdown (13). */
class ObserveLeaseOptionsUseCase(private val repository: BillRepository) :
    NoParamUseCase<Flow<List<LeaseOption>>>() {
    override suspend fun execute(): Flow<List<LeaseOption>> = repository.observeLeaseOptions()
}

/** Loads amount/already-paid for the record-payment sheet (12). */
class GetPaymentTargetUseCase(private val repository: BillRepository) :
    BaseUseCase<Long, PaymentTarget?>() {
    override suspend fun execute(params: Long): PaymentTarget? = repository.getPaymentTarget(params)
}

/** Records a full/partial payment and recomputes the bill status. */
class RecordPaymentUseCase(private val repository: BillRepository) :
    BaseUseCase<RecordPaymentUseCase.Params, Unit>() {
    data class Params(
        val billId: Long,
        val amount: Double,
        val date: LocalDate,
        val method: PaymentMethod,
        val note: String?,
    )
    override suspend fun execute(params: Params) = repository.recordPayment(
        billId = params.billId, amount = params.amount, date = params.date,
        method = params.method, note = params.note,
        today = Clock.System.todayIn(TimeZone.currentSystemDefault()),
    )
}

/** Creates a manual one-off bill (13). */
class CreateManualBillUseCase(private val repository: BillRepository) :
    BaseUseCase<CreateManualBillUseCase.Params, Long>() {
    data class Params(
        val leaseId: Long,
        val description: String?,
        val amount: Double,
        val dueDate: LocalDate,
        val periodStart: LocalDate,
        val periodEnd: LocalDate,
    )
    override suspend fun execute(params: Params): Long = repository.createManualBill(
        leaseId = params.leaseId, description = params.description, amount = params.amount,
        dueDate = params.dueDate, periodStart = params.periodStart, periodEnd = params.periodEnd,
    )
}

/** Idempotently generates missing recurring bills + marks overdue bills LATE. */
class RefreshBillsUseCase(private val repository: BillRepository) : NoParamUseCase<Unit>() {
    override suspend fun execute() =
        repository.refreshBills(Clock.System.todayIn(TimeZone.currentSystemDefault()))
}
```

- [ ] **Step 2: Create the Koin module.**

```kotlin
package com.rentzy.bills_impl.di

import com.rentzy.bills_impl.data.BillMapper
import com.rentzy.bills_impl.data.BillRepository
import com.rentzy.bills_impl.domain.BillScheduleGenerator
import com.rentzy.bills_impl.domain.CreateManualBillUseCase
import com.rentzy.bills_impl.domain.GetPaymentTargetUseCase
import com.rentzy.bills_impl.domain.ObserveBillsUseCase
import com.rentzy.bills_impl.domain.ObserveLeaseOptionsUseCase
import com.rentzy.bills_impl.domain.RecordPaymentUseCase
import com.rentzy.bills_impl.domain.RefreshBillsUseCase
import com.rentzy.bills_impl.presentation.BillsListViewModel
import com.rentzy.bills_impl.presentation.NewBillViewModel
import com.rentzy.bills_impl.presentation.RecordPaymentViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val billsModule = module {
    single { BillMapper() }
    single { BillScheduleGenerator() }
    single {
        BillRepository(
            billDao = get(),
            paymentDao = get(),
            leaseDao = get(),
            mapper = get(),
            generator = get(),
        )
    }

    single { ObserveBillsUseCase(get()) }
    single { ObserveLeaseOptionsUseCase(get()) }
    single { GetPaymentTargetUseCase(get()) }
    single { RecordPaymentUseCase(get()) }
    single { CreateManualBillUseCase(get()) }
    single { RefreshBillsUseCase(get()) }

    viewModelOf(::BillsListViewModel)
    viewModel { (billId: Long) -> RecordPaymentViewModel(get(), get(), get(), billId) }
    viewModel { (leaseId: Long) -> NewBillViewModel(get(), get(), leaseId) }
}
```

(ViewModels referenced here are created in Tasks 11/13/14. If implementing strictly in order, this file will not compile until those exist — commit it together with Task 14's build check, or stub the VMs first.)

- [ ] **Step 3: Commit (compiles after Task 14).**

```bash
git add features/bills/bills-impl/src/commonMain/kotlin/com/rentzy/bills_impl/domain/BillUseCases.kt
git commit -m "feat(bills): use cases (observe/record/create/refresh)"
```

---

## Task 10: BillsStrings (EN/ID) + test

**Files:**
- Create: `.../bills_impl/presentation/BillsStrings.kt`
- Test: `.../commonTest/kotlin/com/rentzy/bills_impl/presentation/BillsStringsTest.kt`

- [ ] **Step 1: Write the failing test.**

```kotlin
package com.rentzy.bills_impl.presentation

import com.rentzy.baseclass.domain.AppLanguage
import com.rentzy.baseclass.domain.BillStatus
import com.rentzy.bills_api.model.BillFilter
import com.rentzy.bills_api.model.PaymentMethod
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class BillsStringsTest {
    @Test fun indonesian_labels() {
        val s = BillsStrings(AppLanguage.ID)
        assertEquals("Tagihan", s.title)
        assertEquals("Belum bayar", s.filterLabel(BillFilter.UNPAID))
        assertEquals("Telat", s.statusLabel(BillStatus.LATE))
        assertEquals("Transfer", s.methodLabel(PaymentMethod.TRANSFER))
        assertEquals("Catat bayar", s.recordPayment)
    }

    @Test fun english_labels() {
        val s = BillsStrings(AppLanguage.EN)
        assertEquals("Bills", s.title)
        assertEquals("Unpaid", s.filterLabel(BillFilter.UNPAID))
        assertEquals("Aug 2026", s.periodLabel(LocalDate(2026, 8, 1)))
    }
}
```

- [ ] **Step 2: Run to verify failure.**

Run: `./gradlew :features:bills:bills-impl:testAndroidHostTest --tests "*BillsStringsTest*"`
Expected: FAIL — `BillsStrings` unresolved.

- [ ] **Step 3: Implement `BillsStrings`** (mirrors `PropertyStrings`; reuses the same month abbreviations).

```kotlin
package com.rentzy.bills_impl.presentation

import com.rentzy.baseclass.domain.AppLanguage
import com.rentzy.baseclass.domain.BillStatus
import com.rentzy.bills_api.model.BillFilter
import com.rentzy.bills_api.model.PaymentMethod
import kotlinx.datetime.LocalDate

/** In-code EN/ID strings + date formatting for the Bills feature (mirrors PropertyStrings). */
class BillsStrings(private val lang: AppLanguage) {

    // Bills list (11)
    val title get() = t("Bills", "Tagihan")
    val emptyTitle get() = t("No bills yet", "Belum ada tagihan")
    val emptyBody get() = t("Bills appear here as they come due.", "Tagihan muncul di sini saat jatuh tempo.")
    val errorTitle get() = t("Couldn't load bills", "Gagal memuat tagihan")
    val recordPayment get() = t("Record payment", "Catat bayar")
    val newBill get() = t("New bill", "Tagihan baru")

    // Record payment (12)
    val recordPaymentTitle get() = t("Record payment", "Catat pembayaran")
    val amountPaid get() = t("Amount paid", "Jumlah dibayar")
    val dateLabel get() = t("DATE", "TANGGAL")
    val methodLabel get() = t("METHOD", "METODE")
    val remainingAfter get() = t("Remaining after payment", "Sisa setelah bayar")
    val savePayment get() = t("Save payment", "Simpan pembayaran")

    // New bill (13)
    val newBillTitle get() = t("New bill", "Tagihan baru")
    val fieldUnitLease get() = t("UNIT / LEASE", "UNIT / SEWA")
    val fieldDescription get() = t("DESCRIPTION", "DESKRIPSI")
    val fieldAmount get() = t("AMOUNT", "NOMINAL")
    val fieldDueDate get() = t("DUE DATE", "JATUH TEMPO")
    val fieldPeriod get() = t("PERIOD", "PERIODE")
    val manualBillToggle get() = t("One-off bill (manual)", "Tagihan sekali (manual)")
    val manualBillHint get() = t("Not part of the auto schedule", "Bukan bagian jadwal otomatis")
    val saveBill get() = t("Save bill", "Simpan tagihan")
    val selectLease get() = t("Select unit / lease", "Pilih unit / sewa")

    fun filterLabel(f: BillFilter) = when (f) {
        BillFilter.ALL -> t("All", "Semua")
        BillFilter.UNPAID -> t("Unpaid", "Belum bayar")
        BillFilter.PARTIAL -> t("Partial", "Sebagian")
        BillFilter.LATE -> t("Late", "Telat")
    }

    fun statusLabel(status: BillStatus) = when (status) {
        BillStatus.PAID -> t("Paid", "Lunas")
        BillStatus.PARTIAL -> t("Partial", "Sebagian")
        BillStatus.LATE -> t("Late", "Telat")
        BillStatus.UNPAID -> t("Unpaid", "Belum bayar")
    }

    fun methodLabel(m: PaymentMethod) = when (m) {
        PaymentMethod.CASH -> t("Cash", "Tunai")
        PaymentMethod.TRANSFER -> t("Transfer", "Transfer")
        PaymentMethod.OTHER -> t("Other", "Lainnya")
    }

    fun dueOn(date: LocalDate) = t("Due ${shortDate(date)}", "Jatuh tempo ${shortDate(date)}")
    fun remainingOf(amount: String) = t("Remaining of $amount", "Sisa dari $amount")
    fun periodLabel(date: LocalDate) = "${monthAbbr(date.monthNumber)} ${date.year}"
    fun shortDate(date: LocalDate) = "${date.dayOfMonth} ${monthAbbr(date.monthNumber)} ${date.year}"

    /** "tenant · unit · period" subtitle used on the sheet + list description line. */
    fun billSubtitle(tenant: String, unit: String, period: LocalDate) =
        "$tenant · $unit · ${periodLabel(period)}"

    private fun monthAbbr(month1to12: Int): String {
        val names = if (lang == AppLanguage.ID) ID_MONTHS else EN_MONTHS
        return names[(month1to12 - 1).coerceIn(0, 11)]
    }

    private fun t(en: String, id: String) = if (lang == AppLanguage.ID) id else en

    private companion object {
        val EN_MONTHS = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        val ID_MONTHS = listOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des")
    }
}
```

- [ ] **Step 4: Run tests to verify they pass.**

Run: `./gradlew :features:bills:bills-impl:testAndroidHostTest --tests "*BillsStringsTest*"`
Expected: PASS.

- [ ] **Step 5: Commit.**

```bash
git add -A
git commit -m "feat(bills): BillsStrings EN/ID with tests"
```

---

## Task 11: BillsListViewModel + State — TDD

**Files:**
- Create: `.../presentation/BillsListState.kt`
- Create: `.../presentation/BillsListViewModel.kt`
- Test: `.../commonTest/kotlin/com/rentzy/bills_impl/presentation/BillsListViewModelTest.kt`

- [ ] **Step 1: Create the state.**

```kotlin
package com.rentzy.bills_impl.presentation

import com.rentzy.baseclass.state.Resource
import com.rentzy.bills_api.model.BillFilter
import com.rentzy.bills_api.model.BillListItem

data class BillsListState(
    val items: Resource<List<BillListItem>> = Resource.Uninitialized,
    val filter: BillFilter = BillFilter.ALL,
) {
    /** The items visible under the active [filter]. */
    val visible: List<BillListItem>
        get() = (items as? Resource.Success)?.data?.let { list ->
            when (filter) {
                BillFilter.ALL -> list
                BillFilter.UNPAID -> list.filter { it.status == com.rentzy.baseclass.domain.BillStatus.UNPAID }
                BillFilter.PARTIAL -> list.filter { it.status == com.rentzy.baseclass.domain.BillStatus.PARTIAL }
                BillFilter.LATE -> list.filter { it.status == com.rentzy.baseclass.domain.BillStatus.LATE }
            }
        } ?: emptyList()
}
```

- [ ] **Step 2: Write the failing test.**

```kotlin
package com.rentzy.bills_impl.presentation

import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.baseclass.domain.BillStatus
import com.rentzy.baseclass.state.Resource
import com.rentzy.bills_api.model.BillFilter
import com.rentzy.bills_impl.data.BillMapper
import com.rentzy.bills_impl.data.BillRepository
import com.rentzy.bills_impl.data.FakeBillDao
import com.rentzy.bills_impl.data.FakeLeaseDao
import com.rentzy.bills_impl.data.FakePaymentDao
import com.rentzy.bills_impl.domain.BillScheduleGenerator
import com.rentzy.bills_impl.domain.ObserveBillsUseCase
import com.rentzy.bills_impl.domain.RefreshBillsUseCase
import com.rentzy.database.dao.BillListRow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BillsListViewModelTest {
    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = object : CoroutineDispatchers {
        override val main = testDispatcher
        override val io = testDispatcher
        override val default = testDispatcher
        override val unconfined = Dispatchers.Unconfined
    }

    private fun row(id: Long, status: BillStatus) = BillListRow(
        billId = id, leaseId = 1, tenantName = "T$id", unitLabel = "A$id", phone = "0812",
        amount = 100.0, paid = 0.0, status = status,
        periodStart = LocalDate(2026, 8, 1), dueDate = LocalDate(2026, 8, 5), description = null,
    )

    private fun vm(rows: List<BillListRow>): BillsListViewModel {
        val repo = BillRepository(FakeBillDao(listRows = rows), FakePaymentDao(), FakeLeaseDao(),
            BillMapper(), BillScheduleGenerator())
        return BillsListViewModel(dispatchers, ObserveBillsUseCase(repo), RefreshBillsUseCase(repo))
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test fun loads_bills_into_success() = runTest(testDispatcher) {
        val vm = vm(listOf(row(1, BillStatus.UNPAID), row(2, BillStatus.LATE)))
        advanceUntilIdle()
        assertTrue(vm.state.value.items is Resource.Success)
        assertEquals(2, vm.state.value.visible.size)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test fun filter_late_shows_only_late() = runTest(testDispatcher) {
        val vm = vm(listOf(row(1, BillStatus.UNPAID), row(2, BillStatus.LATE)))
        advanceUntilIdle()
        vm.onFilterChange(BillFilter.LATE)
        assertEquals(listOf(2L), vm.state.value.visible.map { it.id })
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test fun empty_yields_empty_state() = runTest(testDispatcher) {
        val vm = vm(emptyList())
        advanceUntilIdle()
        assertTrue(vm.state.value.items is Resource.Empty)
    }
}
```

- [ ] **Step 3: Run to verify failure.**

Run: `./gradlew :features:bills:bills-impl:testAndroidHostTest --tests "*BillsListViewModelTest*"`
Expected: FAIL — `BillsListViewModel` unresolved.

- [ ] **Step 4: Implement `BillsListViewModel`.** Refreshes on init (auto engine), then observes.

```kotlin
package com.rentzy.bills_impl.presentation

import androidx.lifecycle.viewModelScope
import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.baseclass.state.Resource
import com.rentzy.baseclass.viewmodel.BaseViewModel
import com.rentzy.bills_api.model.BillFilter
import com.rentzy.bills_impl.domain.ObserveBillsUseCase
import com.rentzy.bills_impl.domain.RefreshBillsUseCase
import kotlinx.coroutines.launch

class BillsListViewModel(
    private val dispatchers: CoroutineDispatchers,
    private val observeBills: ObserveBillsUseCase,
    private val refreshBills: RefreshBillsUseCase,
) : BaseViewModel<BillsListState>(BillsListState()) {

    init {
        viewModelScope.launch(dispatchers.io) { runCatching { refreshBills() } }
        observe()
    }

    private fun observe() {
        setState { copy(items = Resource.Loading) }
        viewModelScope.launch(dispatchers.io) {
            runCatching {
                observeBills().collect { list ->
                    setState { copy(items = if (list.isEmpty()) Resource.Empty else Resource.Success(list)) }
                }
            }.onFailure { error -> setState { copy(items = Resource.Error(error)) } }
        }
    }

    fun onFilterChange(filter: BillFilter) = setState { copy(filter = filter) }
}
```

- [ ] **Step 5: Run tests to verify they pass.**

Run: `./gradlew :features:bills:bills-impl:testAndroidHostTest --tests "*BillsListViewModelTest*"`
Expected: PASS (3 tests).

- [ ] **Step 6: Commit.**

```bash
git add -A
git commit -m "feat(bills): BillsListViewModel + filtering with tests"
```

---

## Task 12: RecordPaymentViewModel + State — TDD

**Files:**
- Create: `.../presentation/RecordPaymentState.kt`
- Create: `.../presentation/RecordPaymentViewModel.kt`
- Test: `.../commonTest/kotlin/com/rentzy/bills_impl/presentation/RecordPaymentViewModelTest.kt`

- [ ] **Step 1: Create the state.**

```kotlin
package com.rentzy.bills_impl.presentation

import com.rentzy.bills_api.model.PaymentMethod
import com.rentzy.bills_api.model.PaymentTarget

data class RecordPaymentState(
    val target: PaymentTarget? = null,
    val amountText: String = "",
    val method: PaymentMethod = PaymentMethod.TRANSFER,
    val isSaving: Boolean = false,
    val saved: Boolean = false,
) {
    val amount: Double get() = amountText.toDoubleOrNull() ?: 0.0
    val remainingAfter: Double
        get() = ((target?.remaining ?: 0.0) - amount).coerceAtLeast(0.0)
    val canSave: Boolean get() = target != null && amount > 0.0 && !isSaving
}
```

- [ ] **Step 2: Write the failing test.**

```kotlin
package com.rentzy.bills_impl.presentation

import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.baseclass.domain.BillStatus
import com.rentzy.baseclass.domain.LeaseStatus
import com.rentzy.bills_impl.data.BillMapper
import com.rentzy.bills_impl.data.BillRepository
import com.rentzy.bills_impl.data.FakeBillDao
import com.rentzy.bills_impl.data.FakeLeaseDao
import com.rentzy.bills_impl.data.FakePaymentDao
import com.rentzy.bills_impl.domain.BillScheduleGenerator
import com.rentzy.bills_impl.domain.GetPaymentTargetUseCase
import com.rentzy.bills_impl.domain.RecordPaymentUseCase
import com.rentzy.database.entity.BillEntity
import com.rentzy.database.entity.LeaseEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RecordPaymentViewModelTest {
    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = object : CoroutineDispatchers {
        override val main = testDispatcher; override val io = testDispatcher
        override val default = testDispatcher; override val unconfined = Dispatchers.Unconfined
    }

    private fun setup(): Pair<BillsRepoBundle, BillEntity> {
        val bill = BillEntity(id = 7, leaseId = 1, periodStart = LocalDate(2026, 8, 1),
            periodEnd = LocalDate(2026, 8, 31), dueDate = LocalDate(2026, 8, 5), amount = 850_000.0,
            status = BillStatus.UNPAID)
        val lease = LeaseEntity(id = 1, unitId = 1, tenantId = 1, startDate = LocalDate(2026, 8, 1),
            rentAmount = 850_000.0, status = LeaseStatus.ACTIVE)
        val billDao = FakeBillDao(initial = listOf(bill))
        val paymentDao = FakePaymentDao()
        val repo = BillRepository(billDao, paymentDao, FakeLeaseDao(active = listOf(lease)),
            BillMapper(), BillScheduleGenerator())
        return BillsRepoBundle(repo, billDao, paymentDao) to bill
    }

    class BillsRepoBundle(val repo: BillRepository, val billDao: FakeBillDao, val paymentDao: FakePaymentDao)

    private fun vm(b: BillsRepoBundle) = RecordPaymentViewModel(
        dispatchers, GetPaymentTargetUseCase(b.repo), RecordPaymentUseCase(b.repo), billId = 7,
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test fun loads_target_and_computes_remaining_after() = runTest(testDispatcher) {
        val (b, _) = setup()
        val vm = vm(b)
        advanceUntilIdle()
        vm.onAmountChange("450000")
        assertEquals(850_000.0, vm.state.value.target!!.amount)
        assertEquals(400_000.0, vm.state.value.remainingAfter)
        assertTrue(vm.state.value.canSave)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test fun save_records_payment_and_sets_saved() = runTest(testDispatcher) {
        val (b, _) = setup()
        val vm = vm(b)
        advanceUntilIdle()
        vm.onAmountChange("450000")
        vm.onSave()
        advanceUntilIdle()
        assertEquals(450_000.0, b.paymentDao.upserts.single().amount)
        assertEquals(BillStatus.PARTIAL, b.billDao.bills[7]!!.status)
        assertTrue(vm.state.value.saved)
    }
}
```

- [ ] **Step 3: Run to verify failure.**

Run: `./gradlew :features:bills:bills-impl:testAndroidHostTest --tests "*RecordPaymentViewModelTest*"`
Expected: FAIL — `RecordPaymentViewModel` unresolved.

- [ ] **Step 4: Implement `RecordPaymentViewModel`.**

```kotlin
package com.rentzy.bills_impl.presentation

import androidx.lifecycle.viewModelScope
import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.baseclass.viewmodel.BaseViewModel
import com.rentzy.bills_api.model.PaymentMethod
import com.rentzy.bills_impl.domain.GetPaymentTargetUseCase
import com.rentzy.bills_impl.domain.RecordPaymentUseCase
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn

class RecordPaymentViewModel(
    private val dispatchers: CoroutineDispatchers,
    private val getPaymentTarget: GetPaymentTargetUseCase,
    private val recordPayment: RecordPaymentUseCase,
    private val billId: Long,
) : BaseViewModel<RecordPaymentState>(RecordPaymentState()) {

    init {
        viewModelScope.launch(dispatchers.io) {
            getPaymentTarget(billId)?.let { target ->
                setState { copy(target = target, amountText = target.remaining.toLong().toString()) }
            }
        }
    }

    fun onAmountChange(value: String) = setState { copy(amountText = value.filter { it.isDigit() }) }
    fun onMethodChange(method: PaymentMethod) = setState { copy(method = method) }

    fun onSave() {
        if (!currentState.canSave) return
        setState { copy(isSaving = true) }
        viewModelScope.launch(dispatchers.io) {
            val s = currentState
            runCatching {
                recordPayment(
                    RecordPaymentUseCase.Params(
                        billId = billId,
                        amount = s.amount,
                        date = Clock.System.todayIn(TimeZone.currentSystemDefault()),
                        method = s.method,
                        note = null,
                    ),
                )
            }
            setState { copy(isSaving = false, saved = true) }
        }
    }
}
```

- [ ] **Step 5: Run tests to verify they pass.**

Run: `./gradlew :features:bills:bills-impl:testAndroidHostTest --tests "*RecordPaymentViewModelTest*"`
Expected: PASS (2 tests).

- [ ] **Step 6: Commit.**

```bash
git add -A
git commit -m "feat(bills): RecordPaymentViewModel with tests"
```

---

## Task 13: NewBillViewModel + State — TDD

**Files:**
- Create: `.../presentation/NewBillState.kt`
- Create: `.../presentation/NewBillViewModel.kt`
- Test: `.../commonTest/kotlin/com/rentzy/bills_impl/presentation/NewBillViewModelTest.kt`

- [ ] **Step 1: Create the state.**

```kotlin
package com.rentzy.bills_impl.presentation

import com.rentzy.bills_api.model.LeaseOption
import kotlinx.datetime.LocalDate

data class NewBillState(
    val leaseOptions: List<LeaseOption> = emptyList(),
    val leaseId: Long? = null,
    val description: String = "",
    val amountText: String = "",
    val dueDate: LocalDate? = null,
    val period: LocalDate? = null,   // first-of-month anchor for the billing period
    val isSaving: Boolean = false,
    val saved: Boolean = false,
) {
    val amount: Double get() = amountText.toDoubleOrNull() ?: 0.0
    val canSave: Boolean
        get() = leaseId != null && amount > 0.0 && dueDate != null && period != null && !isSaving
}
```

- [ ] **Step 2: Write the failing test.**

```kotlin
package com.rentzy.bills_impl.presentation

import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.baseclass.domain.BillSource
import com.rentzy.bills_impl.data.BillMapper
import com.rentzy.bills_impl.data.BillRepository
import com.rentzy.bills_impl.data.FakeBillDao
import com.rentzy.bills_impl.data.FakeLeaseDao
import com.rentzy.bills_impl.data.FakePaymentDao
import com.rentzy.bills_impl.domain.BillScheduleGenerator
import com.rentzy.bills_impl.domain.CreateManualBillUseCase
import com.rentzy.bills_impl.domain.ObserveLeaseOptionsUseCase
import com.rentzy.database.dao.LeaseOptionRow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class NewBillViewModelTest {
    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = object : CoroutineDispatchers {
        override val main = testDispatcher; override val io = testDispatcher
        override val default = testDispatcher; override val unconfined = Dispatchers.Unconfined
    }

    private fun vm(preselect: Long = 0L): Pair<NewBillViewModel, FakeBillDao> {
        val billDao = FakeBillDao()
        val repo = BillRepository(billDao, FakePaymentDao(),
            FakeLeaseDao(options = listOf(LeaseOptionRow(3, "Andi", "Ruko 2B"))),
            BillMapper(), BillScheduleGenerator())
        return NewBillViewModel(dispatchers, ObserveLeaseOptionsUseCase(repo),
            CreateManualBillUseCase(repo), preselectedLeaseId = preselect) to billDao
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test fun loads_lease_options() = runTest(testDispatcher) {
        val (vm, _) = vm()
        advanceUntilIdle()
        assertEquals(1, vm.state.value.leaseOptions.size)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test fun preselected_lease_is_applied() = runTest(testDispatcher) {
        val (vm, _) = vm(preselect = 3)
        advanceUntilIdle()
        assertEquals(3L, vm.state.value.leaseId)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test fun save_creates_manual_bill() = runTest(testDispatcher) {
        val (vm, billDao) = vm(preselect = 3)
        advanceUntilIdle()
        vm.onDescriptionChange("Denda")
        vm.onAmountChange("150000")
        vm.onDueDateChange(LocalDate(2026, 8, 25))
        vm.onPeriodChange(LocalDate(2026, 8, 1))
        vm.onSave()
        advanceUntilIdle()
        val saved = billDao.upserts.single()
        assertEquals(BillSource.MANUAL, saved.source)
        assertEquals("Denda", saved.description)
        assertEquals(LocalDate(2026, 8, 31), saved.periodEnd)
        assertTrue(vm.state.value.saved)
    }
}
```

- [ ] **Step 3: Run to verify failure.**

Run: `./gradlew :features:bills:bills-impl:testAndroidHostTest --tests "*NewBillViewModelTest*"`
Expected: FAIL — `NewBillViewModel` unresolved.

- [ ] **Step 4: Implement `NewBillViewModel`.** `periodEnd` is derived as the last day of the period month.

```kotlin
package com.rentzy.bills_impl.presentation

import androidx.lifecycle.viewModelScope
import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.baseclass.viewmodel.BaseViewModel
import com.rentzy.bills_impl.domain.CreateManualBillUseCase
import com.rentzy.bills_impl.domain.ObserveLeaseOptionsUseCase
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn

class NewBillViewModel(
    private val dispatchers: CoroutineDispatchers,
    private val observeLeaseOptions: ObserveLeaseOptionsUseCase,
    private val createManualBill: CreateManualBillUseCase,
    private val preselectedLeaseId: Long,
) : BaseViewModel<NewBillState>(NewBillState()) {

    init {
        val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
        setState { copy(dueDate = today, period = LocalDate(today.year, today.monthNumber, 1)) }
        if (preselectedLeaseId != 0L) setState { copy(leaseId = preselectedLeaseId) }
        viewModelScope.launch(dispatchers.io) {
            observeLeaseOptions().collect { options ->
                setState { copy(leaseOptions = options, leaseId = leaseId ?: options.firstOrNull()?.leaseId) }
            }
        }
    }

    fun onLeaseSelected(id: Long) = setState { copy(leaseId = id) }
    fun onDescriptionChange(value: String) = setState { copy(description = value) }
    fun onAmountChange(value: String) = setState { copy(amountText = value.filter { it.isDigit() }) }
    fun onDueDateChange(date: LocalDate) = setState { copy(dueDate = date) }
    fun onPeriodChange(monthAnchor: LocalDate) =
        setState { copy(period = LocalDate(monthAnchor.year, monthAnchor.monthNumber, 1)) }

    fun onSave() {
        val s = currentState
        if (!s.canSave) return
        val periodStart = s.period!!
        val periodEnd = periodStart.plus(1, DateTimeUnit.MONTH).minus(1, DateTimeUnit.DAY)
        setState { copy(isSaving = true) }
        viewModelScope.launch(dispatchers.io) {
            runCatching {
                createManualBill(
                    CreateManualBillUseCase.Params(
                        leaseId = s.leaseId!!,
                        description = s.description,
                        amount = s.amount,
                        dueDate = s.dueDate!!,
                        periodStart = periodStart,
                        periodEnd = periodEnd,
                    ),
                )
            }
            setState { copy(isSaving = false, saved = true) }
        }
    }
}
```

Note the constructor param is `preselectedLeaseId` — the Koin `NewBillViewModel` factory in Task 9 passes `leaseId` into this slot; keep the names aligned (update the module if you rename).

- [ ] **Step 5: Run tests to verify they pass.**

Run: `./gradlew :features:bills:bills-impl:testAndroidHostTest --tests "*NewBillViewModelTest*"`
Expected: PASS (3 tests).

- [ ] **Step 6: Commit.**

```bash
git add -A
git commit -m "feat(bills): NewBillViewModel with tests"
```

---

## Task 14: Screens (11 list, 12 sheet, 13 form) + wire Koin module

Now the Compose UI. These match `Rentzy.dc.html` screens 11/12/13 using existing design components. No new tests (UI); correctness is covered by the VM tests.

**Files:**
- Create: `.../presentation/BillsListScreen.kt`
- Create: `.../presentation/RecordPaymentSheet.kt`
- Create: `.../presentation/NewBillScreen.kt`
- (Task 9's `BillsModule.kt` now compiles.)

- [ ] **Step 1: BillsListScreen (11)** with the record-payment sheet hosted inside it. Reuses `RentzyBillRow`, `RentzyFilterChips`, `RentzyStatusChip`.

```kotlin
package com.rentzy.bills_impl.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rentzy.baseclass.domain.BillStatus
import com.rentzy.baseclass.state.Resource
import com.rentzy.bills_api.model.BillFilter
import com.rentzy.bills_api.model.BillListItem
import com.rentzy.design.component.RentzyEmptyState
import com.rentzy.design.component.RentzyFilterChips
import com.rentzy.design.component.RentzyIcons
import com.rentzy.design.component.RentzyLoading
import com.rentzy.design.theme.RentzyTheme
import com.rentzy.ktutil.format.formatCurrency
import com.rentzy.ktutil.share.WhatsAppLink
import com.rentzy.localstorage.SettingsStore
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun BillsListScreen(
    modifier: Modifier = Modifier,
    onNewBill: () -> Unit = {},
    viewModel: BillsListViewModel = koinViewModel(),
    settingsStore: SettingsStore = koinInject(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val language by settingsStore.language.collectAsStateWithLifecycle()
    val currency by settingsStore.currencyCode.collectAsStateWithLifecycle()
    val strings = BillsStrings(language)
    val tokens = RentzyTheme.tokens
    val uriHandler = LocalUriHandler.current

    var payingBill by remember { mutableStateOf<BillListItem?>(null) }

    Column(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(
            Modifier.fillMaxWidth().background(tokens.surfaceElevated)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(start = 22.dp, end = 22.dp, top = 10.dp, bottom = 14.dp),
        ) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Text(strings.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                Box(
                    Modifier.size(40.dp).clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primary).clickable(onClick = onNewBill),
                    contentAlignment = Alignment.Center,
                ) { Icon(RentzyIcons.Plus, strings.newBill, tint = Color.White, modifier = Modifier.size(22.dp)) }
            }
            Spacer(Modifier.height(14.dp))
            RentzyFilterChips(
                options = BillFilter.entries.map { strings.filterLabel(it) },
                selectedIndex = BillFilter.entries.indexOf(state.filter),
                onSelect = { i -> viewModel.onFilterChange(BillFilter.entries[i]) },
            )
        }

        when (val items = state.items) {
            Resource.Uninitialized, Resource.Loading -> RentzyLoading(Modifier.fillMaxSize())
            Resource.Empty -> RentzyEmptyState(strings.emptyTitle, strings.emptyBody, Modifier.fillMaxSize())
            is Resource.Error -> RentzyEmptyState(strings.errorTitle, items.throwable.message, Modifier.fillMaxSize())
            is Resource.Success -> LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(state.visible, key = { it.id }) { bill ->
                    BillCard(
                        bill = bill,
                        strings = strings,
                        currency = currency,
                        onRecord = { payingBill = bill },
                        onWhatsApp = {
                            val msg = strings.dueOn(bill.dueDate) + " — " + formatCurrency(bill.remaining, currency)
                            uriHandler.openUri(WhatsAppLink.build(bill.phone, msg))
                        },
                    )
                }
            }
        }
    }

    payingBill?.let { bill ->
        RecordPaymentSheet(
            billId = bill.id,
            tenant = bill.tenant,
            unit = bill.unit,
            periodStart = bill.periodStart,
            onDismiss = { payingBill = null },
        )
    }
}

@Composable
private fun BillCard(
    bill: BillListItem,
    strings: BillsStrings,
    currency: String,
    onRecord: () -> Unit,
    onWhatsApp: () -> Unit,
) {
    val tokens = RentzyTheme.tokens
    val accent = when (bill.status) {
        BillStatus.LATE -> MaterialTheme.colorScheme.error
        BillStatus.PARTIAL -> tokens.warning
        BillStatus.PAID -> tokens.success
        BillStatus.UNPAID -> MaterialTheme.colorScheme.primary
    }
    Column(
        Modifier.fillMaxWidth().clip(tokens.cardShape).background(tokens.surfaceElevated).padding(15.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(bill.tenant, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    bill.description ?: "${bill.unit} · ${strings.periodLabel(bill.periodStart)}",
                    style = MaterialTheme.typography.bodySmall, color = tokens.mutedText,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(formatCurrency(bill.amount, currency), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(4.dp))
                Text(
                    strings.statusLabel(bill.status),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold, color = accent,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(strings.dueOn(bill.dueDate), style = MaterialTheme.typography.labelMedium, color = accent, fontWeight = FontWeight.SemiBold)
        if (bill.actionable) {
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                Box(
                    Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(11.dp))
                        .background(tokens.primarySoft).clickable(onClick = onRecord),
                    contentAlignment = Alignment.Center,
                ) { Text(strings.recordPayment, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) }
                Box(
                    Modifier.size(44.dp, 40.dp).clip(RoundedCornerShape(11.dp))
                        .background(tokens.whatsAppGreen).clickable(onClick = onWhatsApp),
                    contentAlignment = Alignment.Center,
                ) { Icon(RentzyIcons.WhatsApp, "WhatsApp", tint = Color.White, modifier = Modifier.size(20.dp)) }
            }
        }
    }
}
```

Note: this references tokens `primarySoft`, `warning`, `whatsAppGreen` and icon `RentzyIcons.WhatsApp`. Verify these exist in `RentzyTheme.tokens` / `RentzyIcons` (WhatsApp icon + green were added for Property screen 07). If a token name differs, use the actual one (e.g. the pink used by Property's WhatsApp button) — check `libraries/design/.../theme/` and `RentzyIcons`.

- [ ] **Step 2: RecordPaymentSheet (12)** — Material3 `ModalBottomSheet`.

```kotlin
package com.rentzy.bills_impl.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rentzy.bills_api.model.PaymentMethod
import com.rentzy.design.theme.RentzyTheme
import com.rentzy.ktutil.format.formatCurrency
import com.rentzy.localstorage.SettingsStore
import kotlinx.datetime.LocalDate
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordPaymentSheet(
    billId: Long,
    tenant: String,
    unit: String,
    periodStart: LocalDate,
    onDismiss: () -> Unit,
    settingsStore: SettingsStore = koinInject(),
    viewModel: RecordPaymentViewModel = koinViewModel { parametersOf(billId) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val language by settingsStore.language.collectAsStateWithLifecycle()
    val currency by settingsStore.currencyCode.collectAsStateWithLifecycle()
    val strings = BillsStrings(language)
    val tokens = RentzyTheme.tokens
    val sheetState = rememberModalBottomSheetState()

    LaunchedEffect(state.saved) { if (state.saved) onDismiss() }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 28.dp)) {
            Text(strings.recordPaymentTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
            Text(strings.billSubtitle(tenant, unit, periodStart), style = MaterialTheme.typography.bodyMedium, color = tokens.mutedText)
            Spacer_(16)

            // Amount card
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(tokens.primarySoft).padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(strings.amountPaid, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Text(formatCurrency(state.amount, currency), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                state.target?.let { Text(strings.remainingOf(formatCurrency(it.remaining, currency)), style = MaterialTheme.typography.labelSmall, color = tokens.mutedText) }
            }
            Spacer_(16)

            // Amount stepper via a simple numeric input row (use the app's existing numeric field if present).
            NumericField(value = state.amountText, onChange = viewModel::onAmountChange, label = strings.amountPaid)
            Spacer_(12)

            // Method chips
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PaymentMethod.entries.forEach { m ->
                    val selected = state.method == m
                    Box(
                        Modifier.clip(RoundedCornerShape(999.dp))
                            .background(if (selected) MaterialTheme.colorScheme.primary else tokens.hairline)
                            .clickable { viewModel.onMethodChange(m) }.padding(horizontal = 14.dp, vertical = 8.dp),
                    ) { Text(strings.methodLabel(m), color = if (selected) Color.White else tokens.mutedText, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold) }
                }
            }
            Spacer_(14)

            state.target?.let {
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp)).background(MaterialTheme.colorScheme.background).padding(14.dp), Arrangement.SpaceBetween) {
                    Text(strings.remainingAfter, style = MaterialTheme.typography.bodyMedium, color = tokens.mutedText)
                    Text(formatCurrency(state.remainingAfter, currency), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = tokens.warning)
                }
            }
            Spacer_(18)

            Box(
                Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(16.dp))
                    .background(if (state.canSave) MaterialTheme.colorScheme.primary else tokens.hairline)
                    .clickable(enabled = state.canSave) { viewModel.onSave() },
                contentAlignment = Alignment.Center,
            ) { Text(strings.savePayment, color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall) }
        }
    }
}

@Composable private fun Spacer_(dp: Int) = androidx.compose.foundation.layout.Spacer(Modifier.height(dp.dp))
```

Note: `NumericField` is a small helper — reuse the app's existing labeled-field/numeric input from `libraries/design` if one exists (Property's unit form uses a currency field). If none is reusable, add a minimal `BasicTextField`-based numeric field local to this file. Verify against `libraries/design/.../component/` before writing a new one.

- [ ] **Step 3: NewBillScreen (13)** — full-screen form via `RentzyFormScaffold`.

```kotlin
package com.rentzy.bills_impl.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rentzy.design.component.RentzyFieldLabel
import com.rentzy.design.component.RentzyFormScaffold
import com.rentzy.localstorage.SettingsStore
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun NewBillScreen(
    leaseId: Long,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    settingsStore: SettingsStore = koinInject(),
    viewModel: NewBillViewModel = koinViewModel { parametersOf(leaseId) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val language by settingsStore.language.collectAsStateWithLifecycle()
    val strings = BillsStrings(language)

    LaunchedEffect(state.saved) { if (state.saved) onSaved() }

    RentzyFormScaffold(
        title = strings.newBillTitle,
        onBack = onBack,
        // The scaffold exposes a pinned primary button; wire its label/enabled/onClick per its
        // actual signature (see RentzyFormScaffold — Property's UnitFormScreen is the reference).
    ) {
        // UNIT / LEASE dropdown (reuse the dropdown used by the unit form's rental-type field)
        RentzyFieldLabel(strings.fieldUnitLease)
        LeaseDropdown(
            options = state.leaseOptions,
            selectedId = state.leaseId,
            placeholder = strings.selectLease,
            onSelected = viewModel::onLeaseSelected,
        )
        // DESCRIPTION
        RentzyFieldLabel(strings.fieldDescription)
        // reuse the app's labeled text field
        // AMOUNT (numeric) + DUE DATE (date field) + PERIOD (month field)
        // manual toggle: display-only (all bills from this screen are MANUAL)
        // Save via viewModel.onSave()
    }
}
```

This screen is intentionally sketched: fill the field rows using the **same design-system field components the unit form uses** (`UnitFormScreen.kt` is the reference for labeled fields, the dropdown, and the currency input). Add a `LeaseDropdown` composable mirroring the unit form's rental-type dropdown, listing `"${it.tenant} · ${it.unit}"`. Date/month pickers: reuse whatever the unit/lease forms use; if none exists yet, a read-only field pre-filled with today/current month (editable later) satisfies the DoD since due date + period default in the VM.

- [ ] **Step 4: Compile the module (screens + Koin module).**

Run: `./gradlew :features:bills:bills-impl:compileDebugKotlinAndroid`
Expected: BUILD SUCCESSFUL. Resolve any token/component name mismatches flagged above against the real `libraries/design` API.

- [ ] **Step 5: Commit.**

```bash
git add -A
git commit -m "feat(bills): screens 11/12/13 + Koin module"
```

---

## Task 15: Wire into the app (Koin graph + navigation + root refresh)

**Files:**
- Modify: `app/shared/.../di/AppModules.kt`
- Modify: `app/shared/.../ui/RentzyApp.kt`

- [ ] **Step 1: Register the Koin module.** In `AppModules.kt` add the import and list entry:

```kotlin
import com.rentzy.bills_impl.di.billsModule
// ...
val appModules: List<Module> = listOf(
    baseClassModule, databaseModule, platformDatabaseModule,
    localStorageModule, platformLocalStorageModule, platformModule,
    homeModule, propertyModule, billsModule,
)
```

- [ ] **Step 2: Add the app module's dependency on bills-impl.** In `app/shared/build.gradle.kts`, add `implementation(project(":features:bills:bills-impl"))` alongside the existing `property-impl` entry.

Run: `grep -n "property-impl" app/shared/build.gradle.kts` — mirror that line for bills-impl.

- [ ] **Step 3: Replace the TAGIHAN placeholder + add the billForm route + root refresh.** In `RentzyApp.kt`:

Replace the `TAGIHAN` composable body:
```kotlin
composable(RentzyDestination.TAGIHAN.route) {
    BillsListScreen(
        onNewBill = { navController.navigate("billForm?leaseId=0") },
    )
}
```

Add the pushed form route (next to the property form routes):
```kotlin
composable(
    route = "billForm?leaseId={leaseId}",
    arguments = listOf(navArgument("leaseId") { type = NavType.LongType; defaultValue = 0L }),
) { entry ->
    val leaseId = entry.arguments?.read { getLong("leaseId") } ?: 0L
    NewBillScreen(
        leaseId = leaseId,
        onBack = { navController.popBackStack() },
        onSaved = { navController.popBackStack() },
    )
}
```

Add imports: `com.rentzy.bills_impl.presentation.BillsListScreen`, `com.rentzy.bills_impl.presentation.NewBillScreen`.

Update Home wiring: `onNewBill = { navController.navigate("billForm?leaseId=0") }` (replace the current `switchTab(TAGIHAN)`); leave `onRecordPayment` / `onOpenBills` as `switchTab(RentzyDestination.TAGIHAN)`.

Add the root auto-refresh (idempotent) once, injecting the use case:
```kotlin
// inside RentzyRoot, add param:
refreshBills: RefreshBillsUseCase = koinInject(),
// ...and near the top of the composable body:
LaunchedEffect(Unit) { withContext(Dispatchers.Default) { runCatching { refreshBills() } } }
```
Imports: `com.rentzy.bills_impl.domain.RefreshBillsUseCase`, `androidx.compose.runtime.LaunchedEffect`, `kotlinx.coroutines.Dispatchers`, `kotlinx.coroutines.withContext`.

- [ ] **Step 4: Verify `billForm` hides the bottom bar.** It is not in `RentzyDestination.topLevel`, so the existing `showBottomBar` check already hides it — no change needed. Confirm by reading the `topLevelRoutes` logic.

- [ ] **Step 5: Build the Android app.**

Run: `./gradlew :app:androidApp:assembleDebug`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 6: Commit.**

```bash
git add -A
git commit -m "feat(app): wire Tagihan tab, billForm route, and root bill refresh"
```

---

## Task 16: Enable Property screen 07 "+ Tagihan"

**Files:**
- Modify: `features/property/property-api/.../model/PropertyReadModels.kt` (expose active leaseId)
- Modify: `features/property/property-impl/.../data/PropertyRepository.kt` (populate it)
- Modify: `features/property/property-impl/.../presentation/UnitDetailState.kt` / `UnitDetailScreen.kt`
- Modify: `app/shared/.../ui/RentzyApp.kt` (route the callback)

- [ ] **Step 1: Expose the active lease id.** In `UnitDetail` (PropertyReadModels.kt) add `val activeLeaseId: Long? = null`. In `PropertyRepository.getUnitDetail`, set `activeLeaseId = activeLease?.id` in the returned `UnitDetail(...)`.

- [ ] **Step 2: Surface it to the screen.** `UnitDetailState` already holds the `UnitDetail`; no state change needed beyond reading `detail.activeLeaseId`. Add an `onNewBill: (Long) -> Unit = {}` callback param to `UnitDetailScreen`, and change the disabled "+ Tagihan" button to enabled, calling `detail.activeLeaseId?.let(onNewBill)` (keep it disabled/greyed when `activeLeaseId == null`, i.e. vacant units).

- [ ] **Step 3: Route it.** In `RentzyApp.kt`, the `unitDetail/{unitId}` composable calls `UnitDetailScreen(...)`; add:
```kotlin
onNewBill = { leaseId -> navController.navigate("billForm?leaseId=$leaseId") },
```

- [ ] **Step 4: Update the UnitDetail test.** In `UnitDetailViewModelTest` / `PropertyRepositoryTest`, add an assertion that `activeLeaseId` equals the seeded active lease's id when the unit is occupied, and is null when vacant. (Follow the existing `getUnitDetail` test pattern.)

Run: `./gradlew :features:property:property-impl:testAndroidHostTest`
Expected: PASS.

- [ ] **Step 5: Build Android.**

Run: `./gradlew :app:androidApp:assembleDebug`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 6: Commit.**

```bash
git add -A
git commit -m "feat(property): enable screen 07 '+ Tagihan' -> billForm(active lease)"
```

---

## Task 17: Full verification (both targets + all tests)

- [ ] **Step 1: Run the whole bills test suite.**

Run: `./gradlew :features:bills:bills-impl:testAndroidHostTest`
Expected: PASS — generator (6), repository (8), strings (2), list VM (3), record-payment VM (2), new-bill VM (3).

- [ ] **Step 2: Run affected feature tests.**

Run: `./gradlew :features:property:property-impl:testAndroidHostTest :libraries:ktutil:testAndroidHostTest`
Expected: PASS.

- [ ] **Step 3: Compile the iOS target.**

Run: `./gradlew :app:shared:compileKotlinIosSimulatorArm64`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 4: Assemble the Android debug app.**

Run: `./gradlew :app:androidApp:assembleDebug`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 5: Manual smoke (optional, seeded data).** Launch the app, open *More* → seed sample data, open the **Tagihan** tab: bills list shows seeded late/upcoming bills; filters work; tapping **Catat bayar** opens the sheet and saving a partial payment flips the bill to *Sebagian*; **＋** opens the manual bill form and saving adds a bill; screen 07's **+ Tagihan** opens the form preselected to that unit's lease.

- [ ] **Step 6: Final commit (if any schema/lockfile updates remain).**

```bash
git add -A
git commit -m "chore(bills): verification pass — both targets compile, tests green" --allow-empty
```

---

## Self-review notes (author)

- **Spec coverage:** screens 11/12/13 → Tasks 14; auto engine → Tasks 6 + 8 + 11(refresh-on-load) + 15(root); payment recompute → Task 8/12; schema `description` → Task 2; WhatsAppLink move → Task 1; bills-api read-models → Task 4; nav + Home wiring → Task 15; screen-07 enable → Task 16; i18n → Task 10; tests → Tasks 6/8/10/11/12/13/16; DoD build checks → Task 17. All spec sections mapped.
- **CUSTOM skip** verified in generator test (Task 6) and honored by refresh (Task 8).
- **Type consistency:** `RecordPaymentUseCase.Params`, `CreateManualBillUseCase.Params`, `BillListItem`, `PaymentTarget`, `LeaseOption`, `BillFilter`, `PaymentMethod` names are used identically across api/impl/tests. VM ctor param `preselectedLeaseId` (Task 13) is fed by the Koin factory's `leaseId` slot (Task 9) — noted inline.
- **Design-system unknowns to verify during build** (flagged inline, not blockers): exact `RentzyTheme.tokens` names (`primarySoft`, `warning`, `whatsAppGreen`), `RentzyIcons.WhatsApp`, `RentzyFilterChips`/`RentzyFormScaffold`/`RentzyFieldLabel` signatures, and whether a reusable numeric/date field exists. Use `UnitFormScreen.kt` / Property screen 07 as the reference implementations.
