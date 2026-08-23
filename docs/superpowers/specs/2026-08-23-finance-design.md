# Keuangan (Finance) Feature — Design Spec

**Date:** 2026-08-23
**Status:** Approved for planning
**Feature:** `features/finance` (new: `finance-api` + `finance-impl`)
**Design source:** Claude Design project `f72a1b61-f46c-40b7-9e27-9fb83078ee15` — `Rentzy.dc.html`
screens **14 / 14b / 15** (KEUANGAN section) + `Rentzy Prototype.dc.html` flow (`isKeuangan` / `isLaporan`
toggle), `support.js`.
**PRD:** `docs/superpowers/prd/2026-08-21-rentzy-design.md` §6.6 (Expenses) + §6.7 (Reports).

---

## 1. Goal

Build the **Keuangan (Finance)** feature on the pink/coral design system: record expenses, see the
month's total, and view an income / expense / **net profit** report with a per-category breakdown and
functional month + property filters. Replaces the current `KEUANGAN` tab placeholder
(`RentzyEmptyState(strings.finance, strings.comingSoon)` in `RentzyApp.kt`).

Follows the established feature template — `-api` (read-models) + `-impl` (data → domain → presentation),
Koin DI, in-code `FinanceStrings` i18n (EN/ID), both targets compiling — mirroring the Property and Bills
features.

---

## 2. Scope

### In scope — one tab, two sub-views + a sheet

The `KEUANGAN` tab renders `FinanceScreen`, which hosts a **pill toggle** ("Pengeluaran" | "Laporan")
switching two sub-views. The bottom bar stays on the Keuangan tab for both (no route change — matches the
prototype's `isKeuangan` / `isLaporan` state within one tab).

| # | Sub-view / sheet | Content | Data |
|---|------------------|---------|------|
| 14 | **Pengeluaran** (expenses) | `Total pengeluaran · <month>` card (current month) + expense cards (category label, property, − amount, colored letter avatar) + `+ Tambah pengeluaran` | real expenses (current month) via `ExpenseDao` |
| 14b | **Tambah pengeluaran** | `ModalBottomSheet` over the expenses view: amount input + quick-add chips, category chips (5 presets + `+ Kategori` custom), property dropdown, date, **Simpan pengeluaran** | write (expense) |
| 15 | **Laporan** (reports) | month stepper + property dropdown (both functional); income / expense / **net** cards; "Pengeluaran per kategori" bars; export row **Excel / PDF / Bagikan** — **visible but disabled** | read: income (payments) + expense (expenses), grouped by category |

### Decisions locked in (from brainstorming)

- **Export deferred.** No real `.xlsx` / PDF / file-share in this feature — the PDF/export layout is
  designed separately later. The Excel / PDF / **Bagikan laporan** buttons are rendered exactly as
  designed but **disabled** (non-functional; a "segera hadir" / "coming soon" hint on tap). Layout is
  preserved so nothing shifts when export lands.
- **Categories:** 5 localized **presets** (Maintenance / Utilities / Staff / Tax / Other) as stable keys,
  plus `+ Kategori` **free-text custom** (stored as its literal string, one-off — not persisted for reuse).
- **Report filters:** month stepper **and** property dropdown both functional (re-query income, expense,
  net, and the category breakdown).
- **Expenses list:** always the **current month** (list + total card). Month selection is a Reports-only
  concern.

### Deferred / out of scope

- Real `.xlsx` (OOXML) / PDF (`PdfDocument` / `PDFKit`) export and file sharing
  (`Sharer.shareFile` / `ReportExporter` stay stubbed) — dedicated follow-up once the export/PDF layout is
  designed.
- Persisting custom categories for reuse / a category manager.
- Editing / deleting expenses (add + list only for now).
- Sharing the report even as plain text (deferred with the rest of export).
- Income detail / income list screen — income appears only as the report aggregate.
- Any networking / auth / cloud sync (repo guardrail).

---

## 3. Navigation

`KEUANGAN` stays a top-level tab; its placeholder is replaced by `FinanceScreen`. No new routes.

| Route | Screen | Bottom bar |
|-------|--------|-----------|
| `KEUANGAN` (top-level) | `FinanceScreen` = Pengeluaran / Laporan toggle | shown (Keuangan active) |

- The **Pengeluaran ↔ Laporan** switch is in-composable state inside `FinanceScreen` (a pill toggle),
  not navigation — mirrors the prototype where both views keep the Keuangan tab highlighted.
- **Add expense (14b)** is a `ModalBottomSheet` inside the Pengeluaran sub-view driven by sheet state —
  matches the design's sheet-over-list (mirrors Bills' `RecordPaymentSheet`). No route.
- **Wiring:** Home `onAddExpense` already routes to the `KEUANGAN` tab (`RentzyApp.kt:91`); it now lands
  on the real Pengeluaran view. No Home change required.

