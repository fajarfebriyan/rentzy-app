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

    override suspend fun clearExports() {
        withContext(Dispatchers.IO) { reportsDir(context).listFiles()?.forEach { it.deleteRecursively() } }
    }

    override suspend fun exportPdf(fileName: String, html: String): String = withContext(Dispatchers.Main) {
        val dir = reportsDir(context)
        val file = File(dir, fileName)
        // Render into a temp file and rename, so a viewer still holding the previous export of
        // the same month never sees a half-written file.
        val partial = File(dir, "$fileName.partial")
        val webView = WebView(context)
        try {
            // Covers load + layout + write, so a stuck print adapter surfaces as an error too.
            withTimeout(RENDER_TIMEOUT_MS) {
                suspendCancellableCoroutine { cont ->
                    webView.webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView, url: String?) {
                            if (cont.isActive) cont.resume(Unit)
                        }
                    }
                    webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
                }
                val attributes = PrintAttributes.Builder()
                    .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                    .setResolution(PrintAttributes.Resolution("pdf", "pdf", 600, 600))
                    .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                    .build()
                webView.createPrintDocumentAdapter(fileName).writePdf(attributes, partial)
            }
            check(partial.renameTo(file)) { "Could not move the PDF into place: $file" }
            file.absolutePath
        } finally {
            webView.destroy()
            partial.delete()
        }
    }

    private companion object {
        const val RENDER_TIMEOUT_MS = 30_000L
    }
}
