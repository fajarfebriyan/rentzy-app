# Finance Report PDF Export (iOS + Android) — Design

**Date:** 2026-09-01 (revised 2026-10-04: Android added to scope)
**Status:** Approved, ready for planning
**Scope:** iOS and Android. Same flow on both: generate a PDF file, then open a native
preview with share/save.

## Goal

Let a landlord export the monthly finance report (Laporan tab) as a branded PDF and
preview/share it, matching the visual design in
`Rentzy Laporan PDF.dc.html` (reference copy under `assets/`).

The disabled export buttons ("Excel", "PDF", "Bagikan laporan", all "Coming soon") are
replaced: Excel hidden, PDF made functional on both platforms, "Bagikan laporan" removed
(the preview provides share/save).

## Non-goals (v1)

- No owner/landlord profile entity, no report number (design shows these; app has no
  data for them — dropped).
- No running balance column, no opening/closing balance ("Saldo awal/akhir", "Saldo
  Akhir Kas" card, running "Saldo" column all dropped).
- No signature block.
- No `.xlsx` export (button hidden; `exportXlsx` removed from the interface until built).
- No in-app PDF viewer on Android — we hand the file to the system (viewer app or share
  sheet).

## Fidelity decision

"Versi ringkas": reproduce the design's branding and structure using **only data the
app already has**, dropping the fields listed under Non-goals. Faithful header,
summary cards, and a chronological transaction table — minus the ledger columns the app
cannot fill.

## Rendering architecture

HTML → PDF using each platform's web engine, chosen because the design is HTML/CSS.
Layout lives in shared code; platform glue is minimal and identical in shape.

### Common (`finance-impl`)

- **`FinanceReportHtml`** — a pure builder: `(report, strings, currencyCode) -> String`.
  Ports the `.dc.html` design: inline CSS, **inline SVG logo** (from
  `rentzy-mark-white.svg`), and a **system font stack** instead of the design's Google
  Fonts (offline PDF cannot fetch remote fonts). Self-contained HTML string. All labels
  come from `FinanceStrings` (bilingual, no hardcoded copy); amounts use the shared
  `formatCurrency`. Fully unit-testable.
- **Report data model** additions for the transaction table (see Data below).
- `finance-impl` gains a dependency on `:libraries:platform`.

### Platform contract change (`libraries/platform`)

```kotlin
interface ReportExporter {
    /** Renders [html] to an A4 PDF file in the app cache and returns its absolute path. */
    suspend fun exportPdf(fileName: String, html: String): String
}

interface FilePreviewer {
    /** Presents a native preview (with share/save) for the file at [filePath]. */
    suspend fun present(filePath: String, mimeType: String)
}
```

`exportXlsx` and the `ReportDocument` model are removed. Both functions are `suspend` and
**the implementations switch to the main thread themselves** (WebView/WKWebView/UIKit are
main-thread only), so callers may invoke them from any dispatcher.

### iOS (`iosMain`)

- **`IosReportExporter`**: load HTML into an offscreen `WKWebView`; on load complete,
  paginate to A4 with `UIPrintPageRenderer` + the web view's `viewPrintFormatter`;
  render to `NSMutableData` PDF; write to the caches directory; return the path. The
  navigation delegate is held strongly for the duration (WKWebView keeps it weakly), and
  load failure / a 20 s timeout surface as exceptions.
- **`IosFilePreviewer`**: present a `QLPreviewController` (QuickLook) from the root view
  controller (same lookup as `IosSharer`). QuickLook provides share/save for free.

### Android (`androidMain`)

- **`AndroidReportExporter(context)`**: load HTML into an offscreen `WebView`; on
  `onPageFinished`, drive `webView.createPrintDocumentAdapter()` through `onLayout` →
  `onWrite` with A4 / no-margin `PrintAttributes`, writing into
  `cacheDir/reports/<fileName>`. This gives real CSS pagination (repeated table header,
  rows not split).
  - `PrintDocumentAdapter.LayoutResultCallback` / `WriteResultCallback` have
    package-private constructors in the SDK, so a tiny bridge lives in a source file
    declared in package `android.print` (`PdfPrintBridge.kt`). This is a known,
    widely-used workaround; it relies on a hidden constructor (see Risks).
- **`AndroidFilePreviewer(context)`**: build a `content://` URI with `FileProvider`
  (authority `${packageName}.fileprovider`), fire `ACTION_VIEW` (`application/pdf`,
  read-grant). If no app can view PDFs, fall back to the share sheet.
- **`AndroidSharer.shareFile`** is implemented with the same URI helper (it was a TODO).
- **App module**: declares the `FileProvider` in `AndroidManifest.xml` with
  `res/xml/file_paths.xml` exposing `cache/reports/`. `libraries/platform` androidMain
  adds `androidx.core:core-ktx` (already in the version catalog).

## Data (versi ringkas)

- Reuse existing `FinanceRepository.buildReport` (income, expense, net, categories).
- **New ledger load** for the selected month + property filter, via a new
  `LoadReportLedgerUseCase` returning `ReportLedger(expenses, income, propertyAddress)`:
  - **Expense rows** — month expenses from `expenseDao.observeBetween`, filtered by
    `propertyId` when a property is selected (same rule as
    `totalExpenseBetweenForProperty`, so table and totals agree).
  - **Income rows** — a **new `PaymentDao` join query** returning per-payment rows with
    date, amount, unit label, tenant name, note (`payments → leases → units → tenants`),
    optionally filtered by property. Mapped to a finance-api `IncomeLedgerItem` so the
    database type does not leak into presentation. This is the only new DB query.
  - `propertyAddress` — the selected property's address (blank → null), else null.
- A pure **`FinanceReportAssembler`** merges income + expense into one list sorted by
  date ascending; each row carries direction (in/out), date, description, unit·tenant
  (income) or property (expense), category, amount.
- **Report meta**: property (name + address when a single property is filtered, else
  "Seluruh properti"), period label, printed timestamp (`now`).

## UI (`ReportsSubScreen`)

- **PDF button**: active on both platforms, calling `viewModel.exportPdf(strings,
  currency)`; label switches to "Menyiapkan PDF…" while generating; an inline error text
  shows on failure.
- **"Bagikan laporan" button removed** (preview handles sharing). Excel already hidden.
- The category card is hidden when there are no expenses (done earlier).

## ViewModel (`ReportsViewModel`)

- New `exportPdf(strings, currencyCode)`: load ledger → `FinanceReportAssembler` →
  `FinanceReportHtml.build` → `exporter.exportPdf(fileName, html)` →
  `previewer.present(path, "application/pdf")`.
- State: `exporting: Boolean`, `exportError: Boolean`.
- Clock is injected (`now: () -> LocalDateTime`) for testability.

## Testing (TDD)

- **`FinanceReportHtml` (commonTest)**: key content — property/period text, formatted
  totals, income + expense rows, HTML escaping, localized labels.
- **`PaymentDao.ledgerBetween*` (database commonTest)**: in-memory Room harness — a
  payment yields a row with the right unit/tenant; out-of-window and other-property
  payments excluded.
- **Repository / use case**: property filter narrows expenses; income rows mapped.
- **`FinanceReportAssembler`**: merge + sort + labels.
- **`ReportsViewModel.exportPdf`**: fakes for exporter/previewer — HTML produced,
  preview called with the returned path, `exporting` reset, error flag on failure.
- **WebView/WKWebView → PDF**: platform glue; not unit-tested. Verified manually on the
  iOS Simulator and an Android emulator: a valid multi-page PDF opens in the preview.

## Risks / notes

- **Android hidden constructor**: `LayoutResultCallback()`/`WriteResultCallback()` are
  `@hide` at runtime. Widely used (e.g. react-native-html-to-pdf) and works on current
  Android, but a future release could block it. Mitigation: the bridge is isolated in one
  file; if it breaks, swap to drawing the WebView into `android.graphics.pdf.PdfDocument`
  page by page (loses smart page breaks) without touching common code.
- **Fonts**: brand font (Plus Jakarta Sans) is not bundled; PDF uses the system stack.
- **A4 vs Letter**: v1 pins A4 (design uses A4). Paper choice is not exposed.
- **Async web load**: exporters must await load completion before rendering, or the PDF
  is blank. Continuation-bridged on both platforms, with a timeout.
