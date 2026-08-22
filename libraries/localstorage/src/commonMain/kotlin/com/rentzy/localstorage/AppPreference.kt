package com.rentzy.localstorage

/**
 * Thin key-value store for small app preferences (language, currency, reminder
 * offsets). Backed by SharedPreferences on Android and NSUserDefaults on iOS.
 *
 * Construct via DI only — the platform actuals declare their own constructors.
 */
expect class AppPreference {
    fun putString(key: String, value: String)
    fun getString(key: String, default: String): String
    fun putInt(key: String, value: Int)
    fun getInt(key: String, default: Int): Int
    fun putBoolean(key: String, value: Boolean)
    fun getBoolean(key: String, default: Boolean): Boolean
    fun remove(key: String)
}
