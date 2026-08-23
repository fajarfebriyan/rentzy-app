package com.rentzy.finance_impl.data

import com.rentzy.database.dao.ExpenseDao
import com.rentzy.database.dao.PaymentDao
import com.rentzy.database.dao.PropertyDao
import com.rentzy.database.entity.ExpenseEntity
import com.rentzy.finance_api.model.ExpenseCategory
import com.rentzy.finance_api.model.ExpenseListItem
import com.rentzy.finance_api.model.FinancePropertyOption
import com.rentzy.finance_api.model.ReportRange
import com.rentzy.finance_api.model.ReportSummary
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate

class FinanceRepository(
    private val expenseDao: ExpenseDao,
    private val paymentDao: PaymentDao,
    private val propertyDao: PropertyDao,
    private val mapper: ExpenseMapper,
    private val reportBuilder: ReportBuilder,
) {
    // ---- Expenses (14) ----

    /** Current-selected-month expenses joined to their property name (newest first). */
    fun observeMonthExpenses(range: ReportRange): Flow<List<ExpenseListItem>> {
        val (start, end) = FinanceDates.monthBounds(range)
        return combine(
            expenseDao.observeBetween(start.toString(), end.toString()),
            propertyDao.observeAll(),
        ) { expenses, properties ->
            val names = properties.associate { it.id to it.name }
            expenses.map { mapper.toListItem(it, it.propertyId?.let(names::get)) }
        }
    }

    fun observePropertyOptions(): Flow<List<FinancePropertyOption>> =
        propertyDao.observeAll().map { list -> list.map { FinancePropertyOption(it.id, it.name) } }

    // ---- Add expense (14b) ----

    suspend fun addExpense(
        amount: Double,
        category: ExpenseCategory?,
        customCategory: String?,
        propertyId: Long?,
        date: LocalDate,
    ) {
        val stored = category?.name ?: customCategory.orEmpty().trim()
        expenseDao.upsert(
            ExpenseEntity(
                propertyId = propertyId,
                category = stored,
                amount = amount,
                date = date,
            ),
        )
    }

    // ---- Report (15) ----

    suspend fun buildReport(range: ReportRange, propertyId: Long?): ReportSummary {
        val (start, end) = FinanceDates.monthBounds(range)
        val s = start.toString()
        val e = end.toString()
        val income = if (propertyId == null) {
            paymentDao.totalIncomeBetween(s, e)
        } else {
            paymentDao.totalIncomeBetweenForProperty(s, e, propertyId)
        }
        val expenseTotal = if (propertyId == null) {
            expenseDao.totalExpenseBetween(s, e)
        } else {
            expenseDao.totalExpenseBetweenForProperty(s, e, propertyId)
        }
        val rows = if (propertyId == null) {
            expenseDao.categoryTotalsBetween(s, e)
        } else {
            expenseDao.categoryTotalsBetweenForProperty(s, e, propertyId)
        }
        return reportBuilder.build(income, expenseTotal, rows)
    }
}
