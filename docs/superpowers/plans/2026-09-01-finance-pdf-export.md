# Finance Report PDF Export (iOS) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Export the monthly finance report as a branded PDF on iOS, previewed in QuickLook; Android deferred behind a capability flag.

**Architecture:** A pure common-code HTML builder (`FinanceReportHtml`) renders the report to a self-contained HTML string; the iOS `ReportExporter` turns that HTML into a paginated A4 PDF via `WKWebView` + `UIPrintPageRenderer`; a `FilePreviewer` shows it in `QLPreviewController`. Report data is assembled from the existing `ReportSummary` plus a new payment-ledger join and the existing month-expenses query. Android stays stubbed with `isPdfSupported = false`, so the UI shows "Segera hadir" there.

**Tech Stack:** Kotlin Multiplatform, Compose Multiplatform, Room KMP, Koin, kotlinx-datetime, WKWebView/UIKit (iosMain).

**Spec:** `docs/superpowers/specs/2026-09-01-finance-pdf-export-design.md`. Visual reference: `docs/superpowers/specs/assets/rentzy-laporan-pdf.reference.html` + `rentzy-mark-white.svg`.

**Test command (this repo):** feature/unit tests run on the iOS simulator target, e.g.
`./gradlew :features:finance:finance-impl:iosSimulatorArm64Test` and
`./gradlew :libraries:database:iosSimulatorArm64Test`. `./gradlew test` does NOT run them.

---

## File Structure

**Create:**
- `features/finance/finance-impl/src/commonMain/kotlin/com/rentzy/finance_impl/data/FinanceReportHtml.kt` — pure HTML builder.
- `features/finance/finance-impl/src/commonMain/kotlin/com/rentzy/finance_impl/presentation/FinanceReportAssembler.kt` — pure: raw pieces + strings → `FinanceReport`.
- `libraries/database/src/commonMain/kotlin/com/rentzy/database/dao/PaymentLedgerRow.kt` — income row projection.
- `libraries/platform/src/commonMain/kotlin/com/rentzy/platform/FilePreviewer.kt` — preview interface.
- `libraries/platform/src/iosMain/kotlin/com/rentzy/platform/IosFilePreviewer.kt` — QuickLook.
- `libraries/database/src/commonTest/kotlin/com/rentzy/database/dao/PaymentDaoTest.kt` — income-ledger query test.
- `features/finance/finance-impl/src/commonTest/kotlin/com/rentzy/finance_impl/data/FinanceReportHtmlTest.kt`
- `features/finance/finance-impl/src/commonTest/kotlin/com/rentzy/finance_impl/presentation/FinanceReportAssemblerTest.kt`

**Modify:**
- `finance_api/model/FinanceReadModels.kt` — add ledger/report models.
- `libraries/database/src/commonMain/kotlin/com/rentzy/database/dao/PaymentDao.kt` — add ledger queries.
- `finance_impl/data/FinanceRepository.kt` — add `monthIncomeRows`.
- `libraries/platform/src/commonMain/kotlin/com/rentzy/platform/ReportExporter.kt` — new contract.
- `libraries/platform/src/androidMain/kotlin/com/rentzy/platform/Stubs.android.kt` — Android exporter + previewer.
- `libraries/platform/src/iosMain/kotlin/com/rentzy/platform/Stubs.ios.kt` — iOS exporter.
- `libraries/platform/src/{androidMain,iosMain}/kotlin/com/rentzy/platform/di/PlatformModule.*.kt` — bind `FilePreviewer`.
- `finance_impl/presentation/{ReportsViewModel,ReportsState,FinanceStrings,ReportsSubScreen}.kt`
- `finance_impl/di/FinanceModule.kt`

---

## Task 1: Platform contract — ReportExporter + FilePreviewer (build stays green)

**Files:**
- Modify: `libraries/platform/src/commonMain/kotlin/com/rentzy/platform/ReportExporter.kt`
- Create: `libraries/platform/src/commonMain/kotlin/com/rentzy/platform/FilePreviewer.kt`
- Modify: `libraries/platform/src/androidMain/kotlin/com/rentzy/platform/Stubs.android.kt`
- Modify: `libraries/platform/src/iosMain/kotlin/com/rentzy/platform/Stubs.ios.kt`
- Modify: `libraries/platform/src/androidMain/kotlin/com/rentzy/platform/di/PlatformModule.android.kt`
- Modify: `libraries/platform/src/iosMain/kotlin/com/rentzy/platform/di/PlatformModule.ios.kt`

- [ ] **Step 1: Replace the `ReportExporter` contract**

`ReportExporter.kt` becomes (drops `ReportDocument`, `exportXlsx`):

```kotlin
package com.rentzy.platform

/**
 * Renders a finished HTML document (produced by the shared FinanceReportHtml builder)
 * to a PDF file. Implemented on iOS; Android returns [isPdfSupported] = false until
 * its renderer lands, and the UI gates the export action on that flag.
 */
interface ReportExporter {
    /** Whether PDF export is implemented on this platform. */
    val isPdfSupported: Boolean

    /** Renders [html] to a PDF written under a temp/cache dir; returns its absolute path. */
    suspend fun exportPdf(fileName: String, html: String): String
}
```

- [ ] **Step 2: Add the `FilePreviewer` contract**

Create `FilePreviewer.kt`:

```kotlin
package com.rentzy.platform

/** Presents a native file preview (with share/save) for a generated document. */
interface FilePreviewer {
    /** Preview the file at [filePath]; [mimeType] e.g. "application/pdf". No-op where unsupported. */
    fun present(filePath: String, mimeType: String)
}
```

- [ ] **Step 3: Update the Android stubs**

In `Stubs.android.kt`, replace `AndroidReportExporter` and add `AndroidFilePreviewer`:

```kotlin
class AndroidReportExporter : ReportExporter {
    override val isPdfSupported: Boolean = false

    // TODO(android-pdf): render via android.print / PdfDocument in a later milestone.
    override suspend fun exportPdf(fileName: String, html: String): String =
        throw NotImplementedError("Android PDF export not yet implemented (see TODO(android-pdf))")
}

/** No-op: never invoked while AndroidReportExporter.isPdfSupported is false. */
class AndroidFilePreviewer : FilePreviewer {
    override fun present(filePath: String, mimeType: String) = Unit
}
```

- [ ] **Step 4: Update the iOS stub temporarily (real impl in Task 6)**

In `Stubs.ios.kt`, replace `IosReportExporter` so the module still compiles:

