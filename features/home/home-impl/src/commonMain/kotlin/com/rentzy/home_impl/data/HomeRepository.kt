package com.rentzy.home_impl.data

import com.rentzy.database.dao.BillDao
import com.rentzy.database.dao.ExpenseDao
import com.rentzy.database.dao.LeaseDao
import com.rentzy.database.dao.PaymentDao
import com.rentzy.database.dao.PropertyDao
import com.rentzy.database.dao.UnitDao
import com.rentzy.home_api.model.DashboardSummary
import com.rentzy.home_api.model.UpcomingBill
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlinx.coroutines.flow.first
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn

/** Aggregates the current-month dashboard snapshot from the local database. */
class HomeRepository(
    private val propertyDao: PropertyDao,
    private val paymentDao: PaymentDao,
    private val expenseDao: ExpenseDao,
    private val unitDao: UnitDao,
    private val billDao: BillDao,
    private val leaseDao: LeaseDao,
    private val upcomingBillMapper: UpcomingBillMapper,
) {
    @OptIn(ExperimentalTime::class)
    suspend fun getSummary(): DashboardSummary {
        val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
        val monthStart = LocalDate(today.year, today.month, 1)
        val monthEnd = monthStart.plus(1, DateTimeUnit.MONTH).minus(1, DateTimeUnit.DAY)
        val prevMonthStart = monthStart.minus(1, DateTimeUnit.MONTH)
        val prevMonthEnd = monthStart.minus(1, DateTimeUnit.DAY)
        val dueHorizon = today.plus(DUE_HORIZON_DAYS, DateTimeUnit.DAY)
        val expiryHorizon = today.plus(EXPIRY_HORIZON_DAYS, DateTimeUnit.DAY)

        return DashboardSummary(
            propertyCount = propertyDao.count(),
            totalIncomeThisMonth = paymentDao.totalIncomeBetween(monthStart.toString(), monthEnd.toString()),
            prevMonthIncome = paymentDao.totalIncomeBetween(prevMonthStart.toString(), prevMonthEnd.toString()),
            totalExpenseThisMonth = expenseDao.totalExpenseBetween(monthStart.toString(), monthEnd.toString()),
            totalOutstanding = billDao.totalOutstanding(),
            overdueAmount = billDao.overdueAmount(today.toString()),
            overdueBillCount = billDao.countOverdue(today.toString()),
            occupiedUnits = unitDao.countOccupied(),
            totalUnits = unitDao.count(),
            upcomingDueCount = billDao.observeDueBefore(dueHorizon.toString()).first().size,
            expiringContractsCount = leaseDao.observeExpiringBefore(expiryHorizon.toString()).first().size,
        )
    }

    @OptIn(ExperimentalTime::class)
    suspend fun getUpcomingBills(): List<UpcomingBill> {
        val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
        val horizon = today.plus(UPCOMING_HORIZON_DAYS, DateTimeUnit.DAY)
        return billDao.upcomingWithTenantUnit(horizon.toString(), UPCOMING_LIMIT)
            .map { upcomingBillMapper.toDomain(it, today) }
    }

    private companion object {
        const val DUE_HORIZON_DAYS = 7
        const val EXPIRY_HORIZON_DAYS = 30
        const val UPCOMING_HORIZON_DAYS = 14
        const val UPCOMING_LIMIT = 5
    }
}
