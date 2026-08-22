package com.rentzy.platform

import android.content.Context
import android.content.Intent

class AndroidSharer(private val context: Context) : Sharer {

    override fun shareText(text: String) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(sendIntent, null).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    override fun shareFile(filePath: String, mimeType: String) {
        // TODO: implement via androidx FileProvider content URIs during feature work.
        throw NotImplementedError("shareFile is implemented during feature development")
    }
}
