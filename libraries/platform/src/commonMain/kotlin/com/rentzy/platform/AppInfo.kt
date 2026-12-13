package com.rentzy.platform

/** Facts about the installed app build, read from the platform (not hardcoded). */
interface AppInfo {
    /** User-facing version, e.g. "1.0.0" (Android versionName / iOS CFBundleShortVersionString). */
    val versionName: String
}
