# Finance Report PDF Export (iOS + Android) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Export the monthly finance report as a branded A4 PDF on iOS and Android, then open a native preview with share/save.

**Architecture:** A pure common-code HTML builder (`FinanceReportHtml`) renders a `FinanceReport` (assembled from the existing `ReportSummary` + a new month ledger) to a self-contained HTML string. Each platform's `ReportExporter` renders that HTML to a paginated A4 PDF with its web engine (iOS: `WKWebView` + `UIPrintPageRenderer`; Android: `WebView` + `PrintDocumentAdapter` driven headlessly), and a `FilePreviewer` opens it (iOS: QuickLook; Android: `FileProvider` + `ACTION_VIEW`, share-sheet fallback). Platform implementations hop to the main thread themselves.

**Tech Stack:** Kotlin Multiplatform 2.3.21, Compose Multiplatform, Room KMP, Koin, kotlinx-datetime 0.7.1, WebKit/UIKit/QuickLook (iosMain), android.webkit/android.print/androidx.core FileProvider (androidMain).

**Spec:** `docs/superpowers/specs/2026-09-01-finance-pdf-export-design.md`. Visual reference: `docs/superpowers/specs/assets/rentzy-laporan-pdf.reference.html` + `rentzy-mark-white.svg`.

**Test command (this repo):** unit tests run on the iOS simulator target, e.g.
`./gradlew :features:finance:finance-impl:iosSimulatorArm64Test` and
`./gradlew :libraries:database:iosSimulatorArm64Test`. `./gradlew test` does NOT run them.
Compile checks: `compileKotlinIosSimulatorArm64` (iOS) and `compileAndroidMain` / `:app:androidApp:assembleDebug` (Android).

**Repo rules that apply (from `ai/README.md`):** both targets must compile after every task; no hardcoded user-facing strings (Finance uses `FinanceStrings` EN/ID); don't change versions in `libs.versions.toml`; no new Gradle plugins; fakes over mocks.

---

## File Structure

**Create:**
- `libraries/platform/src/commonMain/kotlin/com/rentzy/platform/FilePreviewer.kt` — preview contract.
- `libraries/platform/src/iosMain/kotlin/com/rentzy/platform/IosReportExporter.kt` — WKWebView → PDF.
- `libraries/platform/src/iosMain/kotlin/com/rentzy/platform/IosFilePreviewer.kt` — QuickLook.
- `libraries/platform/src/androidMain/kotlin/android/print/PdfPrintBridge.kt` — headless PrintDocumentAdapter driver (must live in package `android.print`).
- `libraries/platform/src/androidMain/kotlin/com/rentzy/platform/AndroidReportExporter.kt` — WebView → PDF.
- `libraries/platform/src/androidMain/kotlin/com/rentzy/platform/AndroidFilePreviewer.kt` — ACTION_VIEW + fallback.
- `libraries/platform/src/androidMain/kotlin/com/rentzy/platform/FileUris.kt` — FileProvider URI helper.
- `app/androidApp/src/main/res/xml/file_paths.xml` — FileProvider paths.
- `libraries/database/src/commonMain/kotlin/com/rentzy/database/dao/PaymentLedgerRow.kt` — income row projection.
- `libraries/database/src/commonTest/kotlin/com/rentzy/database/dao/PaymentDaoTest.kt`
- `features/finance/finance-impl/src/commonMain/kotlin/com/rentzy/finance_impl/data/FinanceReportHtml.kt` — pure HTML builder.
- `features/finance/finance-impl/src/commonMain/kotlin/com/rentzy/finance_impl/presentation/FinanceReportAssembler.kt` — pure merge/sort/labels.
- Tests: `finance_impl/data/LoadReportLedgerUseCaseTest.kt`, `finance_impl/data/FinanceReportHtmlTest.kt`, `finance_impl/presentation/FinanceReportAssemblerTest.kt`, `finance_impl/presentation/FakePlatform.kt`.

**Delete:**
- `libraries/platform/src/iosMain/kotlin/com/rentzy/platform/Stubs.ios.kt` (replaced by `IosReportExporter.kt`).

**Modify:**
- `libraries/platform/src/commonMain/kotlin/com/rentzy/platform/ReportExporter.kt` — new contract.
- `libraries/platform/src/androidMain/kotlin/com/rentzy/platform/Stubs.android.kt` — drop the exporter stub.
- `libraries/platform/src/androidMain/kotlin/com/rentzy/platform/AndroidSharer.kt` — implement `shareFile`.
- `libraries/platform/src/{androidMain,iosMain}/kotlin/com/rentzy/platform/di/PlatformModule.*.kt` — bindings.
- `libraries/platform/build.gradle.kts` — androidMain `androidx.core.ktx`.
- `app/androidApp/src/main/AndroidManifest.xml` — FileProvider.
- `libraries/database/src/commonMain/kotlin/com/rentzy/database/dao/PaymentDao.kt` — ledger queries.
- `features/{home,property,bills,finance}/…/commonTest/…/data/FakeDaos.kt` — new `PaymentDao` methods.
- `features/finance/finance-impl/build.gradle.kts` — depend on `:libraries:platform`.
- `finance_api/model/FinanceReadModels.kt` — ledger/report models.
- `finance_impl/data/FinanceRepository.kt`, `finance_impl/domain/FinanceUseCases.kt`, `finance_impl/di/FinanceModule.kt`.
- `finance_impl/presentation/{FinanceStrings,ReportsState,ReportsViewModel,ReportsSubScreen}.kt`.
- Tests: `FinanceStringsTest.kt`, `ReportsViewModelTest.kt`.

(`finance_api/…` and `finance_impl/…` are under `features/finance/finance-impl/src/commonMain/kotlin/com/rentzy/`; tests under `…/src/commonTest/kotlin/com/rentzy/`.)

---

## Task 1: Platform contract — ReportExporter takes HTML; add FilePreviewer (build stays green)

**Files:**
- Modify: `libraries/platform/src/commonMain/kotlin/com/rentzy/platform/ReportExporter.kt`
- Create: `libraries/platform/src/commonMain/kotlin/com/rentzy/platform/FilePreviewer.kt`
- Modify: `libraries/platform/src/androidMain/kotlin/com/rentzy/platform/Stubs.android.kt`
- Modify: `libraries/platform/src/iosMain/kotlin/com/rentzy/platform/Stubs.ios.kt`

- [ ] **Step 1: Replace `ReportExporter.kt` entirely** (drops `ReportDocument` and `exportXlsx`; nothing else references them — verify with `grep -rn "ReportDocument\|exportXlsx" --include='*.kt' features libraries app | grep -v /build/`):

```kotlin
package com.rentzy.platform

/**
 * Renders a finished HTML document (produced by the shared FinanceReportHtml builder) to an
 * A4 PDF. iOS uses WKWebView + UIPrintPageRenderer; Android uses WebView + PrintDocumentAdapter.
 * Implementations switch to the main thread themselves, so call from any dispatcher.
 */
interface ReportExporter {
    /** Renders [html] to a PDF named [fileName] in the app cache; returns its absolute path. */
    suspend fun exportPdf(fileName: String, html: String): String
}
```

- [ ] **Step 2: Create `FilePreviewer.kt`**

```kotlin
package com.rentzy.platform

/**
 * Presents a native preview for a generated document, with the platform's share/save actions
 * (iOS QuickLook; Android a PDF viewer app, falling back to the share sheet). Implementations
 * switch to the main thread themselves.
 */
interface FilePreviewer {
    /** Preview the file at [filePath]; [mimeType] e.g. "application/pdf". */
    suspend fun present(filePath: String, mimeType: String)
}
```

- [ ] **Step 3: Update the Android stub temporarily** (real impl in Task 10). In `Stubs.android.kt` replace the whole `AndroidReportExporter` class with:

```kotlin
class AndroidReportExporter : ReportExporter {
    override suspend fun exportPdf(fileName: String, html: String): String =
        throw NotImplementedError("Android PDF export lands in Task 10")
}
```

Also change the file's top KDoc first sentence from "Real implementations (PdfDocument / OOXML export) land during feature development." to "Real implementations land during feature development." (leave `AndroidNotifier` untouched).

- [ ] **Step 4: Update the iOS stub temporarily** (real impl in Task 9). Replace the body of `Stubs.ios.kt` after the package line with:

```kotlin
/** Placeholder until the WKWebView renderer lands (Task 9). */
class IosReportExporter : ReportExporter {
    override suspend fun exportPdf(fileName: String, html: String): String =
        throw NotImplementedError("iOS PDF export lands in Task 9")
}
```

- [ ] **Step 5: Verify both platforms compile**

Run: `./gradlew :libraries:platform:compileKotlinIosSimulatorArm64 :libraries:platform:compileAndroidMain`
Expected: BUILD SUCCESSFUL. (If `compileAndroidMain` is not a task name, run `./gradlew :libraries:platform:tasks --all | grep -i compile.*android` and use the Kotlin compile task it lists.)

- [ ] **Step 6: Commit**

```bash
git add libraries/platform
git commit -m "refactor(platform): ReportExporter renders HTML to PDF; add FilePreviewer contract"
```

---

## Task 2: Report data models (finance_api)

**Files:**
- Modify: `features/finance/finance-impl/src/commonMain/kotlin/com/rentzy/finance_api/model/FinanceReadModels.kt`

- [ ] **Step 1: Append to the end of the file**

```kotlin
/** One rent payment for the report PDF's cash-book table (payment → lease → unit + tenant). */
data class IncomeLedgerItem(
    val date: LocalDate,
    val amount: Double,
    val unitLabel: String,
    val tenantName: String,
    val note: String?,
)

/** Raw rows behind a report PDF for one month + property filter. */
data class ReportLedger(
    val expenses: List<ExpenseListItem>,
    val income: List<IncomeLedgerItem>,
    /** The filtered property's address; null for "all properties" or a blank address. */
    val propertyAddress: String?,
)

/** Whether a ledger line is money in or money out. */
enum class LedgerDirection { IN, OUT }

/** One row in the PDF's cash-book table. Labels are already localized by the assembler. */
data class LedgerEntry(
    val date: LocalDate,
    val description: String,
    val unitOrProperty: String,
    val category: String,
    val amount: Double,
    val direction: LedgerDirection,
)

/** Header/meta block of the report PDF. All fields already localized. */
data class FinanceReportMeta(
    val propertyName: String,      // a property's name, or "Seluruh properti"
    val propertyDetail: String?,   // address when a single property is filtered, else null
    val periodLabel: String,       // e.g. "Agustus 2026"
    val printedLabel: String,      // e.g. "1 Sep 2026 · 09.41"
    val transactionCount: Int,
)

/** Everything FinanceReportHtml needs to render one report. */
data class FinanceReport(
    val summary: ReportSummary,
    val entries: List<LedgerEntry>,
    val meta: FinanceReportMeta,
)
```

- [ ] **Step 2: Verify compile**

Run: `./gradlew :features:finance:finance-impl:compileKotlinIosSimulatorArm64`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 3: Commit**

```bash
git add features/finance/finance-impl/src/commonMain/kotlin/com/rentzy/finance_api/model/FinanceReadModels.kt
git commit -m "feat(finance): ledger + report models for PDF export"
```

---

## Task 3: PaymentDao income-ledger query (TDD, in-memory Room)

**Files:**
- Create: `libraries/database/src/commonMain/kotlin/com/rentzy/database/dao/PaymentLedgerRow.kt`
- Modify: `libraries/database/src/commonMain/kotlin/com/rentzy/database/dao/PaymentDao.kt`
- Test: `libraries/database/src/commonTest/kotlin/com/rentzy/database/dao/PaymentDaoTest.kt`
- Modify (fakes): `features/home/home-impl/src/commonTest/kotlin/com/rentzy/home_impl/data/FakeDaos.kt`, `features/property/property-impl/src/commonTest/kotlin/com/rentzy/property_impl/data/FakeDaos.kt`, `features/bills/bills-impl/src/commonTest/kotlin/com/rentzy/bills_impl/data/FakeDaos.kt`, `features/finance/finance-impl/src/commonTest/kotlin/com/rentzy/finance_impl/data/FakeDaos.kt`

