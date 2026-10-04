package com.rentzy.platform

/**
 * Presents a native preview for a generated document, with the platform's share/save actions
 * (iOS QuickLook; Android a PDF viewer app, falling back to the share sheet). Implementations
 * switch to the main thread themselves.
 */
interface FilePreviewer {
    /** Preview the file at [filePath]; [mimeType] e.g. "application/pdf". */
    suspend fun present(filePath: String, mimeType: String)
}
