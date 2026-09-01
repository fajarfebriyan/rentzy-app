# Finance Report PDF Export (iOS) — Design

**Date:** 2026-09-01
**Status:** Approved, ready for planning
**Scope:** iOS only. Android deferred (UI shows "Segera hadir").

## Goal

Let a landlord export the monthly finance report (Laporan tab) as a branded PDF and
preview/share it, matching the visual design in
`Rentzy Laporan PDF.dc.html` (reference copy under `assets/`).

The three disabled export buttons ("Excel", "PDF", "Bagikan laporan", all "Coming
soon") are replaced: Excel hidden, PDF made functional on iOS, "Bagikan laporan"
removed (the preview provides share/save).

## Non-goals (v1)

- No owner/landlord profile entity, no report number (design shows these; app has no
  data for them — dropped).
- No running balance column, no opening/closing balance ("Saldo awal/akhir", "Saldo
  Akhir Kas" card, running "Saldo" column all dropped).
- No signature block.
- No `.xlsx` export (button hidden; `exportXlsx` removed from the interface until built).
- No Android implementation (stub + TODO flag; UI gated to "Segera hadir").

## Fidelity decision

"Versi ringkas": reproduce the design's branding and structure using **only data the
app already has**, dropping the fields listed under Non-goals. Faithful header,
summary cards, category table, and a chronological transaction table — minus the
ledger columns the app cannot fill.

## Rendering architecture

HTML → PDF via `WKWebView`, chosen because the design is HTML/CSS. Layout lives in
shared code; iOS glue is minimal.

### Common (`finance-impl`)

- **`FinanceReportHtml`** — a pure builder: `(report, transactions, meta, strings,
  currency) -> String`. Ports the `.dc.html` design: inline CSS, **inline SVG logo**
  (from `rentzy-mark-white.svg`), and a **system font stack** (`-apple-system,
  system-ui, sans-serif`) instead of the design's Google Fonts (offline PDF cannot
  fetch remote fonts). Self-contained HTML string. Fully unit-testable.
- **Report data model** additions for the transaction table (see Data below).

### Platform contract change (`libraries/platform`)

`ReportExporter` becomes:

```kotlin
interface ReportExporter {
    /** Renders [html] to a PDF file and returns its absolute path. */
    suspend fun exportPdf(fileName: String, html: String): String
    /** Whether PDF export is implemented on this platform (gates the UI). */
    val isPdfSupported: Boolean
}
```

`exportXlsx` and the `ReportDocument` model are removed (unused once PDF takes HTML).

New platform interface for preview:

```kotlin
interface FilePreviewer {
    /** Presents a native preview (with share/save) for the file at [filePath]. */
    fun present(filePath: String, mimeType: String)
}
```

### iOS (`iosMain`)

- **`IosReportExporter`**: load HTML into an offscreen `WKWebView`; on load complete,
  paginate to A4 with `UIPrintPageRenderer` + the web view's `viewPrintFormatter`;
  render to `NSMutableData` PDF; write to the caches directory; return the path.
  `isPdfSupported = true`. The load→render is async — bridge the WKWebView navigation
  callback to the `suspend` function via a continuation.
- **`IosFilePreviewer`**: present a `QLPreviewController` (QuickLook) for the file from
  the root view controller (reuse the root-VC lookup pattern in `IosSharer`).
  QuickLook provides the share/save affordance for free.

### Android (`androidMain`)

- **`AndroidReportExporter.exportPdf`**: keep throwing, with a clear
  `// TODO(android-pdf): render via android.print / PdfDocument in a later milestone`.
  `isPdfSupported = false`.
- **`AndroidFilePreviewer`**: no-op (never invoked while `isPdfSupported = false`).

## Data (versi ringkas)

- Reuse existing `FinanceRepository.buildReport` (income, expense, net, categories).
- **New transaction list** for the selected month + property filter:
  - **Expense rows** — from `expenseDao.observeBetween` (already available: date,
    amount, category, property name).
  - **Income rows** — a **new `PaymentDao` join query** returning per-payment rows
    with date, amount, unit label, tenant name (`payments → leases → units → tenants`),
    optionally filtered by property. This is the only new DB query.
  - Merged and sorted by date ascending into one list; each row carries direction
    (in/out), date, description, unit/tenant (income) or property (expense), category,
    amount.
- **Report meta**: property (name; address + unit count when a single property is
  filtered, else "Semua properti"), period label, printed timestamp (`now`).

## UI (`ReportsSubScreen`)

- **PDF button**: when `exporter.isPdfSupported` (iOS) it is an active button calling
  `viewModel.exportPdf()`, with a loading state while generating and an error surface
  on failure. When not supported (Android) it stays the disabled "Segera hadir" pill.
- **"Bagikan laporan" button removed** (preview handles sharing). Excel already hidden.
- The category card is already hidden when there are no expenses (done earlier).

## ViewModel (`ReportsViewModel`)

- New `exportPdf()`: assemble report + transactions + meta → `FinanceReportHtml.build`
  → `exporter.exportPdf(fileName, html)` → `previewer.present(path, "application/pdf")`.
- State: `exporting: Boolean` and a one-shot error/event.

## Testing (TDD)

- **`FinanceReportHtml` (commonTest)**: assert key content — property/period text,
  formatted totals, at least one income and one expense transaction row, category
  rows, and that dropped sections are absent. Pure string builder → high coverage.
- **Transaction assembly (repository)**: the new income-row join, via the in-memory
  Room harness (`newTestDatabase`) or fakes — a tenant payment yields a row with the
  right unit/tenant; property filter narrows correctly.
- **WKWebView → PDF**: iOS-only glue; not unit-tested (no infra). Verified by running
  in the iOS Simulator and confirming a valid PDF opens in the preview.

## Risks / notes

- **Fonts**: brand font (Plus Jakarta Sans) is not bundled; PDF uses the system stack.
  Acceptable for v1; bundling the font for exact brand match is a later option.
- **A4 vs Letter**: v1 pins A4 (design uses A4). Paper choice is not exposed.
- **WKWebView async**: exporter must await navigation completion before rendering, or
  the PDF is blank. Continuation-bridged in the iOS impl.
