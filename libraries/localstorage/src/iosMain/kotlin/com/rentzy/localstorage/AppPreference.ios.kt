package com.rentzy.localstorage

import platform.Foundation.NSUserDefaults

actual class AppPreference(
    private val defaults: NSUserDefaults = NSUserDefaults.standardUserDefaults,
) {
    actual fun putString(key: String, value: String) = defaults.setObject(value, key)
    actual fun getString(key: String, default: String): String =
        defaults.stringForKey(key) ?: default

    actual fun putInt(key: String, value: Int) = defaults.setInteger(value.toLong(), key)
    actual fun getInt(key: String, default: Int): Int =
        if (defaults.objectForKey(key) == null) default else defaults.integerForKey(key).toInt()

    actual fun putBoolean(key: String, value: Boolean) = defaults.setBool(value, key)
    actual fun getBoolean(key: String, default: Boolean): Boolean =
        if (defaults.objectForKey(key) == null) default else defaults.boolForKey(key)

    actual fun remove(key: String) = defaults.removeObjectForKey(key)
}
