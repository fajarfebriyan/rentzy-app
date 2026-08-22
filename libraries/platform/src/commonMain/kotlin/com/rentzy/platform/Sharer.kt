package com.rentzy.platform

/**
 * Opens the OS native share sheet. Used for sending bills/reminders to tenants
 * (e.g. WhatsApp) and for sharing exported report files.
 */
interface Sharer {
    /** Share plain [text] (e.g. a prefilled bill reminder). */
    fun shareText(text: String)

    /** Share a file located at [filePath] with the given [mimeType]. */
    fun shareFile(filePath: String, mimeType: String)
}
