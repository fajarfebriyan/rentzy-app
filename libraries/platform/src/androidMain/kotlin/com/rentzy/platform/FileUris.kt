package com.rentzy.platform

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

/** Cache sub-directory for generated reports; exposed by the app's FileProvider (file_paths.xml). */
internal fun reportsDir(context: Context): File =
    File(context.cacheDir, "reports").apply { mkdirs() }

/** A content:// URI other apps can read (with a grant) for a file under [reportsDir]. */
internal fun Context.shareableUri(filePath: String): Uri =
    FileProvider.getUriForFile(this, "$packageName.fileprovider", File(filePath))
