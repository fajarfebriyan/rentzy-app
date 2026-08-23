package com.rentzy.property_impl.util

import kotlin.test.Test
import kotlin.test.assertEquals

class WhatsAppLinkTest {

    @Test
    fun strips_spaces_dashes_and_plus_into_bare_digits() {
        assertEquals("6281234567890", WhatsAppLink.normalizeNumber("+62 812-3456-7890"))
    }

    @Test
    fun converts_leading_zero_to_indonesian_country_code() {
        assertEquals("62812345678", WhatsAppLink.normalizeNumber("0812345678"))
    }

    @Test
    fun builds_encoded_wa_me_url_with_message() {
        val url = WhatsAppLink.build("+62 812-3456-7890", "Halo Budi & Co")
        assertEquals("https://wa.me/6281234567890?text=Halo%20Budi%20%26%20Co", url)
    }
}
