package com.rentzy.ktutil.format

import kotlin.math.abs
import kotlin.math.round

/**
 * Formats [amount] as a currency string. Uses the Indonesian convention that
 * matches the app's design (and the sibling Orion/Katalis apps): a symbol,
 * then the whole amount grouped by thousands with "." and no decimals — e.g.
 * `Rp 15.680.000`. Kept as pure common code so Android and iOS format identically
 * (platform NumberFormat produced inconsistent results like "IDR15,680,000.00").
 */
fun formatCurrency(amount: Double, currencyCode: String): String {
    val symbol = when (currencyCode.uppercase()) {
        "IDR" -> "Rp "
        "USD" -> "$"
        else -> "$currencyCode "
    }
    val whole = round(abs(amount)).toLong()
    val grouped = whole.toString()
        .reversed()
        .chunked(3)
        .joinToString(".")
        .reversed()
    val sign = if (amount < 0) "-" else ""
    return "$sign$symbol$grouped"
}