```kotlin
class IosReportExporter : ReportExporter {
    override val isPdfSupported: Boolean = true

    override suspend fun exportPdf(fileName: String, html: String): String =
        throw NotImplementedError("iOS PDF export lands in Task 6")
}
```

- [ ] **Step 5: Bind `FilePreviewer` in both DI modules**

`PlatformModule.android.kt` — add import `com.rentzy.platform.AndroidFilePreviewer` and `com.rentzy.platform.FilePreviewer`, then inside `module { … }`:

```kotlin
single<FilePreviewer> { AndroidFilePreviewer() }
```

`PlatformModule.ios.kt` — add import `com.rentzy.platform.FilePreviewer` and `com.rentzy.platform.IosFilePreviewer` (the class is created in Task 6; add the binding now and create a temporary class or defer this line to Task 6). To keep the build green now, add the binding in Task 6 instead and leave a note here. **Do NOT add the iOS `FilePreviewer` binding until Task 6.**

- [ ] **Step 6: Verify both platforms compile**

Run: `./gradlew :libraries:platform:compileKotlinIosSimulatorArm64 :libraries:platform:assembleDebug`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 7: Commit**

```bash
git add libraries/platform
git commit -m "refactor(platform): ReportExporter takes HTML; add FilePreviewer + isPdfSupported"
```

---

## Task 2: Report data models (finance_api)

**Files:**
- Modify: `features/finance/finance-impl/src/commonMain/kotlin/com/rentzy/finance_api/model/FinanceReadModels.kt`

- [ ] **Step 1: Append the ledger/report models**

```kotlin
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
    val propertyName: String,      // a property's name, or "Semua properti"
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

- [ ] **Step 1: Write the failing test**

`PaymentDaoTest.kt` (uses the existing `newTestDatabase()` harness):

```kotlin
package com.rentzy.database.dao

import com.rentzy.database.entity.BillEntity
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
    fun ledger_between_returns_income_rows_with_unit_and_tenant() = runTest {
        val db = newTestDatabase()
        try {
            val propertyId = db.propertyDao().upsert(PropertyEntity(name = "Kos Melati"))
            val unitId = db.unitDao().upsert(UnitEntity(propertyId = propertyId, label = "Kamar A3"))
            val tenantId = db.tenantDao().upsert(TenantEntity(name = "Siti Rahayu"))
            val leaseId = db.leaseDao().upsert(
                LeaseEntity(unitId = unitId, tenantId = tenantId, startDate = LocalDate(2026, 8, 1), rentAmount = 850_000.0),
            )
            db.paymentDao().upsert(
                PaymentEntity(leaseId = leaseId, billId = null, date = LocalDate(2026, 8, 20), amount = 850_000.0, method = "CASH", note = "Sewa Agustus"),
            )
            // A payment outside the window must be excluded.
            db.paymentDao().upsert(
                PaymentEntity(leaseId = leaseId, billId = null, date = LocalDate(2026, 7, 20), amount = 100_000.0, method = "CASH", note = null),
            )

            val rows = db.paymentDao().ledgerBetween("2026-08-01", "2026-08-31")

            val row = rows.single()
            assertEquals(LocalDate(2026, 8, 20), row.date)
            assertEquals(850_000.0, row.amount)
            assertEquals("Kamar A3", row.unitLabel)
            assertEquals("Siti Rahayu", row.tenantName)
            assertEquals("Sewa Agustus", row.note)
        } finally {
            db.close()
        }
    }
}
```

Note: `PaymentEntity.billId` is nullable in this codebase; if it is non-null, use a real bill id instead — check `PaymentEntity` before running. If `billId` is non-nullable, first insert a `BillEntity` and pass its id.

- [ ] **Step 2: Run the test to verify it fails**

Run: `./gradlew :libraries:database:iosSimulatorArm64Test --tests "com.rentzy.database.dao.PaymentDaoTest"`
Expected: FAIL to compile — `ledgerBetween` and `PaymentLedgerRow` do not exist.

- [ ] **Step 3: Create the row projection**

`PaymentLedgerRow.kt`:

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

- [ ] **Step 4: Add the queries to `PaymentDao`**

Add inside the `PaymentDao` interface:

```kotlin
@Query(
    """
    SELECT p.date AS date, p.amount AS amount, u.label AS unitLabel,
           t.name AS tenantName, p.note AS note
    FROM payments p
    JOIN leases l ON p.leaseId = l.id
    JOIN units u ON l.unitId = u.id
    JOIN tenants t ON l.tenantId = t.id
    WHERE p.date BETWEEN :start AND :end
    ORDER BY p.date ASC
    """,
)
suspend fun ledgerBetween(start: String, end: String): List<PaymentLedgerRow>

