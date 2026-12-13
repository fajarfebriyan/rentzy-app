package com.rentzy.platform

import platform.Foundation.NSBundle

class IosAppInfo : AppInfo {
    override val versionName: String by lazy {
        NSBundle.mainBundle.objectForInfoDictionaryKey("CFBundleShortVersionString") as? String ?: ""
    }
}
