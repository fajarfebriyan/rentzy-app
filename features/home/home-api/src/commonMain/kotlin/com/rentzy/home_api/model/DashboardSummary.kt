package com.rentzy.home_api.model

/**
 * Current-month snapshot shown on the dashboard. Aggregated from payments,
 * expenses, units, bills and leases.
 */
data class DashboardSummary(
    val propertyCount: Int = 0,
    val totalIncomeThisMonth: Double = 0.0,
    val prevMonthIncome: Double = 0.0,
    val totalExpenseThisMonth: Double = 0.0,
    val totalOutstanding: Double = 0.0,
    val overdueAmount: Double = 0.0,
    val overdueBillCount: Int = 0,
    val occupiedUnits: Int = 0,
    val totalUnits: Int = 0,
    val upcomingDueCount: Int = 0,
    val expiringContractsCount: Int = 0,
) {
    /** True when the landlord has no properties yet — drives the Beranda empty state. */
    val isEmpty: Boolean get() = propertyCount == 0
    val netThisMonth: Double get() = totalIncomeThisMonth - totalExpenseThisMonth
    val occupancyRatio: Float get() = if (totalUnits == 0) 0f else occupiedUnits.toFloat() / totalUnits

    /** Growth vs previous month as a ratio (0.12 = +12%), or null if no baseline. */
    val incomeTrendRatio: Float?
        get() = if (prevMonthIncome <= 0.0) null
        else ((totalIncomeThisMonth - prevMonthIncome) / prevMonthIncome).toFloat()
}
