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