@Query(
    """
    SELECT p.date AS date, p.amount AS amount, u.label AS unitLabel,
           t.name AS tenantName, p.note AS note
    FROM payments p
    JOIN leases l ON p.leaseId = l.id
    JOIN units u ON l.unitId = u.id
    JOIN tenants t ON l.tenantId = t.id
    WHERE u.propertyId = :propertyId AND p.date BETWEEN :start AND :end
    ORDER BY p.date ASC
    """,
)
suspend fun ledgerBetweenForProperty(start: String, end: String, propertyId: Long): List<PaymentLedgerRow>
```

- [ ] **Step 5: Update `FakeDaos` (tenants + finance) if they implement `PaymentDao`**

Run first: `grep -rl "PaymentDao" --include="*.kt" features */*/src/commonTest | grep -v build`
For every fake implementing `PaymentDao`, add the two new methods returning `emptyList()`
(these fakes exist in bills/finance test modules). Example body: `= emptyList()`.

- [ ] **Step 6: Run the test to verify it passes**

Run: `./gradlew :libraries:database:iosSimulatorArm64Test --tests "com.rentzy.database.dao.PaymentDaoTest"`
Expected: PASS.

- [ ] **Step 7: Commit**

```bash
git add libraries/database
git commit -m "feat(db): payment ledger query (income rows with unit + tenant)"
```

---

## Task 4: FinanceRepository.monthIncomeRows

**Files:**
- Modify: `features/finance/finance-impl/src/commonMain/kotlin/com/rentzy/finance_impl/data/FinanceRepository.kt`
- Test: `features/finance/finance-impl/src/commonTest/kotlin/com/rentzy/finance_impl/data/FinanceRepositoryTest.kt` (create if absent)

- [ ] **Step 1: Write the failing test**

Add a test that a fake `PaymentDao` returning one `PaymentLedgerRow` surfaces through the repo,
and that the property filter routes to `ledgerBetweenForProperty`. Minimal version:

```kotlin
@Test
fun month_income_rows_delegates_to_dao() = runTest {
    val row = com.rentzy.database.dao.PaymentLedgerRow(
        date = LocalDate(2026, 8, 20), amount = 850_000.0,
        unitLabel = "Kamar A3", tenantName = "Siti", note = "Sewa",
    )
    val repo = financeRepository(paymentDao = FakePaymentDao(ledgerRows = listOf(row)))
    val rows = repo.monthIncomeRows(ReportRange(2026, 8), propertyId = null)
    assertEquals("Kamar A3", rows.single().unitLabel)
}
```

Provide a `FakePaymentDao` with a `ledgerRows` constructor arg returned by both `ledgerBetween*`
methods, and a `financeRepository(...)` helper mirroring the existing wiring. Reuse existing
finance fakes where present.

- [ ] **Step 2: Run to verify it fails**

Run: `./gradlew :features:finance:finance-impl:iosSimulatorArm64Test --tests "*FinanceRepositoryTest*"`
Expected: FAIL — `monthIncomeRows` unresolved.

- [ ] **Step 3: Implement `monthIncomeRows`**

Add to `FinanceRepository`:

```kotlin
/** Income rows (payments joined to unit + tenant) for the selected month + property filter. */
suspend fun monthIncomeRows(range: ReportRange, propertyId: Long?): List<PaymentLedgerRow> {
    val (start, end) = FinanceDates.monthBounds(range)
    val s = start.toString()
    val e = end.toString()
    return if (propertyId == null) {
        paymentDao.ledgerBetween(s, e)
    } else {
        paymentDao.ledgerBetweenForProperty(s, e, propertyId)
    }
}
```

Add import `com.rentzy.database.dao.PaymentLedgerRow`.

- [ ] **Step 4: Run to verify it passes**

Run: `./gradlew :features:finance:finance-impl:iosSimulatorArm64Test --tests "*FinanceRepositoryTest*"`
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add features/finance/finance-impl
git commit -m "feat(finance): repository exposes month income rows"
```

---

## Task 5: FinanceReportHtml builder (TDD, the core)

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
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FinanceReportHtmlTest {

    private fun sample(entries: List<LedgerEntry>) = FinanceReport(
        summary = ReportSummary(income = 9_400_000.0, expense = 3_570_000.0, net = 5_830_000.0, categories = emptyList()),
        entries = entries,
        meta = FinanceReportMeta(
            propertyName = "Kos Melati",
            propertyDetail = "Jl. Melati No. 14, Depok",
            periodLabel = "Agustus 2026",
            printedLabel = "1 Sep 2026 · 09.41",
            transactionCount = entries.size,
        ),
    )

    @Test
    fun renders_header_totals_and_rows() {
        val entries = listOf(
            LedgerEntry(LocalDate(2026, 8, 20), "Sewa Agustus", "Kamar A3 · Siti", "Sewa", 850_000.0, LedgerDirection.IN),
            LedgerEntry(LocalDate(2026, 8, 4), "Listrik & air", "Seluruh properti", "Operasional", 640_000.0, LedgerDirection.OUT),
        )
        val html = FinanceReportHtml.build(sample(entries), currencySymbol = "Rp", lang = AppLanguage.ID)

        assertContains(html, "LAPORAN KEUANGAN")
        assertContains(html, "Kos Melati")
        assertContains(html, "Agustus 2026")
        assertContains(html, "9.400.000")   // income card, grouped
        assertContains(html, "5.830.000")   // net card
        assertContains(html, "Kamar A3 · Siti")
        assertContains(html, "850.000")
        assertContains(html, "Seluruh properti")
        assertTrue(html.trimStart().startsWith("<!DOCTYPE html>"))
    }

    @Test
    fun escapes_html_in_dynamic_text() {
        val entries = listOf(
            LedgerEntry(LocalDate(2026, 8, 1), "A & B <x>", "Unit", "Cat", 1.0, LedgerDirection.OUT),
        )
        val html = FinanceReportHtml.build(sample(entries), currencySymbol = "Rp", lang = AppLanguage.ID)
        assertContains(html, "A &amp; B &lt;x&gt;")
        assertFalse(html.contains("A & B <x>"))
    }
}
```

- [ ] **Step 2: Run to verify it fails**

Run: `./gradlew :features:finance:finance-impl:iosSimulatorArm64Test --tests "*FinanceReportHtmlTest*"`
Expected: FAIL to compile — `FinanceReportHtml` does not exist.

- [ ] **Step 3: Implement the builder**

`FinanceReportHtml.kt` — a pure object. The logo mark is inlined (from
`docs/superpowers/specs/assets/rentzy-mark-white.svg`); fonts fall back to the system stack.

```kotlin
package com.rentzy.finance_impl.data

import com.rentzy.baseclass.domain.AppLanguage
import com.rentzy.finance_api.model.FinanceReport
import com.rentzy.finance_api.model.LedgerDirection
import kotlin.math.abs
import kotlin.math.roundToLong

/** Renders a [FinanceReport] to a self-contained HTML document for PDF export. Pure. */
object FinanceReportHtml {