---

## 4. Architecture & modules

New feature split mirroring Property/Bills, registered in `settings.gradle.kts` + the app's Koin setup:

```
features/finance/finance-api        com.rentzy.finance_api
  model/   ExpenseListItem, ExpenseCategory, ReportSummary, CategoryBreakdown,
           FinancePropertyOption, ReportRange                                  (§7)
features/finance/finance-impl       com.rentzy.finance_impl
  data/        FinanceRepository, ExpenseMapper, ReportBuilder (pure)
  domain/      ObserveMonthExpensesUseCase, AddExpenseUseCase,
               BuildReportUseCase, ObservePropertyOptionsUseCase
  presentation/ FinanceScreen (toggle host)
               ExpensesSubScreen / State / ViewModel        (14)
               AddExpenseSheet / State / ViewModel           (14b)
               ReportsSubScreen / State / ViewModel          (15)
               FinanceStrings                                (EN/ID)
  di/          financeModule
```

Each sub-view: `BaseViewModel<State>` + `Resource<T>` for async lists/reports (mirrors Home/Property/Bills).
One clear responsibility per ViewModel; no ViewModel reaches into another feature's `-impl`. `FinanceScreen`
is a thin host owning the toggle state and the two sub-screens; each sub-screen owns its own `koinViewModel()`.

---

## 5. Data layer

### DAOs (shared `libraries/database`) — **no schema change**

`ExpenseEntity` already exists (`id, propertyId?, category, amount, date, note?`). No entity or DB-version
change. `FinanceRepository` injects `ExpenseDao`, `PaymentDao`, and read-only `PropertyDao`.

Add missing query methods:

- **`ExpenseDao`** (has `observeAll`, `observeByProperty`, `totalExpenseBetween`, `upsert`):
  - `fun observeBetween(start: String, end: String): Flow<List<ExpenseEntity>>` — month list (newest first).
  - `suspend fun categoryTotalsBetween(start, end): List<CategoryTotalRow>` — `SELECT category,
    SUM(amount) AS total FROM expenses WHERE date BETWEEN … GROUP BY category` for the report bars.
  - Property-filtered variants for the report filter: `totalExpenseBetweenForProperty(...)`,
    `categoryTotalsBetweenForProperty(...)` (add `AND propertyId = :propertyId`).
  - New projection row `CategoryTotalRow(category: String, total: Double)` (DAO row class, like
    `LeaseOptionRow`).
- **`PaymentDao`** (has `totalIncomeBetween`):
  - `suspend fun totalIncomeBetweenForProperty(start, end, propertyId): Double` — join
    `payments → leases (leaseId) → units (unitId)` filtered on `units.propertyId = :propertyId`, so the
    report's property filter also filters income.
- **`PropertyDao.observeAll`** → property options (form dropdown + report filter).

Dates are stored/queried as `String` (ISO `LocalDate.toString()`), consistent with existing
`totalExpenseBetween` / `totalIncomeBetween` signatures.

### Mappers / builders (pure, unit-testable)

- **`ExpenseMapper`** builds `ExpenseListItem` from `ExpenseEntity` + optional joined property name:
  resolves category label (preset key → `FinanceStrings` label, or literal custom string as-is), letter
  avatar (first char of label) + deterministic `iconBg`/`iconFg` per category, formatted amount.
- **`ReportBuilder`** builds `ReportSummary` from income total + expense total + `CategoryTotalRow`s:
  `net = income − expense`; per-category `pct` = `amount / maxCategoryAmount` (bar width relative to the
  largest category); assigns a bar color per category; sorts descending; **top-N** categories with the
  remainder folded into an "Lainnya / Other" bucket (N = 6, matching the preset+custom cardinality — a
  documented, tweakable constant).

---

## 6. Domain use-cases

- `ObserveMonthExpensesUseCase(month)` → `Flow<List<ExpenseListItem>>` for the current month (list) plus
  the month total for the card (repository exposes both; total via `totalExpenseBetween`).
- `AddExpenseUseCase(amount, category, propertyId?, date, note?)` → inserts an `ExpenseEntity`.
  `category` is either a preset **key** (`ExpenseCategory.name`) or a literal custom string. Validates
  amount > 0 and a non-blank category.
- `BuildReportUseCase(range: ReportRange, propertyId: Long?)` → `ReportSummary`: pulls income
  (`totalIncomeBetween[ForProperty]`), expense total + category totals (`ExpenseDao` variants) for the
  month bounds, runs `ReportBuilder`. Re-runs when the month stepper or property dropdown changes.
- `ObservePropertyOptionsUseCase()` → `Flow<List<FinancePropertyOption>>` — a leading `Semua`/`All`
  (id = null) + properties from `PropertyDao.observeAll`.

