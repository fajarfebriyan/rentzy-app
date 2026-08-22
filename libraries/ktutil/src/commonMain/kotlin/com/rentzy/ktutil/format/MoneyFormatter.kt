package com.rentzy.ktutil.format

/**
 * Formats [amount] as a localized currency string for the given ISO 4217
 * [currencyCode] (e.g. "USD", "IDR"). Locale-aware grouping and symbols are
 * delegated to the platform formatter.
 */
expect fun formatCurrency(amount: Double, currencyCode: String): String
