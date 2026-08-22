package com.rentzy.home_api.model

/**
 * Current-month snapshot shown on the dashboard. Aggregated from payments,
 * expenses, units, bills and leases.
 */
data class DashboardSummary(
    val totalIncomeThisMonth: Double = 0.0,
    val totalExpenseThisMonth: Double = 0.0,
    val totalOutstanding: Double = 0.0,
    val occupiedUnits: Int = 0,
    val totalUnits: Int = 0,
    val upcomingDueCount: Int = 0,
    val expiringContractsCount: Int = 0,
) {
    val netThisMonth: Double get() = totalIncomeThisMonth - totalExpenseThisMonth
    val occupancyRatio: Float get() = if (totalUnits == 0) 0f else occupiedUnits.toFloat() / totalUnits
}
