package com.rentzy.platform

/**
 * Placeholder platform bridges. Real implementations (WorkManager notifications,
 * PdfDocument / OOXML export) land during feature development.
 */
class AndroidNotifier : Notifier {
    override fun schedule(id: Int, title: String, body: String, atEpochSeconds: Long) {
        throw NotImplementedError("Notifier is implemented during feature development")
    }

    override fun cancel(id: Int) {
        throw NotImplementedError("Notifier is implemented during feature development")
    }
}

class AndroidReportExporter : ReportExporter {
    override suspend fun exportXlsx(fileName: String, document: ReportDocument): String {
        throw NotImplementedError("ReportExporter is implemented during feature development")
    }

    override suspend fun exportPdf(fileName: String, document: ReportDocument): String {
        throw NotImplementedError("ReportExporter is implemented during feature development")
    }
}
