package com.rentzy.platform

import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication

class IosSharer : Sharer {

    override fun shareText(text: String) {
        val controller = UIActivityViewController(
            activityItems = listOf(text),
            applicationActivities = null,
        )
        rootViewController()?.presentViewController(controller, animated = true, completion = null)
    }

    override fun shareFile(filePath: String, mimeType: String) {
        // TODO: share an NSURL to the file via UIActivityViewController during feature work.
        throw NotImplementedError("shareFile is implemented during feature development")
    }

    private fun rootViewController() =
        UIApplication.sharedApplication.keyWindow?.rootViewController
}
