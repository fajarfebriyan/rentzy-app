package com.rentzy.finance_impl.presentation

import com.rentzy.platform.FilePreviewer
import com.rentzy.platform.ReportExporter
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.withTimeout

class FakeReportExporter(
    private val failWith: Throwable? = null,
    /** Simulates a platform exporter's own `withTimeout` firing (a CancellationException subclass). */
    private val timesOut: Boolean = false,
) : ReportExporter {
    var lastFileName: String? = null
    var lastHtml: String = ""
    override suspend fun exportPdf(fileName: String, html: String): String {
        failWith?.let { throw it }
        if (timesOut) withTimeout(1) { awaitCancellation() }
        lastFileName = fileName
        lastHtml = html
        return "/cache/$fileName"
    }

    override suspend fun clearExports() = Unit
}

class FakeFilePreviewer : FilePreviewer {
    var presented: Pair<String, String>? = null
    override suspend fun present(filePath: String, mimeType: String) {
        presented = filePath to mimeType
    }
}
