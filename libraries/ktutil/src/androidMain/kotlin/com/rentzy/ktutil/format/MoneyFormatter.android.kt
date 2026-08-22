package com.rentzy.ktutil.format

import java.text.NumberFormat
import java.util.Currency

actual fun formatCurrency(amount: Double, currencyCode: String): String {
    return runCatching {
        NumberFormat.getCurrencyInstance().apply {
            currency = Currency.getInstance(currencyCode)
        }.format(amount)
    }.getOrElse { "$currencyCode ${amount}" }
}