    fun build(report: FinanceReport, currencySymbol: String, lang: AppLanguage): String {
        val id = lang == AppLanguage.ID
        fun t(en: String, ids: String) = if (id) ids else en

        val m = report.meta
        val s = report.summary
        val rows = report.entries.joinToString("\n") { e ->
            val income = if (e.direction == LedgerDirection.IN) money(e.amount) else "&ndash;"
            val outgo = if (e.direction == LedgerDirection.OUT) money(e.amount) else "&ndash;"
            val inColor = if (e.direction == LedgerDirection.IN) "#166534" else "#D0D0D6"
            val outColor = if (e.direction == LedgerDirection.OUT) "#B42318" else "#D0D0D6"
            """
            <tr style="border-bottom:1px solid #F1F2F5">
              <td style="padding:6.5px 8px;color:#6B6B72">${esc(shortDate(e.date, id))}</td>
              <td style="padding:6.5px 8px;font-weight:600">${esc(e.description)}</td>
              <td style="padding:6.5px 8px;color:#6B6B72">${esc(e.unitOrProperty)}</td>
              <td style="padding:6.5px 8px;color:#6B6B72">${esc(e.category)}</td>
              <td style="padding:6.5px 8px;text-align:right;font-weight:700;color:$inColor">$income</td>
              <td style="padding:6.5px 8px;text-align:right;font-weight:700;color:$outColor">$outgo</td>
            </tr>
            """.trimIndent()
        }

        val detail = m.propertyDetail?.let { """<div style="font-size:9.5px;font-weight:500;color:#6B6B72;margin-top:1px">${esc(it)}</div>""" } ?: ""

        return """
<!DOCTYPE html>
<html><head><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1">
<style>
  @page { size: A4; margin: 0; }
  * { box-sizing: border-box; }
  body { margin:0; font-family:-apple-system,system-ui,"Helvetica Neue",Arial,sans-serif; color:#1A1A1F; -webkit-print-color-adjust:exact; print-color-adjust:exact; }
  .doc { padding:32px 28px; }
  table { width:100%; border-collapse:collapse; font-size:9.8px; }
  tr { break-inside:avoid; }
  thead { display:table-header-group; }
</style></head>
<body><div class="doc">

  <div style="display:flex;align-items:flex-end;justify-content:space-between;gap:24px;padding-bottom:12px;border-bottom:2.5px solid #FF3D6A">
    <div style="display:flex;align-items:center;gap:12px">
      <div style="width:44px;height:44px;border-radius:12px;background:linear-gradient(150deg,#FF4E7A,#EC3350);display:flex;align-items:center;justify-content:center;flex:none">$LOGO</div>
      <div>
        <div style="font-size:23px;font-weight:800;letter-spacing:-.7px;line-height:1">Rentzy</div>
        <div style="font-size:9.5px;font-weight:600;color:#8A8A94;letter-spacing:.3px;margin-top:2px">${t("Manage your rentals", "Kelola sewaan Anda")}</div>
      </div>
    </div>
    <div style="text-align:right">
      <div style="font-size:9px;font-weight:700;letter-spacing:1.6px;color:#FF3D6A">${t("FINANCIAL REPORT", "LAPORAN KEUANGAN")}</div>
      <div style="font-size:13px;font-weight:700;margin-top:2px">${t("Period", "Periode")} ${esc(m.periodLabel)}</div>
      <div style="font-size:9.5px;font-weight:500;color:#8A8A94;margin-top:1px">${t("Printed", "Dicetak")} ${esc(m.printedLabel)}</div>
    </div>
  </div>

  <div style="display:grid;grid-template-columns:1fr 1fr 1fr;gap:1px;background:#E7E7EB;border:1px solid #E7E7EB;border-radius:10px;overflow:hidden;margin:18px 0 0">
    <div style="background:#fff;padding:11px 14px">
      <div style="font-size:8.5px;font-weight:700;letter-spacing:1.1px;color:#9A9AA2">${t("PROPERTY", "PROPERTI")}</div>
      <div style="font-size:13.5px;font-weight:700;margin-top:3px">${esc(m.propertyName)}</div>
      $detail
    </div>
    <div style="background:#fff;padding:11px 14px">
      <div style="font-size:8.5px;font-weight:700;letter-spacing:1.1px;color:#9A9AA2">${t("PERIOD", "PERIODE")}</div>
      <div style="font-size:13.5px;font-weight:700;margin-top:3px">${esc(m.periodLabel)}</div>
      <div style="font-size:9.5px;font-weight:500;color:#6B6B72;margin-top:1px">${m.transactionCount} ${t("transactions", "transaksi")}</div>
    </div>
    <div style="background:#fff;padding:11px 14px">
      <div style="font-size:8.5px;font-weight:700;letter-spacing:1.1px;color:#9A9AA2">${t("PRINTED", "DICETAK")}</div>
      <div style="font-size:13.5px;font-weight:700;margin-top:3px">${esc(m.printedLabel)}</div>
    </div>
  </div>

  <div style="display:flex;gap:10px;margin-top:10px">
    <div style="flex:1;border:1px solid #BBF7D0;background:#F0FDF4;border-radius:10px;padding:11px 13px">
      <div style="font-size:9px;font-weight:700;color:#15803D;letter-spacing:.4px">${t("TOTAL MONEY IN", "TOTAL UANG MASUK")}</div>
      <div style="font-size:17px;font-weight:800;color:#166534;margin-top:2px">$currencySymbol ${money(s.income)}</div>
    </div>
    <div style="flex:1;border:1px solid #FECACA;background:#FEF2F2;border-radius:10px;padding:11px 13px">
      <div style="font-size:9px;font-weight:700;color:#B42318;letter-spacing:.4px">${t("TOTAL MONEY OUT", "TOTAL UANG KELUAR")}</div>
      <div style="font-size:17px;font-weight:800;color:#991B1B;margin-top:2px">$currencySymbol ${money(s.expense)}</div>
    </div>
    <div style="flex:1;border-radius:10px;padding:11px 13px;background:linear-gradient(150deg,#FF4E7A,#EC3350);color:#fff">
      <div style="font-size:9px;font-weight:700;letter-spacing:.4px;opacity:.9">${t("NET PROFIT", "LABA BERSIH")}</div>
      <div style="font-size:17px;font-weight:800;margin-top:2px">$currencySymbol ${money(s.net)}</div>
    </div>
  </div>

  <div style="font-size:10px;font-weight:700;letter-spacing:1.4px;color:#FF3D6A;margin:22px 0 8px">${t("TRANSACTION DETAILS", "DETAIL CATATAN KELUAR MASUK UANG")}</div>

  <table>
    <thead>
      <tr style="background:#1A1A1F;color:#fff">
        <th style="text-align:left;padding:7px 8px;font-weight:700;font-size:8.5px;letter-spacing:.7px;width:52px">${t("DATE", "TANGGAL")}</th>
        <th style="text-align:left;padding:7px 8px;font-weight:700;font-size:8.5px;letter-spacing:.7px">${t("DESCRIPTION", "KETERANGAN")}</th>
        <th style="text-align:left;padding:7px 8px;font-weight:700;font-size:8.5px;letter-spacing:.7px;width:130px">${t("UNIT / TENANT", "UNIT / PENYEWA")}</th>
        <th style="text-align:left;padding:7px 8px;font-weight:700;font-size:8.5px;letter-spacing:.7px;width:82px">${t("CATEGORY", "KATEGORI")}</th>
        <th style="text-align:right;padding:7px 8px;font-weight:700;font-size:8.5px;letter-spacing:.7px;width:92px">${t("IN", "MASUK")}</th>
        <th style="text-align:right;padding:7px 8px;font-weight:700;font-size:8.5px;letter-spacing:.7px;width:92px">${t("OUT", "KELUAR")}</th>
      </tr>
    </thead>
    <tbody>
      $rows
    </tbody>
    <tfoot>
      <tr style="background:#F7F7F9;border-top:2px solid #1A1A1F">
        <td colspan="4" style="padding:9px 8px;font-weight:800;font-size:10px">${t("TOTAL", "TOTAL")} ${esc(m.periodLabel).uppercase()}</td>
        <td style="padding:9px 8px;text-align:right;font-weight:800;font-size:10.5px;color:#166534">${money(s.income)}</td>
        <td style="padding:9px 8px;text-align:right;font-weight:800;font-size:10.5px;color:#B42318">${money(s.expense)}</td>
      </tr>
    </tfoot>
  </table>

  <div style="margin-top:16px;border-left:3px solid #FF3D6A;padding:2px 0 2px 12px">
    <div style="font-size:9px;font-weight:700;letter-spacing:1.1px;color:#9A9AA2">${t("NOTES", "CATATAN")}</div>
    <div style="font-size:9.8px;font-weight:500;color:#4A4A52;line-height:1.55;margin-top:4px">${t("Amounts in Rupiah (IDR). Unpaid arrears are not counted as money in.", "Nilai dalam Rupiah (IDR). Tunggakan yang belum dibayar tidak dihitung sebagai uang masuk.")}</div>
  </div>

  <div style="display:flex;align-items:center;justify-content:space-between;margin-top:18px;padding-top:8px;border-top:1px solid #E7E7EB;font-size:8.5px;font-weight:600;color:#9A9AA2">
    <span>${t("Generated automatically by Rentzy", "Dibuat otomatis oleh Rentzy")} &middot; ${esc(m.propertyName)} &middot; ${esc(m.periodLabel)}</span>
  </div>

</div></body></html>
        """.trimIndent()
    }