- [ ] **Step 1: Write the failing test** — `PaymentDaoTest.kt` (same harness as `TenantDaoTest`):

```kotlin
package com.rentzy.database.dao

import com.rentzy.database.entity.LeaseEntity
import com.rentzy.database.entity.PaymentEntity
import com.rentzy.database.entity.PropertyEntity
import com.rentzy.database.entity.TenantEntity
import com.rentzy.database.entity.UnitEntity
import com.rentzy.database.newTestDatabase
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class PaymentDaoTest {

    @Test
    fun ledger_rows_join_unit_and_tenant_within_the_window_oldest_first() = runTest {
        val db = newTestDatabase()
        try {
            val propertyId = db.propertyDao().upsert(PropertyEntity(name = "Kos Melati"))
            val unitId = db.unitDao().upsert(UnitEntity(propertyId = propertyId, label = "Kamar A3"))
            val tenantId = db.tenantDao().upsert(TenantEntity(name = "Siti Rahayu"))
            val leaseId = db.leaseDao().upsert(
                LeaseEntity(unitId = unitId, tenantId = tenantId, startDate = LocalDate(2026, 8, 1), rentAmount = 850_000.0),
            )
            db.paymentDao().upsert(PaymentEntity(leaseId = leaseId, date = LocalDate(2026, 8, 20), amount = 850_000.0, note = "Sewa Agustus"))
            db.paymentDao().upsert(PaymentEntity(leaseId = leaseId, date = LocalDate(2026, 8, 2), amount = 50_000.0))
            // Outside the window — excluded.
            db.paymentDao().upsert(PaymentEntity(leaseId = leaseId, date = LocalDate(2026, 7, 20), amount = 100_000.0))

            val rows = db.paymentDao().ledgerBetween("2026-08-01", "2026-08-31")

            assertEquals(listOf(LocalDate(2026, 8, 2), LocalDate(2026, 8, 20)), rows.map { it.date })
            val row = rows.last()
            assertEquals(850_000.0, row.amount)
            assertEquals("Kamar A3", row.unitLabel)
            assertEquals("Siti Rahayu", row.tenantName)
            assertEquals("Sewa Agustus", row.note)
        } finally {
            db.close()
        }
    }

    @Test
    fun property_ledger_excludes_other_properties() = runTest {
        val db = newTestDatabase()
        try {
            val melati = db.propertyDao().upsert(PropertyEntity(name = "Kos Melati"))
            val mawar = db.propertyDao().upsert(PropertyEntity(name = "Kos Mawar"))
            val unitA = db.unitDao().upsert(UnitEntity(propertyId = melati, label = "A1"))
            val unitB = db.unitDao().upsert(UnitEntity(propertyId = mawar, label = "B1"))
            val tenant = db.tenantDao().upsert(TenantEntity(name = "Budi"))
            val leaseA = db.leaseDao().upsert(LeaseEntity(unitId = unitA, tenantId = tenant, startDate = LocalDate(2026, 8, 1), rentAmount = 1.0))
            val leaseB = db.leaseDao().upsert(LeaseEntity(unitId = unitB, tenantId = tenant, startDate = LocalDate(2026, 8, 1), rentAmount = 1.0))
            db.paymentDao().upsert(PaymentEntity(leaseId = leaseA, date = LocalDate(2026, 8, 5), amount = 100.0))
            db.paymentDao().upsert(PaymentEntity(leaseId = leaseB, date = LocalDate(2026, 8, 6), amount = 200.0))

            val rows = db.paymentDao().ledgerBetweenForProperty("2026-08-01", "2026-08-31", melati)

            assertEquals(listOf("A1"), rows.map { it.unitLabel })
        } finally {
            db.close()
        }
    }
}
```

- [ ] **Step 2: Run to verify it fails**

Run: `./gradlew :libraries:database:iosSimulatorArm64Test --tests "com.rentzy.database.dao.PaymentDaoTest"`
Expected: FAIL to compile — `ledgerBetween` / `ledgerBetweenForProperty` unresolved.

- [ ] **Step 3: Create `PaymentLedgerRow.kt`**

```kotlin
package com.rentzy.database.dao

import kotlinx.datetime.LocalDate

/** One income row for the finance report ledger: a payment joined to its unit + tenant. */
data class PaymentLedgerRow(
    val date: LocalDate,
    val amount: Double,
    val unitLabel: String,
    val tenantName: String,
    val note: String?,
)
```

- [ ] **Step 4: Add the queries inside `interface PaymentDao`** (after `totalIncomeBetweenForProperty`):

```kotlin
    @Query(
        "SELECT p.date AS date, p.amount AS amount, u.label AS unitLabel, " +
            "t.name AS tenantName, p.note AS note FROM payments p " +
            "JOIN leases l ON p.leaseId = l.id " +
            "JOIN units u ON l.unitId = u.id " +
            "JOIN tenants t ON l.tenantId = t.id " +
            "WHERE p.date BETWEEN :start AND :end ORDER BY p.date ASC, p.id ASC",
    )
    suspend fun ledgerBetween(start: String, end: String): List<PaymentLedgerRow>

    @Query(
        "SELECT p.date AS date, p.amount AS amount, u.label AS unitLabel, " +
            "t.name AS tenantName, p.note AS note FROM payments p " +
            "JOIN leases l ON p.leaseId = l.id " +
            "JOIN units u ON l.unitId = u.id " +
            "JOIN tenants t ON l.tenantId = t.id " +
            "WHERE u.propertyId = :propertyId AND p.date BETWEEN :start AND :end " +
            "ORDER BY p.date ASC, p.id ASC",
    )
    suspend fun ledgerBetweenForProperty(start: String, end: String, propertyId: Long): List<PaymentLedgerRow>
```

- [ ] **Step 5: Update every `PaymentDao` fake**

