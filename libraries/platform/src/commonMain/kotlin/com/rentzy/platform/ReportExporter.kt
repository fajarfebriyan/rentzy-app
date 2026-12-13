package com.rentzy.platform

/**
 * Renders a finished HTML document (produced by the shared FinanceReportHtml builder) to an
 * A4 PDF. iOS uses WKWebView + UIPrintPageRenderer; Android uses WebView + PrintDocumentAdapter.
 * Implementations switch to the main thread themselves, so call from any dispatcher.
 */
interface ReportExporter {
    /** Renders [html] to a PDF named [fileName] in the app cache; returns its absolute path. */
    suspend fun exportPdf(fileName: String, html: String): String

    /** Deletes every report this app has exported (part of "clear all data"). */
    suspend fun clearExports()
}
