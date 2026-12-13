package com.rentzy.platform

import android.content.Context

class AndroidAppInfo(private val context: Context) : AppInfo {
    override val versionName: String by lazy {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
            .getOrNull()
            .orEmpty()
    }
}