In the **home, property, bills** `FakeDaos.kt`, inside the class implementing `PaymentDao`, add (they don't exercise it):

```kotlin
    override suspend fun ledgerBetween(start: String, end: String): List<PaymentLedgerRow> = emptyList()
    override suspend fun ledgerBetweenForProperty(start: String, end: String, propertyId: Long): List<PaymentLedgerRow> = emptyList()
```

plus `import com.rentzy.database.dao.PaymentLedgerRow`.

In the **finance** `FakeDaos.kt`, change `FakePaymentDao` to take ledger rows (Task 4 uses them):

```kotlin
class FakePaymentDao(
    private val income: Double = 0.0,
    private val propertyIncome: Double = 0.0,
    private val ledger: List<PaymentLedgerRow> = emptyList(),
    private val propertyLedger: List<PaymentLedgerRow> = emptyList(),
) : PaymentDao {
    override suspend fun totalIncomeBetween(start: String, end: String): Double = income
    override suspend fun totalIncomeBetweenForProperty(start: String, end: String, propertyId: Long): Double =
        propertyIncome
    override suspend fun ledgerBetween(start: String, end: String): List<PaymentLedgerRow> = ledger
    override suspend fun ledgerBetweenForProperty(start: String, end: String, propertyId: Long): List<PaymentLedgerRow> =
        propertyLedger

    // …existing notUsed() overrides unchanged…
}
```

plus `import com.rentzy.database.dao.PaymentLedgerRow`. Then check nothing else implements it: `grep -rln ": PaymentDao" --include='*.kt' features libraries app | grep -v /build/` → only the four fakes.

- [ ] **Step 6: Run the DAO test + compile the other feature test sources**

Run: `./gradlew :libraries:database:iosSimulatorArm64Test --tests "com.rentzy.database.dao.PaymentDaoTest" :features:home:home-impl:iosSimulatorArm64Test :features:property:property-impl:iosSimulatorArm64Test :features:bills:bills-impl:iosSimulatorArm64Test :features:finance:finance-impl:iosSimulatorArm64Test`
Expected: all PASS.

- [ ] **Step 7: Commit**

```bash
git add libraries/database features/home features/property features/bills features/finance
git commit -m "feat(db): payment ledger query (income rows with unit + tenant)"
```

---

## Task 4: Repository + LoadReportLedgerUseCase (TDD)

**Files:**
- Modify: `features/finance/finance-impl/src/commonMain/kotlin/com/rentzy/finance_impl/data/FinanceRepository.kt`
- Modify: `features/finance/finance-impl/src/commonMain/kotlin/com/rentzy/finance_impl/domain/FinanceUseCases.kt`
- Modify: `features/finance/finance-impl/src/commonMain/kotlin/com/rentzy/finance_impl/di/FinanceModule.kt`
- Test: `features/finance/finance-impl/src/commonTest/kotlin/com/rentzy/finance_impl/data/LoadReportLedgerUseCaseTest.kt`

- [ ] **Step 1: Write the failing test**

```kotlin
package com.rentzy.finance_impl.data

import com.rentzy.database.dao.PaymentLedgerRow
import com.rentzy.database.entity.ExpenseEntity
import com.rentzy.database.entity.PropertyEntity
import com.rentzy.finance_api.model.ExpenseCategory
import com.rentzy.finance_api.model.ReportRange
import com.rentzy.finance_impl.domain.LoadReportLedgerUseCase
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LoadReportLedgerUseCaseTest {

    private val properties = listOf(
        PropertyEntity(id = 1, name = "Kos Melati", address = "Jl. Melati No. 14"),
        PropertyEntity(id = 2, name = "Kos Mawar", address = ""),
    )
    private val expenses = listOf(
        ExpenseEntity(id = 10, propertyId = 1, category = "UTILITIES", amount = 640_000.0, date = LocalDate(2026, 8, 4)),
        ExpenseEntity(id = 11, propertyId = 2, category = "TAX", amount = 100_000.0, date = LocalDate(2026, 8, 5)),
        ExpenseEntity(id = 12, propertyId = null, category = "Kebersihan", amount = 50_000.0, date = LocalDate(2026, 8, 6)),
    )
    private val allRow = PaymentLedgerRow(LocalDate(2026, 8, 20), 850_000.0, "Kamar A3", "Siti", "Sewa Agustus")
    private val melatiRow = PaymentLedgerRow(LocalDate(2026, 8, 21), 900_000.0, "Kamar B1", "Budi", null)

    private fun useCase() = LoadReportLedgerUseCase(
        FinanceRepository(
            expenseDao = FakeExpenseDao(monthExpenses = expenses),
            paymentDao = FakePaymentDao(ledger = listOf(allRow), propertyLedger = listOf(melatiRow)),
            propertyDao = FakePropertyDao(properties),
            mapper = ExpenseMapper(),
            reportBuilder = ReportBuilder(),
        ),
    )

    @Test
    fun all_properties_returns_every_expense_and_income_row_and_no_address() = runTest {
        val ledger = useCase()(LoadReportLedgerUseCase.Params(ReportRange(2026, 8), propertyId = null))

        assertEquals(listOf(10L, 11L, 12L), ledger.expenses.map { it.id }.sorted())
        assertEquals("Kos Melati", ledger.expenses.first { it.id == 10L }.propertyName)
        assertEquals(ExpenseCategory.UTILITIES, ledger.expenses.first { it.id == 10L }.category)
        assertEquals(listOf("Kamar A3"), ledger.income.map { it.unitLabel })
        assertEquals("Sewa Agustus", ledger.income.single().note)
        assertNull(ledger.propertyAddress)
    }

    @Test
    fun a_selected_property_narrows_expenses_and_income_and_carries_its_address() = runTest {
        val ledger = useCase()(LoadReportLedgerUseCase.Params(ReportRange(2026, 8), propertyId = 1))

        assertEquals(listOf(10L), ledger.expenses.map { it.id })
        assertEquals(listOf("Kamar B1"), ledger.income.map { it.unitLabel })
        assertEquals("Jl. Melati No. 14", ledger.propertyAddress)
    }

    @Test
    fun a_blank_property_address_becomes_null() = runTest {
        val ledger = useCase()(LoadReportLedgerUseCase.Params(ReportRange(2026, 8), propertyId = 2))
        assertNull(ledger.propertyAddress)
    }
}
```

Note: `PropertyEntity`'s fields are `id, name, address, notes` and `ExpenseEntity`'s are `id, propertyId, category, amount, date, note` — confirmed against `libraries/database/.../entity/`.

- [ ] **Step 2: Run to verify it fails**

Run: `./gradlew :features:finance:finance-impl:iosSimulatorArm64Test --tests "*LoadReportLedgerUseCaseTest*"`
Expected: FAIL to compile — `LoadReportLedgerUseCase` unresolved.

- [ ] **Step 3: Add repository methods** — in `FinanceRepository`, add a new section after `buildReport`:

```kotlin
    // ---- Report PDF ledger ----

    /** Month expenses + rent payments (and the property's address) behind the report PDF.
     *  A selected property keeps only its own expenses — the same rule as
     *  totalExpenseBetweenForProperty — so the PDF table agrees with the totals. */
    suspend fun loadReportLedger(range: ReportRange, propertyId: Long?): ReportLedger {
        val (start, end) = FinanceDates.monthBounds(range)
        val s = start.toString()
        val e = end.toString()
        val properties = propertyDao.observeAll().first()
        val names = properties.associate { it.id to it.name }
        val expenses = expenseDao.observeBetween(s, e).first()
            .filter { propertyId == null || it.propertyId == propertyId }
            .map { mapper.toListItem(it, it.propertyId?.let(names::get)) }
        val incomeRows = if (propertyId == null) {
            paymentDao.ledgerBetween(s, e)
        } else {
            paymentDao.ledgerBetweenForProperty(s, e, propertyId)
        }
        val income = incomeRows.map { IncomeLedgerItem(it.date, it.amount, it.unitLabel, it.tenantName, it.note) }
        val address = propertyId?.let { id -> properties.firstOrNull { it.id == id }?.address?.takeIf { it.isNotBlank() } }
        return ReportLedger(expenses = expenses, income = income, propertyAddress = address)
    }
```

Add imports: `com.rentzy.finance_api.model.IncomeLedgerItem`, `com.rentzy.finance_api.model.ReportLedger`, `kotlinx.coroutines.flow.first`.

- [ ] **Step 4: Add the use case** — append to `FinanceUseCases.kt`:

```kotlin
/** Loads the month's expense + rent-payment rows behind the report PDF (15). */
class LoadReportLedgerUseCase(private val repository: FinanceRepository) :
    BaseUseCase<LoadReportLedgerUseCase.Params, ReportLedger>() {
    data class Params(val range: ReportRange, val propertyId: Long?)
    override suspend fun execute(params: LoadReportLedgerUseCase.Params): ReportLedger =
        repository.loadReportLedger(params.range, params.propertyId)
}
```

Add import `com.rentzy.finance_api.model.ReportLedger`.

- [ ] **Step 5: Register it in `FinanceModule.kt`** — after `single { BuildReportUseCase(get()) }` add `single { LoadReportLedgerUseCase(get()) }` and the import `com.rentzy.finance_impl.domain.LoadReportLedgerUseCase`.

- [ ] **Step 6: Run to verify it passes**

Run: `./gradlew :features:finance:finance-impl:iosSimulatorArm64Test --tests "*LoadReportLedgerUseCaseTest*"`
Expected: PASS (3 tests).

- [ ] **Step 7: Commit**

```bash
git add features/finance/finance-impl
git commit -m "feat(finance): load the month ledger (expenses + rent payments) for the report PDF"
```

---

## Task 5: FinanceStrings — PDF labels and date formatting (TDD)

**Files:**
- Modify: `features/finance/finance-impl/src/commonMain/kotlin/com/rentzy/finance_impl/presentation/FinanceStrings.kt`
- Test: `features/finance/finance-impl/src/commonTest/kotlin/com/rentzy/finance_impl/presentation/FinanceStringsTest.kt`

- [ ] **Step 1: Write the failing tests** — append inside `class FinanceStringsTest` (add imports `com.rentzy.finance_api.model.ReportRange`, `kotlinx.datetime.LocalDate`, `kotlinx.datetime.LocalDateTime`):

```kotlin
    @Test fun short_date_and_printed_timestamp_localize() {
        val id = FinanceStrings(AppLanguage.ID)
        val en = FinanceStrings(AppLanguage.EN)
        assertEquals("04 Agu", id.shortDate(LocalDate(2026, 8, 4)))
        assertEquals("04 Aug", en.shortDate(LocalDate(2026, 8, 4)))
        assertEquals("1 Sep 2026 · 09.05", id.printedAt(LocalDateTime(2026, 9, 1, 9, 5)))
        assertEquals("1 Sep 2026 · 09:05", en.printedAt(LocalDateTime(2026, 9, 1, 9, 5)))
    }

    @Test fun transaction_count_and_file_name() {
        val id = FinanceStrings(AppLanguage.ID)
        val en = FinanceStrings(AppLanguage.EN)
        assertEquals("3 transaksi", id.pdfTransactionCount(3))
        assertEquals("1 transaction", en.pdfTransactionCount(1))
        assertEquals("3 transactions", en.pdfTransactionCount(3))
        assertEquals("Rentzy-Laporan-2026-08.pdf", id.reportFileName(ReportRange(2026, 8)))
        assertEquals("Rentzy-Report-2026-12.pdf", en.reportFileName(ReportRange(2026, 12)))
    }
```

- [ ] **Step 2: Run to verify it fails**

Run: `./gradlew :features:finance:finance-impl:iosSimulatorArm64Test --tests "*FinanceStringsTest*"`
Expected: FAIL to compile — `shortDate`, `printedAt`, `pdfTransactionCount`, `reportFileName` unresolved.

- [ ] **Step 3: Implement** — in `FinanceStrings.kt`:

(a) Leave `exportExcel`, `shareReport` and `comingSoon` in place for now — `ReportsSubScreen` still uses them; Task 11 Step 3 removes them. Add right after the `// Reports (15)` block:

```kotlin
    val generatingPdf get() = t("Preparing PDF…", "Menyiapkan PDF…")
    val exportFailed get() = t("Couldn't create the PDF. Please try again.", "Gagal membuat PDF. Coba lagi.")

    // Report PDF (15) — labels inside the exported document
    val allPropertiesLong get() = t("All properties", "Seluruh properti")
    val rentPayment get() = t("Rent payment", "Pembayaran sewa")
    val rentCategory get() = t("Rent", "Sewa")
    val pdfTagline get() = t("Manage your rentals", "Kelola sewaan Anda")
    val pdfTitle get() = t("FINANCIAL REPORT", "LAPORAN KEUANGAN")
    val pdfPeriod get() = t("Period", "Periode")
    val pdfPrinted get() = t("Printed", "Dicetak")
    val pdfPeriodCaps get() = t("PERIOD", "PERIODE")
    val pdfPrintedCaps get() = t("PRINTED", "DICETAK")
    val pdfTotalIn get() = t("TOTAL MONEY IN", "TOTAL UANG MASUK")
    val pdfTotalOut get() = t("TOTAL MONEY OUT", "TOTAL UANG KELUAR")
    val pdfNet get() = t("NET PROFIT", "LABA BERSIH")
    val pdfDetails get() = t("TRANSACTION DETAILS", "DETAIL CATATAN KELUAR MASUK UANG")
    val pdfColDescription get() = t("DESCRIPTION", "KETERANGAN")
    val pdfColUnit get() = t("UNIT / TENANT", "UNIT / PENYEWA")
    val pdfColIn get() = t("IN", "MASUK")
    val pdfColOut get() = t("OUT", "KELUAR")
    val pdfTotal get() = t("TOTAL", "TOTAL")
    val pdfNoTransactions get() = t("No transactions this month", "Tidak ada transaksi bulan ini")
    val pdfNotesTitle get() = t("NOTES", "CATATAN")
    fun pdfNotes(currencyCode: String) = t(
        "Amounts in $currencyCode. Unpaid arrears are not counted as money in.",
        "Nilai dalam $currencyCode. Tunggakan yang belum dibayar tidak dihitung sebagai uang masuk.",
    )
    val pdfFooter get() = t("Generated automatically by Rentzy", "Dibuat otomatis oleh Rentzy")
    fun pdfTransactionCount(n: Int) =
        if (lang == AppLanguage.ID) "$n transaksi" else if (n == 1) "1 transaction" else "$n transactions"

    /** "04 Agu" — the PDF table's date column. */
    fun shortDate(date: LocalDate) =
        "${date.dayOfMonth.toString().padStart(2, '0')} ${shortMonth(date.monthNumber)}"

    /** "1 Sep 2026 · 09.41" (ID uses "." between hour and minute, EN ":"). */
    fun printedAt(at: LocalDateTime): String {
        val sep = if (lang == AppLanguage.ID) "." else ":"
        val time = "${at.hour.toString().padStart(2, '0')}$sep${at.minute.toString().padStart(2, '0')}"
        return "${at.dayOfMonth} ${shortMonth(at.monthNumber)} ${at.year} · $time"
    }

    fun reportFileName(range: ReportRange) =
        t("Rentzy-Report-", "Rentzy-Laporan-") + "${range.year}-${range.month.toString().padStart(2, '0')}.pdf"
```

The existing `propertyLabel` ("PROPERTY"/"PROPERTI"), `dateLabel` ("DATE"/"TANGGAL") and `categoryLabel` ("CATEGORY"/"KATEGORI") vals are reused for the PDF.

(b) Add next to `monthName`:

```kotlin
    private fun shortMonth(month1to12: Int): String {
        val names = if (lang == AppLanguage.ID) ID_SHORT_MONTHS else EN_SHORT_MONTHS
        return names[(month1to12 - 1).coerceIn(0, 11)]
    }
```

(c) In the companion object add:

```kotlin
        val EN_SHORT_MONTHS = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        val ID_SHORT_MONTHS = listOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des")
```

(d) Imports: `kotlinx.datetime.LocalDate`, `kotlinx.datetime.LocalDateTime`.

- [ ] **Step 4: Run to verify it passes**

Run: `./gradlew :features:finance:finance-impl:iosSimulatorArm64Test --tests "*FinanceStringsTest*"`
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add features/finance/finance-impl
git commit -m "feat(finance): bilingual strings + date formatting for the report PDF"
```

---

## Task 6: FinanceReportHtml builder (TDD, the core)

**Files:**
- Create: `features/finance/finance-impl/src/commonMain/kotlin/com/rentzy/finance_impl/data/FinanceReportHtml.kt`
- Test: `features/finance/finance-impl/src/commonTest/kotlin/com/rentzy/finance_impl/data/FinanceReportHtmlTest.kt`

- [ ] **Step 1: Write the failing test**

```kotlin
package com.rentzy.finance_impl.data

import com.rentzy.baseclass.domain.AppLanguage
import com.rentzy.finance_api.model.FinanceReport
import com.rentzy.finance_api.model.FinanceReportMeta
import com.rentzy.finance_api.model.LedgerDirection
import com.rentzy.finance_api.model.LedgerEntry
import com.rentzy.finance_api.model.ReportSummary
import com.rentzy.finance_impl.presentation.FinanceStrings
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FinanceReportHtmlTest {

    private val id = FinanceStrings(AppLanguage.ID)
    private val en = FinanceStrings(AppLanguage.EN)

    private fun sample(entries: List<LedgerEntry>, detail: String? = "Jl. Melati No. 14, Depok") = FinanceReport(
        summary = ReportSummary(income = 9_400_000.0, expense = 3_570_000.0, net = 5_830_000.0, categories = emptyList()),
        entries = entries,
        meta = FinanceReportMeta(
            propertyName = "Kos Melati",
            propertyDetail = detail,
            periodLabel = "Agustus 2026",
            printedLabel = "1 Sep 2026 · 09.41",
            transactionCount = entries.size,
        ),
    )

    private val twoEntries = listOf(
        LedgerEntry(LocalDate(2026, 8, 4), "Listrik & air", "Kos Melati", "Listrik & air", 640_000.0, LedgerDirection.OUT),
        LedgerEntry(LocalDate(2026, 8, 20), "Sewa Agustus", "Kamar A3 · Siti", "Sewa", 850_000.0, LedgerDirection.IN),
    )

    @Test
    fun renders_header_meta_totals_and_rows() {
        val html = FinanceReportHtml.build(sample(twoEntries), id, currencyCode = "IDR")

        assertTrue(html.trimStart().startsWith("<!DOCTYPE html>"))
        assertContains(html, "LAPORAN KEUANGAN")
        assertContains(html, "Kos Melati")
        assertContains(html, "Jl. Melati No. 14, Depok")
        assertContains(html, "Agustus 2026")
        assertContains(html, "2 transaksi")
        assertContains(html, "Rp 9.400.000")   // income card
        assertContains(html, "Rp 3.570.000")   // expense card
        assertContains(html, "Rp 5.830.000")   // net card
        assertContains(html, "04 Agu")
        assertContains(html, "Kamar A3 · Siti")
        assertContains(html, "Rp 850.000")
        assertContains(html, "Rp 640.000")
        assertContains(html, "TOTAL AGUSTUS 2026")
        assertContains(html, "Nilai dalam IDR")
    }

    @Test
    fun english_labels_when_language_is_english() {
        val html = FinanceReportHtml.build(sample(twoEntries), en, currencyCode = "IDR")
        assertContains(html, "FINANCIAL REPORT")
        assertContains(html, "04 Aug")
        assertFalse(html.contains("LAPORAN KEUANGAN"))
    }

    @Test
    fun empty_month_shows_a_placeholder_row_and_no_detail_line_when_absent() {
        val html = FinanceReportHtml.build(sample(emptyList(), detail = null), id, currencyCode = "IDR")
        assertContains(html, "Tidak ada transaksi bulan ini")
        assertFalse(html.contains("Jl. Melati"))
    }

    @Test
    fun escapes_html_in_dynamic_text() {
        val entries = listOf(
            LedgerEntry(LocalDate(2026, 8, 1), "A & B <x>", "Unit \"1\"", "Cat", 1.0, LedgerDirection.OUT),
        )
        val html = FinanceReportHtml.build(sample(entries), id, currencyCode = "IDR")
        assertContains(html, "A &amp; B &lt;x&gt;")
        assertContains(html, "Unit &quot;1&quot;")
        assertFalse(html.contains("A & B <x>"))
    }
}
```

- [ ] **Step 2: Run to verify it fails**

Run: `./gradlew :features:finance:finance-impl:iosSimulatorArm64Test --tests "*FinanceReportHtmlTest*"`
Expected: FAIL to compile — `FinanceReportHtml` unresolved.

- [ ] **Step 3: Implement the builder**

```kotlin
package com.rentzy.finance_impl.data

import com.rentzy.finance_api.model.FinanceReport
import com.rentzy.finance_api.model.LedgerDirection
import com.rentzy.finance_impl.presentation.FinanceStrings
import com.rentzy.ktutil.format.formatCurrency

/**
 * Renders a [FinanceReport] to a self-contained A4 HTML document for PDF export — a port of
 * the "Rentzy Laporan PDF" design (specs/assets/rentzy-laporan-pdf.reference.html), minus the
 * ledger fields the app has no data for. Pure: no I/O, no clock. System fonts only, because the
 * PDF is rendered offline and cannot fetch web fonts.
 */
object FinanceReportHtml {

    fun build(report: FinanceReport, strings: FinanceStrings, currencyCode: String): String {
        val m = report.meta
        val s = report.summary
        fun money(amount: Double) = esc(formatCurrency(amount, currencyCode))

        val rows = if (report.entries.isEmpty()) {
            """<tr><td colspan="6" style="padding:14px 8px;text-align:center;color:#9A9AA2">${esc(strings.pdfNoTransactions)}</td></tr>"""
        } else {
            report.entries.joinToString("\n") { e ->
                val isIn = e.direction == LedgerDirection.IN
                val inCell = if (isIn) money(e.amount) else "&ndash;"
                val outCell = if (isIn) "&ndash;" else money(e.amount)
                val inColor = if (isIn) "#166534" else "#D0D0D6"
                val outColor = if (isIn) "#D0D0D6" else "#B42318"
                """<tr style="border-bottom:1px solid #F1F2F5">""" +
                    """<td style="padding:6.5px 8px;color:#6B6B72;white-space:nowrap">${esc(strings.shortDate(e.date))}</td>""" +
                    """<td style="padding:6.5px 8px;font-weight:600">${esc(e.description)}</td>""" +
                    """<td style="padding:6.5px 8px;color:#6B6B72">${esc(e.unitOrProperty)}</td>""" +
                    """<td style="padding:6.5px 8px;color:#6B6B72">${esc(e.category)}</td>""" +
                    """<td style="padding:6.5px 8px;text-align:right;font-weight:700;white-space:nowrap;color:$inColor">$inCell</td>""" +
                    """<td style="padding:6.5px 8px;text-align:right;font-weight:700;white-space:nowrap;color:$outColor">$outCell</td>""" +
                    "</tr>"
            }
        }

        val detail = m.propertyDetail?.let {
            """<div style="font-size:9.5px;font-weight:500;color:#6B6B72;margin-top:1px">${esc(it)}</div>"""
        }.orEmpty()

        val th = "padding:7px 8px;font-weight:700;font-size:8.5px;letter-spacing:.7px"
        val caps = "font-size:8.5px;font-weight:700;letter-spacing:1.1px;color:#9A9AA2"
        val value = "font-size:13.5px;font-weight:700;margin-top:3px"

        return """
<!DOCTYPE html>
<html><head><meta charset="utf-8"><meta name="viewport" content="width=595">
<style>
  @page { size: A4; margin: 0; }
  * { box-sizing: border-box; }
  html, body { margin:0; background:#fff; }
  body { font-family:-apple-system,system-ui,"Helvetica Neue",Roboto,Arial,sans-serif; color:#1A1A1F; -webkit-print-color-adjust:exact; print-color-adjust:exact; }
  .doc { padding:32px 28px; }
  table { width:100%; border-collapse:collapse; font-size:9.8px; }
  tr { break-inside:avoid; page-break-inside:avoid; }
  thead { display:table-header-group; }
  tfoot { display:table-row-group; }
</style></head>
<body><div class="doc">

  <div style="display:flex;align-items:flex-end;justify-content:space-between;gap:24px;padding-bottom:12px;border-bottom:2.5px solid #FF3D6A">
    <div style="display:flex;align-items:center;gap:12px">
      <div style="width:44px;height:44px;border-radius:12px;background:linear-gradient(150deg,#FF4E7A,#EC3350);display:flex;align-items:center;justify-content:center;flex:none">$LOGO</div>
      <div>
        <div style="font-size:23px;font-weight:800;letter-spacing:-.7px;line-height:1">Rentzy</div>
        <div style="font-size:9.5px;font-weight:600;color:#8A8A94;letter-spacing:.3px;margin-top:2px">${esc(strings.pdfTagline)}</div>
      </div>
    </div>
    <div style="text-align:right">
      <div style="font-size:9px;font-weight:700;letter-spacing:1.6px;color:#FF3D6A">${esc(strings.pdfTitle)}</div>
      <div style="font-size:13px;font-weight:700;margin-top:2px">${esc(strings.pdfPeriod)} ${esc(m.periodLabel)}</div>
      <div style="font-size:9.5px;font-weight:500;color:#8A8A94;margin-top:1px">${esc(strings.pdfPrinted)} ${esc(m.printedLabel)}</div>
    </div>
  </div>

  <div style="display:flex;gap:1px;background:#E7E7EB;border:1px solid #E7E7EB;border-radius:10px;overflow:hidden;margin-top:18px">
    <div style="flex:1;background:#fff;padding:11px 14px">
      <div style="$caps">${esc(strings.propertyLabel)}</div>
      <div style="$value">${esc(m.propertyName)}</div>
      $detail
    </div>
    <div style="flex:1;background:#fff;padding:11px 14px">
      <div style="$caps">${esc(strings.pdfPeriodCaps)}</div>
      <div style="$value">${esc(m.periodLabel)}</div>
      <div style="font-size:9.5px;font-weight:500;color:#6B6B72;margin-top:1px">${esc(strings.pdfTransactionCount(m.transactionCount))}</div>
    </div>
    <div style="flex:1;background:#fff;padding:11px 14px">
      <div style="$caps">${esc(strings.pdfPrintedCaps)}</div>
      <div style="$value">${esc(m.printedLabel)}</div>
    </div>
  </div>

  <div style="display:flex;gap:10px;margin-top:10px">
    <div style="flex:1;border:1px solid #BBF7D0;background:#F0FDF4;border-radius:10px;padding:11px 13px">
      <div style="font-size:9px;font-weight:700;color:#15803D;letter-spacing:.4px">${esc(strings.pdfTotalIn)}</div>
      <div style="font-size:17px;font-weight:800;color:#166534;margin-top:2px">${money(s.income)}</div>
    </div>
    <div style="flex:1;border:1px solid #FECACA;background:#FEF2F2;border-radius:10px;padding:11px 13px">
      <div style="font-size:9px;font-weight:700;color:#B42318;letter-spacing:.4px">${esc(strings.pdfTotalOut)}</div>
      <div style="font-size:17px;font-weight:800;color:#991B1B;margin-top:2px">${money(s.expense)}</div>
    </div>
    <div style="flex:1;border-radius:10px;padding:11px 13px;background:linear-gradient(150deg,#FF4E7A,#EC3350);color:#fff">
      <div style="font-size:9px;font-weight:700;letter-spacing:.4px;opacity:.9">${esc(strings.pdfNet)}</div>
      <div style="font-size:17px;font-weight:800;margin-top:2px">${money(s.net)}</div>
    </div>
  </div>

  <div style="font-size:10px;font-weight:700;letter-spacing:1.4px;color:#FF3D6A;margin:22px 0 8px">${esc(strings.pdfDetails)}</div>

  <table>
    <thead>
      <tr style="background:#1A1A1F;color:#fff">
        <th style="text-align:left;$th;width:52px">${esc(strings.dateLabel)}</th>
        <th style="text-align:left;$th">${esc(strings.pdfColDescription)}</th>
        <th style="text-align:left;$th;width:120px">${esc(strings.pdfColUnit)}</th>
        <th style="text-align:left;$th;width:82px">${esc(strings.categoryLabel)}</th>
        <th style="text-align:right;$th;width:88px">${esc(strings.pdfColIn)}</th>
        <th style="text-align:right;$th;width:88px">${esc(strings.pdfColOut)}</th>
      </tr>
    </thead>
    <tbody>
$rows
    </tbody>
    <tfoot>
      <tr style="background:#F7F7F9;border-top:2px solid #1A1A1F">
        <td colspan="4" style="padding:9px 8px;font-weight:800;font-size:10px">${esc(strings.pdfTotal)} ${esc(m.periodLabel.uppercase())}</td>
        <td style="padding:9px 8px;text-align:right;font-weight:800;font-size:10.5px;white-space:nowrap;color:#166534">${money(s.income)}</td>
        <td style="padding:9px 8px;text-align:right;font-weight:800;font-size:10.5px;white-space:nowrap;color:#B42318">${money(s.expense)}</td>
      </tr>
    </tfoot>
  </table>

  <div style="margin-top:16px;border-left:3px solid #FF3D6A;padding:2px 0 2px 12px">
    <div style="font-size:9px;font-weight:700;letter-spacing:1.1px;color:#9A9AA2">${esc(strings.pdfNotesTitle)}</div>
    <div style="font-size:9.8px;font-weight:500;color:#4A4A52;line-height:1.55;margin-top:4px">${esc(strings.pdfNotes(currencyCode))}</div>
  </div>

  <div style="margin-top:18px;padding-top:8px;border-top:1px solid #E7E7EB;font-size:8.5px;font-weight:600;color:#9A9AA2">
    ${esc(strings.pdfFooter)} &middot; ${esc(m.propertyName)} &middot; ${esc(m.periodLabel)}
  </div>

</div></body></html>
        """.trimIndent()
    }

    private fun esc(s: String): String = buildString {
        for (c in s) when (c) {
            '&' -> append("&amp;")
            '<' -> append("&lt;")
            '>' -> append("&gt;")
            '"' -> append("&quot;")
            else -> append(c)
        }
    }

    /** Inline Rentzy mark (white), from specs/assets/rentzy-mark-white.svg, sized to 29px. */
    private const val LOGO =
        """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 982.9 1000" style="width:29px;height:auto;display:block"><path d="M463.3 10.4L470.0 14.7L581.4 169.5L571.6 166.5L473.7 106.5L466.3 105.3L466.3 584.5L361.7 648.7L361.1 255.8L356.8 255.8L249.7 321.9L235.0 328.6L233.8 151.2Z M498.2 157.9L550.8 187.3L860.5 374.5L861.7 581.4L466.3 830.5L465.1 990.2L276.0 990.2L274.2 987.8L275.4 738.1L688.5 480.4L683.6 474.9L496.9 362.9Z M325.6 309.7L330.5 311.5L331.1 321.3L330.5 668.3L243.6 723.4L243.6 989.0L11.6 990.2L9.8 987.1L11.0 955.9L101.6 955.3L101.6 446.8Z M708.7 714.8L716.0 720.9L880.0 954.1L881.9 955.9L971.8 955.9L973.1 988.4L971.2 990.2L687.3 990.2L684.8 987.8L560.0 809.1Z" fill="#ffffff"></path></svg>"""
}
```

Notes for the implementer:
- Before writing `LOGO`, diff the path data against `docs/superpowers/specs/assets/rentzy-mark-white.svg` and copy the `d` attribute from that file verbatim if it differs.
- `finance-impl` already depends on `:libraries:ktutil` (for `formatCurrency`).
- The test expects `"Rp 9.400.000"`: `formatCurrency(9_400_000.0, "IDR")` yields exactly that.

- [ ] **Step 4: Run to verify it passes**

Run: `./gradlew :features:finance:finance-impl:iosSimulatorArm64Test --tests "*FinanceReportHtmlTest*"`
Expected: PASS (4 tests).

- [ ] **Step 5: Commit**

```bash
git add features/finance/finance-impl
git commit -m "feat(finance): pure HTML builder for the report PDF"
```

---

## Task 7: FinanceReportAssembler (TDD, pure)

**Files:**
- Create: `features/finance/finance-impl/src/commonMain/kotlin/com/rentzy/finance_impl/presentation/FinanceReportAssembler.kt`
- Test: `features/finance/finance-impl/src/commonTest/kotlin/com/rentzy/finance_impl/presentation/FinanceReportAssemblerTest.kt`

- [ ] **Step 1: Write the failing test**

```kotlin
package com.rentzy.finance_impl.presentation

import com.rentzy.baseclass.domain.AppLanguage
import com.rentzy.finance_api.model.ExpenseCategory
import com.rentzy.finance_api.model.ExpenseListItem
import com.rentzy.finance_api.model.IncomeLedgerItem
import com.rentzy.finance_api.model.LedgerDirection
import com.rentzy.finance_api.model.ReportLedger
import com.rentzy.finance_api.model.ReportRange
import com.rentzy.finance_api.model.ReportSummary
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class FinanceReportAssemblerTest {

    private val strings = FinanceStrings(AppLanguage.ID)
    private val summary = ReportSummary(income = 850_000.0, expense = 690_000.0, net = 160_000.0, categories = emptyList())

    private val ledger = ReportLedger(
        expenses = listOf(
            ExpenseListItem(id = 1, category = ExpenseCategory.UTILITIES, customLabel = null, propertyName = "Kos Melati", amount = 640_000.0, date = LocalDate(2026, 8, 4)),
            ExpenseListItem(id = 2, category = null, customLabel = "Kebersihan", propertyName = null, amount = 50_000.0, date = LocalDate(2026, 8, 25)),
        ),
        income = listOf(
            IncomeLedgerItem(date = LocalDate(2026, 8, 20), amount = 850_000.0, unitLabel = "Kamar A3", tenantName = "Siti", note = "Sewa Agustus"),
            IncomeLedgerItem(date = LocalDate(2026, 8, 1), amount = 10.0, unitLabel = "Kamar B1", tenantName = "Budi", note = "  "),
        ),
        propertyAddress = "Jl. Melati No. 14",
    )

    private fun assemble() = FinanceReportAssembler.assemble(
        summary = summary,
        ledger = ledger,
        range = ReportRange(2026, 8),
        propertyName = "Kos Melati",
        printedLabel = "1 Sep 2026 · 09.41",
        strings = strings,
    )

    @Test
    fun merges_income_and_expense_sorted_by_date() {
        val report = assemble()
        assertEquals(
            listOf(LocalDate(2026, 8, 1), LocalDate(2026, 8, 4), LocalDate(2026, 8, 20), LocalDate(2026, 8, 25)),
            report.entries.map { it.date },
        )
        assertEquals(
            listOf(LedgerDirection.IN, LedgerDirection.OUT, LedgerDirection.IN, LedgerDirection.OUT),
            report.entries.map { it.direction },
        )
    }

    @Test
    fun localizes_labels() {
        val report = assemble()
        val rent = report.entries[2]
        assertEquals("Sewa Agustus", rent.description)
        assertEquals("Kamar A3 · Siti", rent.unitOrProperty)
        assertEquals("Sewa", rent.category)
        assertEquals("Pembayaran sewa", report.entries[0].description)   // blank note → default
        val utilities = report.entries[1]
        assertEquals("Listrik & air", utilities.description)
        assertEquals("Kos Melati", utilities.unitOrProperty)
        val custom = report.entries[3]
        assertEquals("Kebersihan", custom.category)
        assertEquals("Seluruh properti", custom.unitOrProperty)          // no property → general
    }

    @Test
    fun fills_meta() {
        val meta = assemble().meta
        assertEquals("Kos Melati", meta.propertyName)
        assertEquals("Jl. Melati No. 14", meta.propertyDetail)
        assertEquals("Agustus 2026", meta.periodLabel)
        assertEquals("1 Sep 2026 · 09.41", meta.printedLabel)
        assertEquals(4, meta.transactionCount)
    }
}
```

- [ ] **Step 2: Run to verify it fails**

Run: `./gradlew :features:finance:finance-impl:iosSimulatorArm64Test --tests "*FinanceReportAssemblerTest*"`
Expected: FAIL to compile — `FinanceReportAssembler` unresolved.

- [ ] **Step 3: Implement**

```kotlin
package com.rentzy.finance_impl.presentation

import com.rentzy.finance_api.model.FinanceReport
import com.rentzy.finance_api.model.FinanceReportMeta
import com.rentzy.finance_api.model.LedgerDirection
import com.rentzy.finance_api.model.LedgerEntry
import com.rentzy.finance_api.model.ReportLedger
import com.rentzy.finance_api.model.ReportRange
import com.rentzy.finance_api.model.ReportSummary

/** Pure: turns the month's raw ledger into a localized [FinanceReport] for FinanceReportHtml. */
object FinanceReportAssembler {

    fun assemble(
        summary: ReportSummary,
        ledger: ReportLedger,
        range: ReportRange,
        propertyName: String,
        printedLabel: String,
        strings: FinanceStrings,
    ): FinanceReport {
        val income = ledger.income.map { r ->
            LedgerEntry(
                date = r.date,
                description = r.note?.takeIf { it.isNotBlank() } ?: strings.rentPayment,
                unitOrProperty = "${r.unitLabel} · ${r.tenantName}",
                category = strings.rentCategory,
                amount = r.amount,
                direction = LedgerDirection.IN,
            )
        }
        val expenses = ledger.expenses.map { e ->
            val label = strings.categoryLabel(e)
            LedgerEntry(
                date = e.date,
                description = label,
                unitOrProperty = e.propertyName ?: strings.allPropertiesLong,
                category = label,
                amount = e.amount,
                direction = LedgerDirection.OUT,
            )
        }
        // Stable sort: same-day rows keep income before expense.
        val entries = (income + expenses).sortedBy { it.date }
        return FinanceReport(
            summary = summary,
            entries = entries,
            meta = FinanceReportMeta(
                propertyName = propertyName,
                propertyDetail = ledger.propertyAddress,
                periodLabel = strings.monthYear(range),
                printedLabel = printedLabel,
                transactionCount = entries.size,
            ),
        )
    }
}
```

(`FinanceStrings.categoryLabel(ExpenseListItem)` and `monthYear(ReportRange)` already exist.)

- [ ] **Step 4: Run to verify it passes**

Run: `./gradlew :features:finance:finance-impl:iosSimulatorArm64Test --tests "*FinanceReportAssemblerTest*"`
Expected: PASS (3 tests).

- [ ] **Step 5: Commit**

```bash
git add features/finance/finance-impl
git commit -m "feat(finance): assemble a localized FinanceReport from the month ledger"
```

---

## Task 8: ReportsViewModel.exportPdf + state + DI (TDD)

**Files:**
- Modify: `features/finance/finance-impl/build.gradle.kts`
- Modify: `features/finance/finance-impl/src/commonMain/kotlin/com/rentzy/finance_impl/presentation/ReportsState.kt`
- Modify: `features/finance/finance-impl/src/commonMain/kotlin/com/rentzy/finance_impl/presentation/ReportsViewModel.kt`
- Modify: `features/finance/finance-impl/src/commonMain/kotlin/com/rentzy/finance_impl/di/FinanceModule.kt`
- Create: `features/finance/finance-impl/src/commonTest/kotlin/com/rentzy/finance_impl/presentation/FakePlatform.kt`
- Modify: `features/finance/finance-impl/src/commonTest/kotlin/com/rentzy/finance_impl/presentation/ReportsViewModelTest.kt`

- [ ] **Step 1: Add the platform dependency** — in `features/finance/finance-impl/build.gradle.kts`, `commonMain.dependencies`, after `implementation(project(":libraries:localstorage"))` add:

```kotlin
            implementation(project(":libraries:platform"))
```

- [ ] **Step 2: Create the fakes** — `FakePlatform.kt`:

```kotlin
package com.rentzy.finance_impl.presentation

import com.rentzy.platform.FilePreviewer
import com.rentzy.platform.ReportExporter

class FakeReportExporter(private val failWith: Throwable? = null) : ReportExporter {
    var lastFileName: String? = null
    var lastHtml: String = ""
    override suspend fun exportPdf(fileName: String, html: String): String {
        failWith?.let { throw it }
        lastFileName = fileName
        lastHtml = html
        return "/cache/$fileName"
    }
}

class FakeFilePreviewer : FilePreviewer {
    var presented: Pair<String, String>? = null
    override suspend fun present(filePath: String, mimeType: String) {
        presented = filePath to mimeType
    }
}
```

- [ ] **Step 3: Write the failing tests** — rewrite `ReportsViewModelTest.kt` so every construction goes through one helper (existing three tests keep their assertions):

```kotlin
package com.rentzy.finance_impl.presentation

import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.baseclass.domain.AppLanguage
import com.rentzy.baseclass.state.Resource
import com.rentzy.database.dao.CategoryTotalRow
import com.rentzy.database.dao.PaymentLedgerRow
import com.rentzy.finance_impl.data.ExpenseMapper
import com.rentzy.finance_impl.data.FakeExpenseDao
import com.rentzy.finance_impl.data.FakePaymentDao
import com.rentzy.finance_impl.data.FakePropertyDao
import com.rentzy.finance_impl.data.FinanceRepository
import com.rentzy.finance_impl.data.ReportBuilder
import com.rentzy.finance_impl.domain.BuildReportUseCase
import com.rentzy.finance_impl.domain.LoadReportLedgerUseCase
import com.rentzy.finance_impl.domain.ObservePropertyOptionsUseCase
import com.rentzy.finance_api.model.ReportRange
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ReportsViewModelTest {
    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = object : CoroutineDispatchers {
        override val main = testDispatcher; override val io = testDispatcher
        override val default = testDispatcher; override val unconfined = Dispatchers.Unconfined
    }
    private val strings = FinanceStrings(AppLanguage.ID)

    private fun repo(
        expenseDao: FakeExpenseDao = FakeExpenseDao(
            expenseTotal = 2_720_000.0,
            categoryTotals = listOf(CategoryTotalRow("MAINTENANCE", 2_720_000.0)),
        ),
        paymentDao: FakePaymentDao = FakePaymentDao(income = 18_400_000.0),
    ) = FinanceRepository(expenseDao, paymentDao, FakePropertyDao(), ExpenseMapper(), ReportBuilder())

    private fun vm(
        repo: FinanceRepository = repo(),
        exporter: FakeReportExporter = FakeReportExporter(),
        previewer: FakeFilePreviewer = FakeFilePreviewer(),
    ) = ReportsViewModel(
        dispatchers,
        BuildReportUseCase(repo),
        ObservePropertyOptionsUseCase(repo),
        LoadReportLedgerUseCase(repo),
        exporter,
        previewer,
        initialMonth = ReportRange(2026, 8),
        now = { LocalDateTime(2026, 9, 1, 9, 41) },
    )

    @Test fun loads_report_with_net() = runTest(testDispatcher) {
        val vm = vm()
        advanceUntilIdle()
        val report = vm.state.value.report
        assertTrue(report is Resource.Success)
        assertEquals(15_680_000.0, report.data.net)
    }

    @Test fun stepping_the_month_reloads() = runTest(testDispatcher) {
        val vm = vm()
        advanceUntilIdle()
        vm.onPrevMonth()
        advanceUntilIdle()
        assertEquals(ReportRange(2026, 7), vm.state.value.range)
        assertTrue(vm.state.value.report is Resource.Success)
    }

    @Test fun selecting_a_property_reloads_with_property_scoped_totals() = runTest(testDispatcher) {
        val vm = vm(
            repo = repo(
                expenseDao = FakeExpenseDao(
                    expenseTotal = 2_720_000.0,
                    propertyExpenseTotal = 1_000_000.0,
                    categoryTotals = listOf(CategoryTotalRow("MAINTENANCE", 2_720_000.0)),
                    propertyCategoryTotals = listOf(CategoryTotalRow("TAX", 1_000_000.0)),
                ),
                paymentDao = FakePaymentDao(income = 18_400_000.0, propertyIncome = 5_000_000.0),
            ),
        )
        advanceUntilIdle()
        vm.onPropertySelect(5L)
        advanceUntilIdle()
        val report = vm.state.value.report
        assertTrue(report is Resource.Success)
        assertEquals(5_000_000.0, report.data.income)
        assertEquals(1_000_000.0, report.data.expense)
        assertEquals(4_000_000.0, report.data.net)
    }

    @Test fun export_pdf_renders_the_report_and_previews_the_file() = runTest(testDispatcher) {
        val exporter = FakeReportExporter()
        val previewer = FakeFilePreviewer()
        val vm = vm(
            repo = repo(
                paymentDao = FakePaymentDao(
                    income = 850_000.0,
                    ledger = listOf(PaymentLedgerRow(LocalDate(2026, 8, 20), 850_000.0, "Kamar A3", "Siti", null)),
                ),
            ),
            exporter = exporter,
            previewer = previewer,
        )
        advanceUntilIdle()

        vm.exportPdf(strings, currencyCode = "IDR")
        assertTrue(vm.state.value.exporting)
        advanceUntilIdle()

        assertEquals("Rentzy-Laporan-2026-08.pdf", exporter.lastFileName)
        assertContains(exporter.lastHtml, "LAPORAN KEUANGAN")
        assertContains(exporter.lastHtml, "Kamar A3 · Siti")
        assertContains(exporter.lastHtml, "Seluruh properti")          // no property filter
        assertContains(exporter.lastHtml, "1 Sep 2026 · 09.41")         // injected clock
        assertEquals("/cache/Rentzy-Laporan-2026-08.pdf" to "application/pdf", previewer.presented)
        assertFalse(vm.state.value.exporting)
        assertFalse(vm.state.value.exportError)
    }

    @Test fun export_failure_sets_the_error_flag_and_skips_preview() = runTest(testDispatcher) {
        val previewer = FakeFilePreviewer()
        val vm = vm(exporter = FakeReportExporter(failWith = IllegalStateException("boom")), previewer = previewer)
        advanceUntilIdle()

        vm.exportPdf(strings, currencyCode = "IDR")
        advanceUntilIdle()

        assertTrue(vm.state.value.exportError)
        assertFalse(vm.state.value.exporting)
        assertNull(previewer.presented)
    }
}
```

- [ ] **Step 4: Run to verify it fails**

Run: `./gradlew :features:finance:finance-impl:iosSimulatorArm64Test --tests "*ReportsViewModelTest*"`
Expected: FAIL to compile — constructor params / `exportPdf` / `exporting` unresolved.

- [ ] **Step 5: Extend the state** — `ReportsState` becomes:

```kotlin
data class ReportsState(
    val range: ReportRange,
    val propertyId: Long? = null,
    val propertyOptions: List<FinancePropertyOption> = emptyList(),
    val report: Resource<ReportSummary> = Resource.Uninitialized,
    /** A PDF is being generated; the export button shows progress and ignores taps. */
    val exporting: Boolean = false,
    /** The last export failed; shown under the export button until the next attempt. */
    val exportError: Boolean = false,
)
```

- [ ] **Step 6: Implement in `ReportsViewModel`**

Constructor becomes:

```kotlin
class ReportsViewModel(
    private val dispatchers: CoroutineDispatchers,
    private val buildReport: BuildReportUseCase,
    private val observePropertyOptions: ObservePropertyOptionsUseCase,
    private val loadLedger: LoadReportLedgerUseCase,
    private val exporter: ReportExporter,
    private val previewer: FilePreviewer,
    initialMonth: ReportRange = FinanceDates.currentMonth(),
    private val now: () -> LocalDateTime = {
        Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())
    },
) : BaseViewModel<ReportsState>(ReportsState(range = initialMonth)) {
```

Add after `onPropertySelect`:

```kotlin
    /**
     * Builds the month's report as a PDF and opens the native preview (share/save live there).
     * [strings] and [currencyCode] come from the screen so the document matches the UI language.
     */
    fun exportPdf(strings: FinanceStrings, currencyCode: String) {
        val summary = (currentState.report as? Resource.Success)?.data ?: return
        if (currentState.exporting) return
        val range = currentState.range
        val propertyId = currentState.propertyId
        val propertyName = currentState.propertyOptions.firstOrNull { it.id == propertyId }?.name
            ?: strings.allPropertiesLong
        setState { copy(exporting = true, exportError = false) }
        viewModelScope.launch(dispatchers.io) {
            runCatching {
                val ledger = loadLedger(LoadReportLedgerUseCase.Params(range, propertyId))
                val report = FinanceReportAssembler.assemble(
                    summary = summary,
                    ledger = ledger,
                    range = range,
                    propertyName = propertyName,
                    printedLabel = strings.printedAt(now()),
                    strings = strings,
                )
                val html = FinanceReportHtml.build(report, strings, currencyCode)
                val path = exporter.exportPdf(strings.reportFileName(range), html)
                previewer.present(path, PDF_MIME_TYPE)
            }.onFailure { error ->
                if (error is CancellationException) return@onFailure
                setState { copy(exportError = true) }
            }
            setState { copy(exporting = false) }
        }
    }

    private companion object {
        const val PDF_MIME_TYPE = "application/pdf"
    }
```

Imports to add: `com.rentzy.finance_impl.data.FinanceReportHtml`, `com.rentzy.finance_impl.domain.LoadReportLedgerUseCase`, `com.rentzy.platform.FilePreviewer`, `com.rentzy.platform.ReportExporter`, `kotlinx.datetime.LocalDateTime`, `kotlinx.datetime.TimeZone`, `kotlinx.datetime.toLocalDateTime`, `kotlin.time.Clock` (same `Clock` that `FinanceDates` uses).

- [ ] **Step 7: Update DI** — in `FinanceModule.kt` replace `viewModel { ReportsViewModel(get(), get(), get()) }` with:

```kotlin
    viewModel { ReportsViewModel(get(), get(), get(), get(), get(), get()) }
```

(dispatchers, buildReport, observePropertyOptions, loadLedger, exporter, previewer; `initialMonth` and `now` keep their defaults). `ReportExporter` is bound by `platformModule`; `FilePreviewer` gets bound in Tasks 9/10 — the app won't open the Finance screen in between, and Task 11 verifies the full graph.

- [ ] **Step 8: Run to verify it passes**

Run: `./gradlew :features:finance:finance-impl:iosSimulatorArm64Test`
Expected: all finance tests PASS.

- [ ] **Step 9: Commit**

```bash
git add features/finance/finance-impl
git commit -m "feat(finance): ReportsViewModel.exportPdf assembles, renders and previews the PDF"
```

---

## Task 9: iOS — WKWebView → PDF exporter + QuickLook previewer

**Files:**
- Delete: `libraries/platform/src/iosMain/kotlin/com/rentzy/platform/Stubs.ios.kt`
- Create: `libraries/platform/src/iosMain/kotlin/com/rentzy/platform/IosReportExporter.kt`
- Create: `libraries/platform/src/iosMain/kotlin/com/rentzy/platform/IosFilePreviewer.kt`
- Modify: `libraries/platform/src/iosMain/kotlin/com/rentzy/platform/di/PlatformModule.ios.kt`

No unit tests (UIKit glue); verified in the Simulator in Task 12.

- [ ] **Step 1: Delete `Stubs.ios.kt`** (`git rm libraries/platform/src/iosMain/kotlin/com/rentzy/platform/Stubs.ios.kt`).

- [ ] **Step 2: Create `IosReportExporter.kt`**

```kotlin
package com.rentzy.platform

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import platform.CoreGraphics.CGRectMake
import platform.Foundation.NSCachesDirectory
import platform.Foundation.NSError
import platform.Foundation.NSMutableData
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSUserDomainMask
import platform.Foundation.NSValue
import platform.Foundation.writeToFile
import platform.UIKit.UIGraphicsBeginPDFContextToData
import platform.UIKit.UIGraphicsBeginPDFPageWithInfo
import platform.UIKit.UIGraphicsEndPDFContext
import platform.UIKit.UIPrintPageRenderer
import platform.UIKit.valueWithCGRect
import platform.WebKit.WKNavigation
import platform.WebKit.WKNavigationDelegateProtocol
import platform.WebKit.WKWebView
import platform.WebKit.WKWebViewConfiguration
import platform.darwin.NSObject
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Renders report HTML to an A4 PDF: loads it into an offscreen WKWebView, waits for the load,
 * then paginates the web view's print formatter with UIPrintPageRenderer into PDF data.
 */
@OptIn(ExperimentalForeignApi::class)
class IosReportExporter : ReportExporter {

    // WKWebView holds its navigation delegate weakly — keep it alive for the whole render.
    private var activeLoad: LoadAwaiter? = null

    override suspend fun exportPdf(fileName: String, html: String): String = withContext(Dispatchers.Main) {
        val page = CGRectMake(0.0, 0.0, A4_WIDTH_PT, A4_HEIGHT_PT)
        val webView = WKWebView(frame = page, configuration = WKWebViewConfiguration())
        val loader = LoadAwaiter()
        activeLoad = loader
        webView.navigationDelegate = loader
        try {
            withTimeout(LOAD_TIMEOUT_MS) {
                loader.await { webView.loadHTMLString(html, baseURL = null) }
            }

            val renderer = UIPrintPageRenderer()
            renderer.addPrintFormatter(webView.viewPrintFormatter(), startingAtPageAtIndex = 0)
            // paperRect/printableRect are read-only properties; KVC is the documented way to set them.
            renderer.setValue(NSValue.valueWithCGRect(page), forKey = "paperRect")
            renderer.setValue(NSValue.valueWithCGRect(page), forKey = "printableRect")

            val pdf = NSMutableData()
            UIGraphicsBeginPDFContextToData(pdf, page, null)
            for (i in 0 until renderer.numberOfPages) {
                UIGraphicsBeginPDFPageWithInfo(page, null)
                renderer.drawPageAtIndex(i, inRect = renderer.paperRect)
            }
            UIGraphicsEndPDFContext()

            val dir = NSSearchPathForDirectoriesInDomains(NSCachesDirectory, NSUserDomainMask, true).first() as String
            val path = "$dir/$fileName"
            check(pdf.writeToFile(path, atomically = true)) { "Could not write PDF to $path" }
            path
        } finally {
            webView.navigationDelegate = null
            activeLoad = null
        }
    }

    /** Bridges WKNavigationDelegate's finish/fail callbacks to one suspending call. */
    private class LoadAwaiter : NSObject(), WKNavigationDelegateProtocol {
        private var continuation: CancellableContinuation<Unit>? = null

        suspend fun await(start: () -> Unit) = suspendCancellableCoroutine { cont ->
            continuation = cont
            start()
        }

        override fun webView(webView: WKWebView, didFinishNavigation: WKNavigation?) {
            continuation?.takeIf { it.isActive }?.resume(Unit)
            continuation = null
        }

        override fun webView(webView: WKWebView, didFailNavigation: WKNavigation?, withError: NSError) {
            continuation?.takeIf { it.isActive }
                ?.resumeWithException(IllegalStateException("Report HTML failed to load: ${withError.localizedDescription}"))
            continuation = null
        }
    }

    private companion object {
        const val A4_WIDTH_PT = 595.2
        const val A4_HEIGHT_PT = 841.8
        const val LOAD_TIMEOUT_MS = 20_000L
    }
}
```

Interop notes (resolve against the compiler, keep behavior identical):
- `numberOfPages` is `NSInteger` (`Long`), so `0 until renderer.numberOfPages` yields `Long` indices for `drawPageAtIndex(index: Long, inRect: CValue<CGRect>)`. If the compiler reports `Int`, convert accordingly.
- `NSValue.valueWithCGRect` lives in UIKit (`platform.UIKit.valueWithCGRect`). If unresolved, try `platform.Foundation.valueWithCGRect`.
- If the two `webView(…)` overrides clash ("conflicting overloads"), annotate each with `@kotlinx.cinterop.ObjCSignatureOverride`.

- [ ] **Step 3: Create `IosFilePreviewer.kt`**

```kotlin
package com.rentzy.platform

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import platform.Foundation.NSURL
import platform.QuickLook.QLPreviewController
import platform.QuickLook.QLPreviewControllerDataSourceProtocol
import platform.QuickLook.QLPreviewItemProtocol
import platform.UIKit.UIApplication
import platform.UIKit.UIViewController
import platform.darwin.NSInteger
import platform.darwin.NSObject

/** Shows a generated file in QuickLook, which brings its own share/save/print actions. */
class IosFilePreviewer : FilePreviewer {

    // QLPreviewController holds its data source weakly — keep the current one alive.
    private var dataSource: SingleItemSource? = null

    override suspend fun present(filePath: String, mimeType: String) = withContext(Dispatchers.Main) {
        val source = SingleItemSource(NSURL.fileURLWithPath(filePath))
        dataSource = source
        val controller = QLPreviewController()
        controller.dataSource = source
        topViewController()?.presentViewController(controller, animated = true, completion = null)
        Unit
    }

    private class SingleItemSource(private val url: NSURL) : NSObject(), QLPreviewControllerDataSourceProtocol {
        override fun numberOfPreviewItemsInPreviewController(controller: QLPreviewController): NSInteger = 1

        override fun previewController(controller: QLPreviewController, previewItemAtIndex: NSInteger): QLPreviewItemProtocol =
            // NSURL adopts QLPreviewItem (QuickLook category), so this cast holds at runtime.
            url as QLPreviewItemProtocol
    }

    /** The front-most presented controller, so presenting works even over a sheet. */
    private fun topViewController(): UIViewController? {
        var top = UIApplication.sharedApplication.keyWindow?.rootViewController
        while (top?.presentedViewController != null) top = top.presentedViewController
        return top
    }
}
```

Interop note: if `url as QLPreviewItemProtocol` fails to compile, replace it with a tiny wrapper `private class UrlItem(private val url: NSURL) : NSObject(), QLPreviewItemProtocol` that overrides the protocol's `previewItemURL` member (property or function, whichever the stub declares) to return `url`, and return `UrlItem(url)`.

- [ ] **Step 4: Bind in iOS DI** — `PlatformModule.ios.kt` becomes:

```kotlin
package com.rentzy.platform.di

import com.rentzy.platform.FilePreviewer
import com.rentzy.platform.IosFilePreviewer
import com.rentzy.platform.IosNotifier
import com.rentzy.platform.IosReportExporter
import com.rentzy.platform.IosSharer
import com.rentzy.platform.Notifier
import com.rentzy.platform.ReportExporter
import com.rentzy.platform.Sharer
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformModule: Module = module {
    single<Sharer> { IosSharer() }
    single<Notifier> { IosNotifier() }
    single<ReportExporter> { IosReportExporter() }
    single<FilePreviewer> { IosFilePreviewer() }
}
```

- [ ] **Step 5: Compile the iOS target**

Run: `./gradlew :libraries:platform:compileKotlinIosSimulatorArm64 :libraries:platform:compileKotlinIosArm64`
Expected: BUILD SUCCESSFUL (fix interop names per the notes until it compiles).

- [ ] **Step 6: Commit**

```bash
git add -A libraries/platform/src/iosMain
git commit -m "feat(platform/ios): WKWebView→PDF exporter + QuickLook previewer"
```

---

## Task 10: Android — WebView → PDF exporter + FileProvider previewer

**Files:**
- Modify: `libraries/platform/build.gradle.kts`
- Create: `libraries/platform/src/androidMain/kotlin/android/print/PdfPrintBridge.kt`
- Create: `libraries/platform/src/androidMain/kotlin/com/rentzy/platform/AndroidReportExporter.kt`
- Create: `libraries/platform/src/androidMain/kotlin/com/rentzy/platform/FileUris.kt`
- Create: `libraries/platform/src/androidMain/kotlin/com/rentzy/platform/AndroidFilePreviewer.kt`
- Modify: `libraries/platform/src/androidMain/kotlin/com/rentzy/platform/AndroidSharer.kt`
- Modify: `libraries/platform/src/androidMain/kotlin/com/rentzy/platform/Stubs.android.kt`
- Modify: `libraries/platform/src/androidMain/kotlin/com/rentzy/platform/di/PlatformModule.android.kt`
- Modify: `app/androidApp/src/main/AndroidManifest.xml`
- Create: `app/androidApp/src/main/res/xml/file_paths.xml`

No unit tests (framework glue); verified on an emulator in Task 12.

- [ ] **Step 1: Add androidx.core to the platform module** — in `libraries/platform/build.gradle.kts`, `androidMain.dependencies` becomes:

```kotlin
        androidMain.dependencies {
            implementation(libs.koin.android)
            implementation(libs.androidx.core.ktx)
        }
```

(`androidx-core-ktx` already exists in `gradle/libs.versions.toml`; no version change.)

- [ ] **Step 2: Create the print bridge** — `libraries/platform/src/androidMain/kotlin/android/print/PdfPrintBridge.kt`:

```kotlin
package android.print

import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/*
 * Lives in package android.print on purpose: PrintDocumentAdapter's LayoutResultCallback and
 * WriteResultCallback have package-private constructors in the SDK, and subclassing them is the
 * only way to run an adapter (e.g. WebView's) without the system print dialog. Keep all use of
 * those callbacks in this file. If a future Android release blocks it, replace
 * AndroidReportExporter's rendering (draw the WebView into android.graphics.pdf.PdfDocument)
 * without touching common code.
 */

/** Lays out and writes every page of this adapter as a PDF into [file]. Main thread only. */
internal suspend fun PrintDocumentAdapter.writePdf(attributes: PrintAttributes, file: File) {
    val signal = CancellationSignal()
    onStart()
    try {
        suspendCancellableCoroutine { cont ->
            cont.invokeOnCancellation { signal.cancel() }
            onLayout(null, attributes, signal, object : PrintDocumentAdapter.LayoutResultCallback() {
                override fun onLayoutFinished(info: PrintDocumentInfo?, changed: Boolean) {
                    if (cont.isActive) cont.resume(Unit)
                }
                override fun onLayoutFailed(error: CharSequence?) {
                    if (cont.isActive) cont.resumeWithException(IllegalStateException("PDF layout failed: $error"))
                }
                override fun onLayoutCancelled() {
                    cont.cancel()
                }
            }, null)
        }
        val output = ParcelFileDescriptor.open(
            file,
            ParcelFileDescriptor.MODE_CREATE or ParcelFileDescriptor.MODE_TRUNCATE or ParcelFileDescriptor.MODE_READ_WRITE,
        )
        try {
            suspendCancellableCoroutine { cont ->
                cont.invokeOnCancellation { signal.cancel() }
                onWrite(arrayOf(PageRange.ALL_PAGES), output, signal, object : PrintDocumentAdapter.WriteResultCallback() {
                    override fun onWriteFinished(pages: Array<out PageRange>?) {
                        if (cont.isActive) cont.resume(Unit)
                    }
                    override fun onWriteFailed(error: CharSequence?) {
                        if (cont.isActive) cont.resumeWithException(IllegalStateException("PDF write failed: $error"))
                    }
                    override fun onWriteCancelled() {
                        cont.cancel()
                    }
                })
            }
        } finally {
            output.close()
        }
    } finally {
        onFinish()
    }
}
```

- [ ] **Step 3: Create `AndroidReportExporter.kt`**

```kotlin
package com.rentzy.platform

import android.content.Context
import android.print.PrintAttributes
import android.print.writePdf
import android.webkit.WebView
import android.webkit.WebViewClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.File
import kotlin.coroutines.resume

/**
 * Renders report HTML to an A4 PDF: loads it into an offscreen WebView, then drives the
 * WebView's PrintDocumentAdapter headlessly (see android.print.writePdf) into the app cache.
 * The print path keeps real CSS pagination: repeated table header, rows never split.
 */
class AndroidReportExporter(private val context: Context) : ReportExporter {

    override suspend fun exportPdf(fileName: String, html: String): String = withContext(Dispatchers.Main) {
        val file = File(reportsDir(context), fileName)
        val webView = WebView(context)
        try {
            withTimeout(LOAD_TIMEOUT_MS) {
                suspendCancellableCoroutine { cont ->
                    webView.webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView, url: String?) {
                            if (cont.isActive) cont.resume(Unit)
                        }
                    }
                    webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
                }
            }
            val attributes = PrintAttributes.Builder()
                .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                .setResolution(PrintAttributes.Resolution("pdf", "pdf", 600, 600))
                .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                .build()
            webView.createPrintDocumentAdapter(fileName).writePdf(attributes, file)
            file.absolutePath
        } finally {
            webView.destroy()
        }
    }

    private companion object {
        const val LOAD_TIMEOUT_MS = 20_000L
    }
}
```

- [ ] **Step 4: Create `FileUris.kt`**

```kotlin
package com.rentzy.platform

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

