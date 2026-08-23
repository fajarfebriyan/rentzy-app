package com.rentzy.property_impl.util

/** Builds `wa.me` deep links from a raw tenant phone number. Pure so it can be unit-tested;
 *  the screen opens the result via Compose `LocalUriHandler`. */
object WhatsAppLink {

    /** Reduces a phone string to bare digits and normalizes an Indonesian leading 0 to 62. */
    fun normalizeNumber(phone: String): String {
        val digits = phone.filter { it.isDigit() }
        return if (digits.startsWith("0")) "62" + digits.drop(1) else digits
    }

    /** `https://wa.me/<digits>?text=<url-encoded message>`. */
    fun build(phone: String, message: String): String {
        val number = normalizeNumber(phone)
        return "https://wa.me/$number?text=${encode(message)}"
    }

    private fun encode(text: String): String = buildString {
        for (ch in text) {
            val isUnreserved = ch.isLetterOrDigit() || ch == '-' || ch == '_' || ch == '.' || ch == '~'
            if (isUnreserved) {
                append(ch)
            } else {
                for (byte in ch.toString().encodeToByteArray()) {
                    append('%')
                    append(((byte.toInt() and 0xFF) shr 4).toString(16).uppercase())
                    append((byte.toInt() and 0x0F).toString(16).uppercase())
                }
            }
        }
    }
}