    /** Group a rounded amount with "." thousands separators (Indonesian style). */
    private fun money(amount: Double): String {
        val n = abs(amount.roundToLong())
        val sign = if (amount < 0) "-" else ""
        val digits = n.toString()
        val sb = StringBuilder()
        for ((i, c) in digits.withIndex()) {
            if (i > 0 && (digits.length - i) % 3 == 0) sb.append('.')
            sb.append(c)
        }
        return sign + sb
    }

    private fun shortDate(d: kotlinx.datetime.LocalDate, id: Boolean): String {
        val en = listOf("Jan","Feb","Mar","Apr","May","Jun","Jul","Aug","Sep","Oct","Nov","Dec")
        val idn = listOf("Jan","Feb","Mar","Apr","Mei","Jun","Jul","Agu","Sep","Okt","Nov","Des")
        val mon = (if (id) idn else en)[d.monthNumber - 1]
        val day = d.dayOfMonth.toString().padStart(2, '0')
        return "$day $mon"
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

- [ ] **Step 4: Run to verify it passes**

Run: `./gradlew :features:finance:finance-impl:iosSimulatorArm64Test --tests "*FinanceReportHtmlTest*"`
Expected: PASS (both tests).

- [ ] **Step 5: Commit**

```bash
git add features/finance/finance-impl
git commit -m "feat(finance): pure HTML builder for the report PDF"
```

---

## Task 6: iOS ReportExporter (WKWebView → PDF) + FilePreviewer (QuickLook)

**Files:**
- Modify: `libraries/platform/src/iosMain/kotlin/com/rentzy/platform/Stubs.ios.kt` (replace `IosReportExporter`)
- Create: `libraries/platform/src/iosMain/kotlin/com/rentzy/platform/IosFilePreviewer.kt`
- Modify: `libraries/platform/src/iosMain/kotlin/com/rentzy/platform/di/PlatformModule.ios.kt`

No unit tests (iOS UI glue); verified in the simulator in Task 9.

- [ ] **Step 1: Implement `IosReportExporter`**

Replace the stub with the real renderer. Loads HTML in an offscreen `WKWebView`, waits for
navigation to finish via a continuation, then paginates to A4 (595×842 pt) with
`UIPrintPageRenderer` and writes the PDF to the caches dir.

```kotlin
package com.rentzy.platform

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.CoreGraphics.CGRectMake
import platform.Foundation.NSCachesDirectory
import platform.Foundation.NSMutableData
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSUserDomainMask
import platform.Foundation.NSValue
import platform.Foundation.valueWithCGRect
import platform.Foundation.writeToFile
import platform.UIKit.UIGraphicsBeginPDFContextToData
import platform.UIKit.UIGraphicsBeginPDFPageWithInfo
import platform.UIKit.UIGraphicsEndPDFContext
import platform.UIKit.UIPrintPageRenderer
import platform.WebKit.WKNavigation
import platform.WebKit.WKNavigationDelegateProtocol
import platform.WebKit.WKWebView
import platform.WebKit.WKWebViewConfiguration
import platform.darwin.NSObject
import kotlin.coroutines.resume

@OptIn(ExperimentalForeignApi::class)
class IosReportExporter : ReportExporter {

    override val isPdfSupported: Boolean = true

    override suspend fun exportPdf(fileName: String, html: String): String {
        val a4 = CGRectMake(0.0, 0.0, 595.0, 842.0)
        val webView = WKWebView(frame = a4, configuration = WKWebViewConfiguration())

        // Await navigation completion; the delegate must outlive loadHTMLString.
        suspendCancellableCoroutine<Unit> { cont ->
            val delegate = object : NSObject(), WKNavigationDelegateProtocol {
                override fun webView(webView: WKWebView, didFinishNavigation: WKNavigation?) {
                    if (cont.isActive) cont.resume(Unit)
                }
            }
            webView.navigationDelegate = delegate
            cont.invokeOnCancellation { webView.navigationDelegate = null }
            webView.loadHTMLString(html, baseURL = null)
        }

        val renderer = UIPrintPageRenderer()
        renderer.addPrintFormatter(webView.viewPrintFormatter(), startingAtPageAtIndex = 0)
        renderer.setValue(NSValue.valueWithCGRect(a4), forKey = "paperRect")
        renderer.setValue(NSValue.valueWithCGRect(a4), forKey = "printableRect")

        val pdfData = NSMutableData()
        UIGraphicsBeginPDFContextToData(pdfData, a4, null)
        val pageCount = renderer.numberOfPages.toInt()
        for (i in 0 until pageCount) {
            UIGraphicsBeginPDFPageWithInfo(a4, null)
            renderer.drawPageAtIndex(i.toLong(), inRect = a4)
        }
        UIGraphicsEndPDFContext()

        val dir = NSSearchPathForDirectoriesInDomains(NSCachesDirectory, NSUserDomainMask, true).first() as String
        val path = "$dir/$fileName"
        pdfData.writeToFile(path, atomically = true)
        return path
    }
}
```

Interop caveat: exact Kotlin/Native member names for `UIPrintPageRenderer` (`drawPageAtIndex`,
`numberOfPages`, `viewPrintFormatter`) and `NSValue.valueWithCGRect` should be confirmed against
the generated platform stubs during compile; adjust names/casts (e.g. `Long` vs `Int` for page
index) to whatever the compiler reports. If `setValue(forKey:)` on `paperRect`/`printableRect`
is rejected, fall back to subclassing `UIPrintPageRenderer` is not possible from Kotlin — instead
compute pages by leaving the default and drawing `renderer.drawPageAtIndex`.

- [ ] **Step 2: Implement `IosFilePreviewer` (QuickLook)**

```kotlin
package com.rentzy.platform

import platform.Foundation.NSURL
import platform.QuickLook.QLPreviewController
import platform.QuickLook.QLPreviewControllerDataSourceProtocol
import platform.QuickLook.QLPreviewItemProtocol
import platform.UIKit.UIApplication
import platform.darwin.NSObject

class IosFilePreviewer : FilePreviewer {

    // Held so the data source isn't collected while the preview is on screen.
    private var dataSource: NSObject? = null

    override fun present(filePath: String, mimeType: String) {
        val url = NSURL.fileURLWithPath(filePath)
        val ds = object : NSObject(), QLPreviewControllerDataSourceProtocol {
            override fun numberOfPreviewItemsInPreviewController(controller: QLPreviewController): Long = 1
            override fun previewController(controller: QLPreviewController, previewItemAtIndex: Long): QLPreviewItemProtocol {
                @Suppress("CAST_NEVER_SUCCEEDS")
                return url as QLPreviewItemProtocol
            }
        }
        dataSource = ds
        val controller = QLPreviewController()
        controller.dataSource = ds
        rootViewController()?.presentViewController(controller, animated = true, completion = null)
    }

    private fun rootViewController() =
        UIApplication.sharedApplication.keyWindow?.rootViewController
}
```

Interop caveat: `NSURL` conforms to `QLPreviewItem` at runtime; the cast may need to go through
`as? QLPreviewItemProtocol` or an explicit bridging. If the cast fails to compile, wrap the URL
in a small `NSObject` implementing `QLPreviewItemProtocol` with `previewItemURL = url`.

- [ ] **Step 3: Bind both in iOS DI**

`PlatformModule.ios.kt` — add imports for `FilePreviewer`, `IosFilePreviewer`, then inside `module`:

```kotlin
single<FilePreviewer> { IosFilePreviewer() }
```

- [ ] **Step 4: Compile the iOS target**

Run: `./gradlew :libraries:platform:compileKotlinIosSimulatorArm64`
Expected: BUILD SUCCESSFUL (fix interop names per the caveats until it compiles).

- [ ] **Step 5: Commit**

```bash
git add libraries/platform
git commit -m "feat(platform/ios): WKWebView→PDF exporter + QuickLook previewer"
```

---

## Task 7: FinanceReportAssembler (TDD, pure)

**Files:**
- Create: `features/finance/finance-impl/src/commonMain/kotlin/com/rentzy/finance_impl/presentation/FinanceReportAssembler.kt`
- Test: `features/finance/finance-impl/src/commonTest/kotlin/com/rentzy/finance_impl/presentation/FinanceReportAssemblerTest.kt`

- [ ] **Step 1: Write the failing test**

Assemble a `FinanceReport` from a `ReportSummary`, expense `ExpenseListItem`s, income
`PaymentLedgerRow`s, a range, a property name/detail, and a printed timestamp; assert
entries merge, sort by date ascending, and carry localized in/out direction + labels.

```kotlin
package com.rentzy.finance_impl.presentation

import com.rentzy.baseclass.domain.AppLanguage
import com.rentzy.database.dao.PaymentLedgerRow
import com.rentzy.finance_api.model.ExpenseCategory
import com.rentzy.finance_api.model.ExpenseListItem
import com.rentzy.finance_api.model.LedgerDirection
import com.rentzy.finance_api.model.ReportRange
import com.rentzy.finance_api.model.ReportSummary
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class FinanceReportAssemblerTest {

    private val strings = FinanceStrings(AppLanguage.ID)

    @Test
    fun merges_and_sorts_income_and_expense_by_date() {
        val summary = ReportSummary(income = 850_000.0, expense = 640_000.0, net = 210_000.0, categories = emptyList())
        val expenses = listOf(
            ExpenseListItem(id = 1, category = ExpenseCategory.UTILITIES, customLabel = null, propertyName = "Kos Melati", amount = 640_000.0, date = LocalDate(2026, 8, 4)),
        )
        val income = listOf(
            PaymentLedgerRow(date = LocalDate(2026, 8, 20), amount = 850_000.0, unitLabel = "Kamar A3", tenantName = "Siti", note = "Sewa Agustus"),
        )
        val report = FinanceReportAssembler.assemble(
            summary = summary,
            expenses = expenses,
            income = income,
            range = ReportRange(2026, 8),
            propertyName = "Kos Melati",
            propertyDetail = "Jl. Melati No. 14",
            printedLabel = "1 Sep 2026 · 09.41",
            strings = strings,
        )

        assertEquals(2, report.entries.size)
        assertEquals(LocalDate(2026, 8, 4), report.entries[0].date)     // expense first (earlier)
        assertEquals(LedgerDirection.OUT, report.entries[0].direction)
        assertEquals(LedgerDirection.IN, report.entries[1].direction)
        assertEquals("Kamar A3 · Siti", report.entries[1].unitOrProperty)
        assertEquals("Agustus 2026", report.meta.periodLabel)
        assertEquals(2, report.meta.transactionCount)
    }
}
```

Confirm `FinanceStrings` exposes `monthName(month)` and `categoryLabel(ExpenseCategory)` (it does;
see the presentation package). Add small string getters if a needed label is missing (Step 3).

- [ ] **Step 2: Run to verify it fails**

Run: `./gradlew :features:finance:finance-impl:iosSimulatorArm64Test --tests "*FinanceReportAssemblerTest*"`
Expected: FAIL — `FinanceReportAssembler` does not exist.

- [ ] **Step 3: Implement the assembler**

```kotlin
package com.rentzy.finance_impl.presentation

import com.rentzy.database.dao.PaymentLedgerRow
import com.rentzy.finance_api.model.ExpenseListItem
import com.rentzy.finance_api.model.FinanceReport
import com.rentzy.finance_api.model.FinanceReportMeta
import com.rentzy.finance_api.model.LedgerDirection
import com.rentzy.finance_api.model.LedgerEntry
import com.rentzy.finance_api.model.ReportRange
import com.rentzy.finance_api.model.ReportSummary

/** Pure: turns raw report pieces into a localized [FinanceReport] for FinanceReportHtml. */
object FinanceReportAssembler {

    fun assemble(
        summary: ReportSummary,
        expenses: List<ExpenseListItem>,
        income: List<PaymentLedgerRow>,
        range: ReportRange,
        propertyName: String,
        propertyDetail: String?,
        printedLabel: String,
        strings: FinanceStrings,
    ): FinanceReport {
        val incomeEntries = income.map { r ->
            LedgerEntry(
                date = r.date,
                description = r.note?.takeIf { it.isNotBlank() } ?: strings.rentPaymentLabel,
                unitOrProperty = "${r.unitLabel} · ${r.tenantName}",
                category = strings.rentCategoryLabel,
                amount = r.amount,
                direction = LedgerDirection.IN,
            )
        }
        val expenseEntries = expenses.map { e ->
            val label = e.category?.let(strings::categoryLabel) ?: e.customLabel.orEmpty()
            LedgerEntry(
                date = e.date,
                description = label,
                unitOrProperty = e.propertyName ?: strings.allPropertiesLong,
                category = label,
                amount = e.amount,
                direction = LedgerDirection.OUT,
            )
        }
        val entries = (incomeEntries + expenseEntries).sortedBy { it.date }
        val period = "${strings.monthName(range.month)} ${range.year}"
        return FinanceReport(
            summary = summary,
            entries = entries,
            meta = FinanceReportMeta(
                propertyName = propertyName,
                propertyDetail = propertyDetail,
                periodLabel = period,
                printedLabel = printedLabel,
                transactionCount = entries.size,
            ),
        )
    }
}
```

Add to `FinanceStrings`:

```kotlin
val rentPaymentLabel get() = t("Rent payment", "Pembayaran sewa")
val rentCategoryLabel get() = t("Rent", "Sewa")
val allPropertiesLong get() = t("All properties", "Seluruh properti")
```

Confirm `monthName(Int)` is `public` in `FinanceStrings`; if it is `private`, widen it to internal/public.

- [ ] **Step 4: Run to verify it passes**

Run: `./gradlew :features:finance:finance-impl:iosSimulatorArm64Test --tests "*FinanceReportAssemblerTest*"`
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add features/finance/finance-impl
git commit -m "feat(finance): assemble localized FinanceReport from raw pieces"
```

---

## Task 8: ReportsViewModel.exportPdf + state (TDD)

**Files:**
- Modify: `features/finance/finance-impl/src/commonMain/kotlin/com/rentzy/finance_impl/presentation/ReportsState.kt`
- Modify: `features/finance/finance-impl/src/commonMain/kotlin/com/rentzy/finance_impl/presentation/ReportsViewModel.kt`
- Modify: `features/finance/finance-impl/src/commonMain/kotlin/com/rentzy/finance_impl/di/FinanceModule.kt`
- Test: `features/finance/finance-impl/src/commonTest/kotlin/com/rentzy/finance_impl/presentation/ReportsViewModelTest.kt` (create if absent)

- [ ] **Step 1: Extend the state**

Add fields to `ReportsState`:

```kotlin
val exporting: Boolean = false,
val exportError: Boolean = false,
val pdfSupported: Boolean = true,
```

- [ ] **Step 2: Write the failing test**

With fake `ReportExporter`/`FilePreviewer`, tapping export produces a path and previews it, and
flips `exporting` back to false. Provide fakes: `FakeExporter(supported=true)` recording the html
and returning a fixed path; `FakePreviewer` recording the previewed path.

```kotlin
@Test
fun export_pdf_builds_previews_and_clears_flag() = runTest {
    val exporter = FakeExporter()
    val previewer = FakePreviewer()
    val vm = reportsViewModel(exporter = exporter, previewer = previewer)
    advanceUntilIdle()
    vm.exportPdf()
    advanceUntilIdle()
    assertEquals("/caches/rentzy-report.pdf", previewer.previewed)
    assertFalse(vm.state.value.exporting)
    assertTrue(exporter.lastHtml.contains("LAPORAN KEUANGAN"))
}
```

- [ ] **Step 3: Run to verify it fails**

Run: `./gradlew :features:finance:finance-impl:iosSimulatorArm64Test --tests "*ReportsViewModelTest*"`
Expected: FAIL — `exportPdf` unresolved.

- [ ] **Step 4: Implement `exportPdf`**

Add constructor deps (exporter, previewer, repository access for income rows + expenses, settings
for currency/language, and a `now: () -> LocalDateTime` defaulting to the system clock) and the
action. Wire the report assembly:

```kotlin
fun exportPdf() {
    if (currentState.exporting || currentState.report !is Resource.Success) return
    setState { copy(exporting = true, exportError = false) }
    viewModelScope.launch(dispatchers.io) {
        runCatching {
            val range = currentState.range
            val propertyId = currentState.propertyId
            val summary = (currentState.report as Resource.Success).data
            val expenses = observeMonthExpenses(ObserveMonthExpensesUseCase.Params(range, propertyId)).first()
            val income = repository.monthIncomeRows(range, propertyId)
            val propertyName = currentState.propertyOptions.firstOrNull { it.id == propertyId }?.name
                ?: strings.allPropertiesLong
            val printed = formatPrinted(now())
            val report = FinanceReportAssembler.assemble(
                summary, expenses, income, range, propertyName,
                propertyDetail = null, printedLabel = printed, strings = strings,
            )
            val html = FinanceReportHtml.build(report, currencySymbol = "Rp", lang = language)
            val path = exporter.exportPdf("rentzy-report.pdf", html)
            previewer.present(path, "application/pdf")
        }.onFailure { e ->
            if (e !is CancellationException) setState { copy(exportError = true) }
        }
        setState { copy(exporting = false) }
    }
}
```

Provide `strings`/`language` from an injected `SettingsStore` (collect current language), a
`formatPrinted(LocalDateTime)` helper (e.g. `"1 Sep 2026 · 09.41"`), and set `pdfSupported =
exporter.isPdfSupported` in `init`. Import `kotlinx.coroutines.flow.first`. Keep the fake-friendly
seams (constructor injection) so the Step-2 test compiles.

- [ ] **Step 5: Update DI**

In `FinanceModule.kt`, change the `ReportsViewModel` provider to pass the new deps:

```kotlin
viewModel { ReportsViewModel(get(), get(), get(), get(), get(), get(), get()) }
```

Match the exact constructor order you defined (dispatchers, buildReport, observePropertyOptions,
observeMonthExpenses, repository, exporter, previewer, settingsStore …). Verify the count.

- [ ] **Step 6: Run to verify it passes**

Run: `./gradlew :features:finance:finance-impl:iosSimulatorArm64Test --tests "*ReportsViewModelTest*"`
Expected: PASS.

- [ ] **Step 7: Commit**

```bash
git add features/finance/finance-impl
git commit -m "feat(finance): ReportsViewModel.exportPdf assembles, renders, previews"
```

---

## Task 9: UI wiring + Simulator verification

**Files:**
- Modify: `features/finance/finance-impl/src/commonMain/kotlin/com/rentzy/finance_impl/presentation/ReportsSubScreen.kt`
- Modify: `features/finance/finance-impl/src/commonMain/kotlin/com/rentzy/finance_impl/presentation/FinanceStrings.kt`

- [ ] **Step 1: Add strings**

```kotlin
val generatingPdf get() = t("Preparing PDF…", "Menyiapkan PDF…")
val exportFailed get() = t("Couldn't create the PDF", "Gagal membuat PDF")
```

- [ ] **Step 2: Replace `ExportRow`**

`ReportsSubScreen` currently hides Excel and shows disabled PDF + "Bagikan laporan". Replace
`ExportRow(strings)` usage to pass state + callback, and rewrite it:

```kotlin
@Composable
private fun ExportRow(state: ReportsState, strings: FinanceStrings, onExport: () -> Unit) {
    val tokens = RentzyTheme.tokens
    if (state.pdfSupported) {
        Box(
            Modifier.fillMaxWidth().height(50.dp).clip(RoundedCornerShape(14.dp))
                .background(Color(0xFFFEE2E2))
                .clickable(enabled = !state.exporting) { onExport() },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                if (state.exporting) strings.generatingPdf else strings.exportPdf,
                color = Color(0xFFDC2626), fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelMedium,
            )
        }
        if (state.exportError) {
            Spacer(Modifier.height(6.dp))
            Text(strings.exportFailed, color = tokens.danger, style = MaterialTheme.typography.labelSmall)
        }
    } else {
        // Android: not yet available.
        DisabledExportButton(Modifier.fillMaxWidth(), strings.exportPdf, Color(0xFFFEE2E2), Color(0xFFDC2626), strings.comingSoon)
    }
}
```

Update `ReportBody` to call `ExportRow(state, strings, onExport = viewModel::exportPdf)` — pass
`state` and the callback down from `ReportsSubScreen` (thread them through `ReportBody`).

- [ ] **Step 3: Compile both targets**

Run: `./gradlew :app:shared:compileKotlinIosSimulatorArm64 :app:androidApp:assembleDebug`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 4: Run the full affected test suites**

Run: `./gradlew :libraries:database:iosSimulatorArm64Test :libraries:platform:iosSimulatorArm64Test :features:finance:finance-impl:iosSimulatorArm64Test`
Expected: all PASS.

- [ ] **Step 5: Simulator smoke test (iOS)**

Build & launch the iOS app in the Simulator (use the iOS Simulator tooling). Go to Finance →
Laporan, pick a month with data, tap **PDF**. Expected: a QuickLook preview opens showing the
branded report (Rentzy header, 3 summary cards, transaction table with in/out rows, totals). The
preview's share button saves/sends the file. Confirm no crash and the amounts match the on-screen
summary.

- [ ] **Step 6: Commit**

```bash
git add features/finance/finance-impl
git commit -m "feat(finance): active PDF export button on iOS, coming-soon on Android"
```

---

## Task 10: Fold in the earlier UI tweaks + finalize

**Files:**
- `features/finance/finance-impl/src/commonMain/kotlin/com/rentzy/finance_impl/presentation/ReportsSubScreen.kt` (already has: category card hidden when empty; Excel hidden — from before this plan)

- [ ] **Step 1: Confirm the earlier tweaks are present**

Verify `ReportsSubScreen` still hides the category card when `report.categories.isEmpty()` and no
longer renders the Excel or "Bagikan laporan" buttons. If uncommitted from before, they are
included in Task 9's commit.

- [ ] **Step 2: Final full verification**

Run: `./gradlew :app:shared:compileKotlinIosSimulatorArm64 :app:androidApp:assembleDebug`
and the three test suites from Task 9 Step 4. Expected: all green.

- [ ] **Step 3: Update the testing memory if a new pattern emerged**

If any new cross-module test-double gap surfaced (e.g. a new `PaymentDao` fake method), it is
already covered; no action unless something new appeared.

---

## Self-Review (author checklist — done)

- **Spec coverage:** header/cards/table/notes/footer (Task 5); iOS render + preview (Task 6);
  Android deferred + `isPdfSupported` gate (Tasks 1, 9); data assembly incl. new income join
  (Tasks 3, 4, 7); UI button states + Excel/Share removed (Task 9). Dropped fields (saldo, owner,
  report-no, signature, xlsx) are simply not emitted. All covered.
- **Placeholders:** none — every code step carries full code; the only `TODO` is the intentional
  Android `TODO(android-pdf)` marker.
- **Type consistency:** `FinanceReport`/`FinanceReportMeta`/`LedgerEntry`/`LedgerDirection`
  (Task 2) are used identically in Tasks 5, 7, 8. `PaymentLedgerRow` fields (Task 3) match their
  use in Tasks 4, 7. `ReportExporter.exportPdf(fileName, html)` / `FilePreviewer.present(path,
  mime)` (Task 1) match Tasks 6, 8.
- **Open verification points (flagged in-task):** exact Kotlin/Native interop member names in
  Task 6; `PaymentEntity.billId` nullability in Task 3; `FinanceStrings.monthName` visibility and
  `ReportsViewModel` constructor arity in Tasks 7–8. These are compile-time checks the implementer
  resolves against the actual code.
```
