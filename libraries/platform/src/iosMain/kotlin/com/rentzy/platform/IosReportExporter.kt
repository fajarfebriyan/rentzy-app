package com.rentzy.platform

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import platform.CoreGraphics.CGRectInset
import platform.CoreGraphics.CGRectMake
import platform.Foundation.NSCachesDirectory
import platform.Foundation.NSError
import platform.Foundation.NSFileManager
import platform.Foundation.NSMutableData
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSUserDomainMask
import platform.Foundation.NSValue
import platform.Foundation.setValue
import platform.Foundation.writeToFile
import platform.UIKit.UIGraphicsBeginPDFContextToData
import platform.UIKit.UIGraphicsBeginPDFPageWithInfo
import platform.UIKit.UIGraphicsEndPDFContext
import platform.UIKit.UIPrintPageRenderer
import platform.UIKit.valueWithCGRect
import platform.UIKit.viewPrintFormatter
import platform.WebKit.WKNavigation
import platform.WebKit.WKNavigationDelegateProtocol
import platform.WebKit.WKWebView
import platform.WebKit.WKWebViewConfiguration
import platform.darwin.NSObject
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Renders report HTML to an A4 PDF: loads it into an offscreen WKWebView, waits for the load,
 * then paginates the web view's print formatter with UIPrintPageRenderer into PDF data.
 */
@OptIn(ExperimentalForeignApi::class)
class IosReportExporter : ReportExporter {

    // WKWebView holds its navigation delegate weakly — keep it alive for the whole render.
    private var activeLoad: LoadAwaiter? = null

    override suspend fun exportPdf(fileName: String, html: String): String = withContext(Dispatchers.Main) {
        val page = CGRectMake(0.0, 0.0, A4_WIDTH_PT, A4_HEIGHT_PT)
        val webView = WKWebView(frame = page, configuration = WKWebViewConfiguration())
        val loader = LoadAwaiter()
        activeLoad = loader
        webView.navigationDelegate = loader
        try {
            withTimeout(LOAD_TIMEOUT_MS) {
                loader.await { webView.loadHTMLString(html, baseURL = null) }
            }

            val renderer = UIPrintPageRenderer()
            renderer.addPrintFormatter(webView.viewPrintFormatter(), startingAtPageAtIndex = 0)
            // paperRect/printableRect are read-only properties; setting them via KVC is the
            // long-standing workaround (Kotlin can't subclass UIPrintPageRenderer to override them).
            renderer.setValue(NSValue.valueWithCGRect(page), forKey = "paperRect")
            // UIPrintPageRenderer ignores CSS @page margins; inset vertically so every page has them.
            renderer.setValue(NSValue.valueWithCGRect(CGRectInset(page, 0.0, PAGE_MARGIN_PT)), forKey = "printableRect")

            val pdf = NSMutableData()
            UIGraphicsBeginPDFContextToData(pdf, page, null)
            // A blank render must surface as an error, not a "successful" empty PDF.
            check(renderer.numberOfPages > 0) { "Report HTML rendered no pages" }
            for (i in 0 until renderer.numberOfPages) {
                UIGraphicsBeginPDFPageWithInfo(page, null)
                renderer.drawPageAtIndex(i, inRect = renderer.paperRect)
            }
            UIGraphicsEndPDFContext()

            val dir = reportsDir()
            NSFileManager.defaultManager.createDirectoryAtPath(dir, withIntermediateDirectories = true, attributes = null, error = null)
            val path = "$dir/$fileName"
            check(pdf.writeToFile(path, atomically = true)) { "Could not write PDF to $path" }
            path
        } finally {
            webView.navigationDelegate = null
            activeLoad = null
        }
    }

    override suspend fun clearExports() {
        withContext(Dispatchers.Default) {
            val manager = NSFileManager.defaultManager
            val dir = reportsDir()
            if (manager.fileExistsAtPath(dir)) manager.removeItemAtPath(dir, error = null)
        }
    }

    /** Reports live in their own Caches sub-directory so [clearExports] can drop them wholesale. */
    private fun reportsDir(): String =
        (NSSearchPathForDirectoriesInDomains(NSCachesDirectory, NSUserDomainMask, true).first() as String) + "/reports"

    /** Bridges WKNavigationDelegate's finish/fail callbacks to one suspending call. */
    private class LoadAwaiter : NSObject(), WKNavigationDelegateProtocol {
        private var continuation: CancellableContinuation<Unit>? = null

        suspend fun await(start: () -> Unit) = suspendCancellableCoroutine { cont ->
            continuation = cont
            start()
        }

        override fun webView(webView: WKWebView, didFinishNavigation: WKNavigation?) {
            continuation?.takeIf { it.isActive }?.resume(Unit)
            continuation = null
        }

        override fun webView(webView: WKWebView, didFailNavigation: WKNavigation?, withError: NSError) {
            continuation?.takeIf { it.isActive }
                ?.resumeWithException(IllegalStateException("Report HTML failed to load: ${withError.localizedDescription}"))
            continuation = null
        }
    }

    private companion object {
        const val A4_WIDTH_PT = 595.2
        const val A4_HEIGHT_PT = 841.8
        const val PAGE_MARGIN_PT = 24.0 // matches the HTML's @page vertical margin
        const val LOAD_TIMEOUT_MS = 20_000L
    }
}
