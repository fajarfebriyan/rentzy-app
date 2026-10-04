package com.rentzy.platform

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import platform.Foundation.NSURL
import platform.QuickLook.QLPreviewController
import platform.QuickLook.QLPreviewControllerDataSourceProtocol
import platform.QuickLook.QLPreviewItemProtocol
import platform.UIKit.UIApplication
import platform.UIKit.UIViewController
import platform.darwin.NSInteger
import platform.darwin.NSObject

/** Shows a generated file in QuickLook, which brings its own share/save/print actions. */
class IosFilePreviewer : FilePreviewer {

    // QLPreviewController holds its data source weakly — keep the current one alive.
    private var dataSource: SingleItemSource? = null

    override suspend fun present(filePath: String, mimeType: String) = withContext(Dispatchers.Main) {
        val source = SingleItemSource(NSURL.fileURLWithPath(filePath))
        dataSource = source
        val controller = QLPreviewController()
        controller.dataSource = source
        val presenter = checkNotNull(topViewController()) { "No view controller to present the preview from" }
        presenter.presentViewController(controller, animated = true, completion = null)
    }

    private class SingleItemSource(private val url: NSURL) : NSObject(), QLPreviewControllerDataSourceProtocol {
        override fun numberOfPreviewItemsInPreviewController(controller: QLPreviewController): NSInteger = 1

        override fun previewController(controller: QLPreviewController, previewItemAtIndex: NSInteger): QLPreviewItemProtocol =
            // NSURL adopts QLPreviewItem (QuickLook category), so this cast holds at runtime.
            url as QLPreviewItemProtocol
    }

    /** The front-most presented controller, so presenting works even over a sheet. */
    private fun topViewController(): UIViewController? {
        var top = UIApplication.sharedApplication.keyWindow?.rootViewController
        while (top?.presentedViewController != null) top = top.presentedViewController
        return top
    }
}
