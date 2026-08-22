package com.rentzy.platform

/** A simple tabular document to be exported as .xlsx or PDF. */
data class ReportDocument(
    val title: String,
    val headers: List<String>,
    val rows: List<List<String>>,
)

/**
 * Exports a [ReportDocument] to a file and returns the absolute path of the
 * written file. `.xlsx` is OOXML (a zip of XML); PDF uses the platform's drawing
 * API (Android `PdfDocument` / iOS `PDFKit`).
 *
 * NOTE: platform implementations are stubbed and completed during feature work.
 */
interface ReportExporter {
    suspend fun exportXlsx(fileName: String, document: ReportDocument): String
    suspend fun exportPdf(fileName: String, document: ReportDocument): String
}
