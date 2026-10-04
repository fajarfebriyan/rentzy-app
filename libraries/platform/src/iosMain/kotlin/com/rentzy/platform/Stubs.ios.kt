package com.rentzy.platform

/** Placeholder until the WKWebView renderer lands (Task 9). */
class IosReportExporter : ReportExporter {
    override suspend fun exportPdf(fileName: String, html: String): String =
        throw NotImplementedError("iOS PDF export lands in Task 9")
}
