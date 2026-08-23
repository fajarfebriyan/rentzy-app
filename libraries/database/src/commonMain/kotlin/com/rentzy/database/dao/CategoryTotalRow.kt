package com.rentzy.database.dao

/** Sum of expense [total] grouped by its [category] string, over a date range. */
data class CategoryTotalRow(
    val category: String,
    val total: Double,
)
