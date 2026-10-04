package android.print

import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/*
 * Lives in package android.print on purpose: PrintDocumentAdapter's LayoutResultCallback and
 * WriteResultCallback have package-private constructors in the SDK, and subclassing them is the
 * only way to run an adapter (e.g. WebView's) without the system print dialog. Keep all use of
 * those callbacks in this file. If a future Android release blocks it, replace
 * AndroidReportExporter's rendering (draw the WebView into android.graphics.pdf.PdfDocument)
 * without touching common code.
 */

/** Lays out and writes every page of this adapter as a PDF into [file]. Main thread only. */
internal suspend fun PrintDocumentAdapter.writePdf(attributes: PrintAttributes, file: File) {
    val signal = CancellationSignal()
    onStart()
    try {
        suspendCancellableCoroutine { cont ->
            cont.invokeOnCancellation { signal.cancel() }
            onLayout(null, attributes, signal, object : PrintDocumentAdapter.LayoutResultCallback() {
                override fun onLayoutFinished(info: PrintDocumentInfo?, changed: Boolean) {
                    if (cont.isActive) cont.resume(Unit)
                }
                override fun onLayoutFailed(error: CharSequence?) {
                    if (cont.isActive) cont.resumeWithException(IllegalStateException("PDF layout failed: $error"))
                }
                override fun onLayoutCancelled() {
                    cont.cancel()
                }
            }, null)
        }
        val output = ParcelFileDescriptor.open(
            file,
            ParcelFileDescriptor.MODE_CREATE or ParcelFileDescriptor.MODE_TRUNCATE or ParcelFileDescriptor.MODE_READ_WRITE,
        )
        try {
            suspendCancellableCoroutine { cont ->
                cont.invokeOnCancellation { signal.cancel() }
                onWrite(arrayOf(PageRange.ALL_PAGES), output, signal, object : PrintDocumentAdapter.WriteResultCallback() {
                    override fun onWriteFinished(pages: Array<out PageRange>?) {
                        if (cont.isActive) cont.resume(Unit)
                    }
                    override fun onWriteFailed(error: CharSequence?) {
                        if (cont.isActive) cont.resumeWithException(IllegalStateException("PDF write failed: $error"))
                    }
                    override fun onWriteCancelled() {
                        cont.cancel()
                    }
                })
            }
        } finally {
            output.close()
        }
    } finally {
        onFinish()
    }
}
