package com.rentzy.platform

/**
 * Placeholder platform bridges. Real implementations (PDFKit / OOXML export)
 * land during feature development.
 */
class IosReportExporter : ReportExporter {
    override suspend fun exportXlsx(fileName: String, document: ReportDocument): String {
        throw NotImplementedError("ReportExporter is implemented during feature development")
    }

    override suspend fun exportPdf(fileName: String, document: ReportDocument): String {
        throw NotImplementedError("ReportExporter is implemented during feature development")
    }
}
