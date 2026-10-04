package com.rentzy.platform

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Opens a generated file in the user's viewer app (e.g. a PDF viewer, which offers share/save).
 * Devices without a viewer for the type fall back to the share sheet.
 */
class AndroidFilePreviewer(
    private val context: Context,
    private val sharer: Sharer,
) : FilePreviewer {

    override suspend fun present(filePath: String, mimeType: String) = withContext(Dispatchers.Main) {
        val view = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(context.shareableUri(filePath), mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(view)
        } catch (_: ActivityNotFoundException) {
            sharer.shareFile(filePath, mimeType)
        }
    }
}