Month bounds: `ReportRange(year, month)` → `[firstOfMonth, lastOfMonth]` via kotlinx-datetime
(`LocalDate` first day + `plus(1, MONTH)` − 1 day, or `dayOfMonth` length). Current-month expenses reuse
the same bounds helper.

---

## 7. finance-api read-models

```kotlin
/** Stable preset keys; localized label via FinanceStrings. Custom categories are stored as literal strings. */
enum class ExpenseCategory { MAINTENANCE, UTILITIES, STAFF, TAX, OTHER }

data class ExpenseListItem(
    val id: Long,
    val categoryLabel: String,      // resolved: preset label or literal custom text
    val propertyName: String?,      // null = no property
    val amount: Double,
    val date: LocalDate,
    val letter: String,             // avatar letter
    val iconBg: String, val iconFg: String,   // hex tokens (design uses per-row colored avatars)
)

data class CategoryBreakdown(
    val label: String, val amount: Double,
    val pct: Float,                 // 0f..1f, relative to the largest category (bar width)
    val color: String,              // hex bar color
)

data class ReportSummary(
    val income: Double, val expense: Double, val net: Double,   // net = income − expense
    val categories: List<CategoryBreakdown>,
)

data class FinancePropertyOption(val id: Long?, val name: String)  // id null = "Semua" / "All"
data class ReportRange(val year: Int, val month: Int)             // month stepper target
```

---

## 8. Design-system reuse

Reuse existing components — no material-icons where the design uses inline SVG/letter avatars:
`RentzyFilterChips` / a pill toggle for Pengeluaran|Laporan and category chips, `RentzyFormScaffold` +
`RentzyFieldLabel` patterns for the sheet fields, `ModalBottomSheet` (as in Bills' record-payment),
`formatCurrency` (`ktutil`). Add small local primitives (letter avatar, category-bar row, month stepper,
summary/net cards) only if not already reusable. Export buttons reuse the existing button styling but in a
**disabled** state (reduced opacity + non-clickable + "segera hadir" hint).

---

## 9. Cross-cutting requirements

- **i18n:** `FinanceStrings(language)` `when(AppLanguage)` EN/ID, read via `SettingsStore.language`
  (`koinInject` + `collectAsState`). No composeResources for strings (packaging limitation). Zero
  hardcoded user-facing strings, including category preset labels, the toggle labels, month names, the
  "Semua/All" option, the export "coming soon" hint, and empty-state copy.
- **Currency:** amounts via `formatCurrency(amount, currencyCode)`; currency code from settings.
- **Dates:** locale-aware month label for the stepper and the expenses total card.
- **Both targets compile:** every change works on `androidMain` + `iosMain`; no new `expect`/`actual`
  expected. Verify with `:app:androidApp:assembleDebug` and
  `:app:shared:compileKotlinIosSimulatorArm64`.
- **Tests** (`:module:testAndroidHostTest`, JVM host, fake DAOs — mirrors Home/Property/Bills):
  - `ReportBuilder`: net math (income − expense), pct relative to largest, descending sort, top-N with
    remainder bucket, preset + custom category grouping side by side, empty (no expenses/income).
  - `ExpenseMapper`: preset key → localized label; custom literal passed through; letter/color derivation.
  - `AddExpenseUseCase`: preset key stored, custom text stored, amount > 0 validation, blank-category reject.
  - ViewModels: expenses (loading → success/empty; month total), add-expense (validation, save clears
    sheet), reports (month stepping re-queries; property switch re-queries; disabled export is inert).

---

## 10. Definition of done

- Keuangan tab shows the **Pengeluaran | Laporan** toggle; bottom bar stays on Keuangan for both.
- Pengeluaran view lists the **current month's** expenses (category label, property, − amount) and the
  `Total pengeluaran · <month>` card reconciles with them.
- Adding an expense — preset **or** custom category, with property + date — persists and appears in the
  list instantly; the total updates.
- Laporan view shows real **income / expense / net** and a per-category bar breakdown; the **month stepper**
  and **property dropdown** both re-query all figures.
- Export row (Excel / PDF / Bagikan) is rendered per the design but **disabled** with a coming-soon hint;
  no export/file-share code is added.
- Fully EN/ID, no hardcoded strings; currency + month labels locale-aware.
- Both targets compile; the §9 tests pass.

---

## 11. Known follow-ups (not this feature)

- Real report export: `.xlsx` (OOXML zip), PDF (`PdfDocument` / `PDFKit`), and file share
  (`Sharer.shareFile` via FileProvider / NSURL) — after the export/PDF layout is designed (PRD §6.7, §8).
- Persisted / manageable custom categories.
- Editing & deleting expenses.
- Property-filtered income relies on the `payments → leases → units` join; revisit if a lease/tenant
  `-api` later owns that read.
- Income detail view, if the product wants income line-items beyond the report aggregate.
