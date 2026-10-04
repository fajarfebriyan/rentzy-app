package com.rentzy.platform

import android.content.Context
import android.print.PrintAttributes
import android.print.writePdf
import android.webkit.WebView
import android.webkit.WebViewClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.File
import kotlin.coroutines.resume

/**
 * Renders report HTML to an A4 PDF: loads it into an offscreen WebView, then drives the
 * WebView's PrintDocumentAdapter headlessly (see android.print.writePdf) into the app cache.
 * The print path keeps real CSS pagination: repeated table header, rows never split.
 */
class AndroidReportExporter(private val context: Context) : ReportExporter {

    override suspend fun exportPdf(fileName: String, html: String): String = withContext(Dispatchers.Main) {
        val file = File(reportsDir(context), fileName)
        val webView = WebView(context)
        try {
            withTimeout(LOAD_TIMEOUT_MS) {
                suspendCancellableCoroutine { cont ->
                    webView.webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView, url: String?) {
                            if (cont.isActive) cont.resume(Unit)
                        }
                    }
                    webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
                }
            }
            val attributes = PrintAttributes.Builder()
                .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                .setResolution(PrintAttributes.Resolution("pdf", "pdf", 600, 600))
                .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                .build()
            webView.createPrintDocumentAdapter(fileName).writePdf(attributes, file)
            file.absolutePath
        } finally {
            webView.destroy()
        }
    }

    private companion object {
        const val LOAD_TIMEOUT_MS = 20_000L
    }
}