/** Cache sub-directory for generated reports; exposed by the app's FileProvider (file_paths.xml). */
internal fun reportsDir(context: Context): File =
    File(context.cacheDir, "reports").apply { mkdirs() }

/** A content:// URI other apps can read (with a grant) for a file under [reportsDir]. */
internal fun Context.shareableUri(filePath: String): Uri =
    FileProvider.getUriForFile(this, "$packageName.fileprovider", File(filePath))
```

- [ ] **Step 5: Create `AndroidFilePreviewer.kt`**

```kotlin
package com.rentzy.platform

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Opens a generated file in the user's viewer app (e.g. a PDF viewer, which offers share/save).
 * Devices without a viewer for the type fall back to the share sheet.
 */
class AndroidFilePreviewer(
    private val context: Context,
    private val sharer: Sharer,
) : FilePreviewer {

    override suspend fun present(filePath: String, mimeType: String) = withContext(Dispatchers.Main) {
        val view = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(context.shareableUri(filePath), mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(view)
        } catch (_: ActivityNotFoundException) {
            sharer.shareFile(filePath, mimeType)
        }
    }
}
```

- [ ] **Step 6: Implement `AndroidSharer.shareFile`** — replace the TODO body with:

```kotlin
    override fun shareFile(filePath: String, mimeType: String) {
        val uri = context.shareableUri(filePath)
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            // ClipData carries the read grant through the chooser to the picked app.
            clipData = ClipData.newRawUri(null, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(sendIntent, null).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(chooser)
    }
```

Add import `android.content.ClipData`.

- [ ] **Step 7: Remove the exporter stub** — delete the `AndroidReportExporter` class from `Stubs.android.kt` (it now has its own file). Change the file's top KDoc to:

```kotlin
/**
 * Placeholder platform bridges that land during feature development.
 */
```

(`AndroidNotifier` and its KDoc stay.)

- [ ] **Step 8: Bind in Android DI** — `PlatformModule.android.kt` becomes:

```kotlin
package com.rentzy.platform.di

import com.rentzy.platform.AndroidFilePreviewer
import com.rentzy.platform.AndroidNotifier
import com.rentzy.platform.AndroidReportExporter
import com.rentzy.platform.AndroidSharer
import com.rentzy.platform.FilePreviewer
import com.rentzy.platform.Notifier
import com.rentzy.platform.ReportExporter
import com.rentzy.platform.Sharer
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformModule: Module = module {
    single<Sharer> { AndroidSharer(androidContext()) }
    single<Notifier> { AndroidNotifier() }
    single<ReportExporter> { AndroidReportExporter(androidContext()) }
    single<FilePreviewer> { AndroidFilePreviewer(androidContext(), get()) }
}
```

- [ ] **Step 9: Declare the FileProvider in the app** — create `app/androidApp/src/main/res/xml/file_paths.xml`:

```xml
<?xml version="1.0" encoding="utf-8"?>
<paths>
    <!-- Generated report PDFs (libraries/platform FileUris.reportsDir). -->
    <cache-path name="reports" path="reports/" />
</paths>
```

and inside `<application>` in `app/androidApp/src/main/AndroidManifest.xml`, after the `<activity>` element:

```xml
        <provider
            android:name="androidx.core.content.FileProvider"
            android:authorities="${applicationId}.fileprovider"
            android:exported="false"
            android:grantUriPermissions="true">
            <meta-data
                android:name="android.support.FILE_PROVIDER_PATHS"
                android:resource="@xml/file_paths" />
        </provider>
```

- [ ] **Step 10: Compile the Android side**

Run: `./gradlew :libraries:platform:compileAndroidMain :app:androidApp:assembleDebug`
Expected: BUILD SUCCESSFUL. If the bridge reports "Cannot access '<init>': it is package-private", confirm the file's `package android.print` line and that it sits under `src/androidMain/kotlin/android/print/`.

- [ ] **Step 11: Commit**

```bash
git add libraries/platform app/androidApp/src/main
git commit -m "feat(platform/android): WebView→PDF exporter, FileProvider previewer, shareFile"
```

---

## Task 11: UI wiring

**Files:**
- Modify: `features/finance/finance-impl/src/commonMain/kotlin/com/rentzy/finance_impl/presentation/ReportsSubScreen.kt`
- Modify: `features/finance/finance-impl/src/commonMain/kotlin/com/rentzy/finance_impl/presentation/FinanceStrings.kt`

- [ ] **Step 1: Thread state + callback into `ReportBody`** — in `ReportsSubScreen`, change the success branch to:

```kotlin
            is Resource.Success -> ReportBody(
                report = report.data,
                strings = strings,
                currency = currency,
                exporting = state.exporting,
                exportError = state.exportError,
                onExport = { viewModel.exportPdf(strings, currency) },
            )
```

and `ReportBody`'s signature + last line to:

```kotlin
@Composable
private fun ReportBody(
    report: ReportSummary,
    strings: FinanceStrings,
    currency: String,
    exporting: Boolean,
    exportError: Boolean,
    onExport: () -> Unit,
) {
    // …unchanged cards / category bars…
    ExportRow(strings, exporting, exportError, onExport)
}
```

(also replace the `// Disabled export row` comment above that line with `// PDF export — the preview it opens offers share/save`).

- [ ] **Step 2: Replace `ExportRow` and delete `DisabledExportButton`**

```kotlin
@Composable
private fun ExportRow(strings: FinanceStrings, exporting: Boolean, exportError: Boolean, onExport: () -> Unit) {
    Column {
        Box(
            Modifier.fillMaxWidth().height(50.dp).clip(RoundedCornerShape(14.dp))
                .background(Color(0xFFFEE2E2).copy(alpha = if (exporting) 0.6f else 1f))
                .clickable(enabled = !exporting, onClick = onExport),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                if (exporting) strings.generatingPdf else strings.exportPdf,
                color = Color(0xFFDC2626),
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelMedium,
            )
        }
        if (exportError) {
            Spacer(Modifier.height(6.dp))
            Text(strings.exportFailed, color = RentzyTheme.tokens.danger, style = MaterialTheme.typography.labelSmall)
        }
    }
}
```

Delete the whole `DisabledExportButton` composable (no longer used).

- [ ] **Step 3: Drop now-unused strings** — remove `exportExcel`, `shareReport`, `comingSoon` from `FinanceStrings`, after confirming they're unused: `grep -rn "exportExcel\|shareReport\|comingSoon" --include='*.kt' features | grep -v /build/` → no hits outside `FinanceStrings.kt`.

- [ ] **Step 4: Compile both targets + run tests**

Run: `./gradlew :app:shared:compileKotlinIosSimulatorArm64 :app:androidApp:assembleDebug :features:finance:finance-impl:iosSimulatorArm64Test`
Expected: BUILD SUCCESSFUL, tests PASS.

- [ ] **Step 5: Commit** (this also lands the earlier uncommitted tweaks in this file: category card hidden when empty, Excel button removed)

```bash
git add features/finance/finance-impl
git commit -m "feat(finance): active PDF export button with progress + error on the Report tab"
```

---

## Task 12: End-to-end verification on both platforms

- [ ] **Step 1: Full test + compile sweep**

Run: `./gradlew :libraries:database:iosSimulatorArm64Test :features:finance:finance-impl:iosSimulatorArm64Test :features:home:home-impl:iosSimulatorArm64Test :features:property:property-impl:iosSimulatorArm64Test :features:bills:bills-impl:iosSimulatorArm64Test :app:shared:compileKotlinIosSimulatorArm64 :app:androidApp:assembleDebug`
Expected: all green.

- [ ] **Step 2: iOS Simulator smoke test**

Build & launch the iOS app (Xcode project `app/iosApp/iosApp.xcodeproj`) in the Simulator. Seed data if empty: a property with an address, a unit, a tenant + lease, ≥1 payment and ≥1 expense in the current month (enough rows for 2 pages is a bonus — e.g. 40+ expenses). Finance → Laporan → tap **PDF**.
Expected: button shows "Menyiapkan PDF…", then QuickLook opens the branded report: Rentzy header, property/period/printed meta, 3 summary cards whose amounts equal the on-screen cards, the transaction table (in/out rows, oldest first), totals, notes, footer. Multi-page: header row repeats, no row split. Share button works. Repeat with a property selected (address shown, rows narrowed) and with English language.

- [ ] **Step 3: Android emulator smoke test**

`./gradlew :app:androidApp:installDebug` on an emulator (API 34+ recommended; check `emulator -list-avds`). Same data + steps.
Expected: the PDF opens in a viewer app (or the share sheet if the emulator has no PDF viewer — then pick Drive/Files to view). Same content checks as iOS. Check `adb logcat | grep -i "hidden\|print\|rentzy"` for hidden-API denials or crashes; a "hiddenapi … allowed" warning is fine, a denial/`NoSuchMethodError` is not (→ see Risks in the spec).

- [ ] **Step 4: Report** — summarize what was verified, with screenshots of both previews.

---

## Self-Review (author checklist — done)

- **Spec coverage:** contract change + main-thread rule (Task 1, impls 9/10); models (2); income join query (3); ledger load incl. property-filtered expenses + address (4); bilingual labels (5); HTML builder incl. escaping/empty state (6); merge/sort/labels (7); VM export + state + injected clock (8); iOS WKWebView/QuickLook with retained delegates + timeout (9); Android WebView+PrintDocumentAdapter bridge, FileProvider previewer with share fallback, `shareFile`, manifest (10); UI button states, Share/Excel removed (11); manual verification on both (12). Dropped fields (saldo, owner, report no., signature, xlsx) are never emitted.
- **Placeholders:** none; interop notes in Task 9 name concrete fallbacks.
- **Type consistency:** `IncomeLedgerItem`/`ReportLedger`/`LedgerEntry`/`LedgerDirection`/`FinanceReportMeta`/`FinanceReport` (Task 2) used identically in 4, 6, 7, 8. `PaymentLedgerRow(date, amount, unitLabel, tenantName, note)` (3) matches 4 and 8's test. `ReportExporter.exportPdf(fileName, html)` / `FilePreviewer.present(filePath, mimeType)` (1) match 8–10. `FinanceReportHtml.build(report, strings, currencyCode)` (6) matches 8. `FinanceReportAssembler.assemble(summary, ledger, range, propertyName, printedLabel, strings)` (7) matches 8. `ReportsViewModel` ctor order (8) matches the DI line.
