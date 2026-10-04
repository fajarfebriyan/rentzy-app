package com.rentzy.finance_impl.data

import com.rentzy.database.dao.ExpenseDao
import com.rentzy.database.dao.PaymentDao
import com.rentzy.database.dao.PropertyDao
import com.rentzy.database.entity.ExpenseEntity
import com.rentzy.finance_api.model.ExpenseCategory
import com.rentzy.finance_api.model.ExpenseFormData
import com.rentzy.finance_api.model.ExpenseListItem
import com.rentzy.finance_api.model.FinancePropertyOption
import com.rentzy.finance_api.model.IncomeLedgerItem
import com.rentzy.finance_api.model.ReportLedger
import com.rentzy.finance_api.model.ReportRange
import com.rentzy.finance_api.model.ReportSummary
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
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

    // ---- Add / edit / delete expense (14b) ----

    /** Insert ([id] 0) or update ([id] > 0) an expense. On update the row keeps its [id] and
     *  original [date]; the caller passes that date back so an edit doesn't reset it. */
    suspend fun saveExpense(
        id: Long,
        amount: Double,
        category: ExpenseCategory?,
        customCategory: String?,
        propertyId: Long?,
        date: LocalDate,
    ) {
        val stored = category?.name ?: customCategory.orEmpty().trim()
        expenseDao.upsert(
            ExpenseEntity(
                id = id,
                propertyId = propertyId,
                category = stored,
                amount = amount,
                date = date,
            ),
        )
    }

    /** Loads one expense back into the edit form, or null if it no longer exists. */
    suspend fun getExpense(id: Long): ExpenseFormData? {
        val e = expenseDao.getById(id) ?: return null
        val preset = ExpenseCategory.entries.firstOrNull { it.name == e.category }
        return ExpenseFormData(
            id = e.id,
            amount = e.amount,
            category = preset,
            customCategory = if (preset == null) e.category else null,
            propertyId = e.propertyId,
            date = e.date,
        )
    }

    suspend fun deleteExpense(id: Long) {
        expenseDao.getById(id)?.let { expenseDao.delete(it) }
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

    // ---- Report PDF ledger ----

    /** Month expenses + rent payments (and the property's address) behind the report PDF.
     *  A selected property keeps only its own expenses — the same rule as
     *  totalExpenseBetweenForProperty — so the PDF table agrees with the totals. */
    suspend fun loadReportLedger(range: ReportRange, propertyId: Long?): ReportLedger {
        val (start, end) = FinanceDates.monthBounds(range)
        val s = start.toString()
        val e = end.toString()
        val properties = propertyDao.observeAll().first()
        val names = properties.associate { it.id to it.name }
        val expenses = expenseDao.observeBetween(s, e).first()
            .filter { propertyId == null || it.propertyId == propertyId }
            .map { mapper.toListItem(it, it.propertyId?.let(names::get)) }
        val incomeRows = if (propertyId == null) {
            paymentDao.ledgerBetween(s, e)
        } else {
            paymentDao.ledgerBetweenForProperty(s, e, propertyId)
        }
        val income = incomeRows.map { IncomeLedgerItem(it.date, it.amount, it.unitLabel, it.tenantName, it.note) }
        val property = propertyId?.let { id -> properties.firstOrNull { it.id == id } }
        val address = property?.address?.takeIf { it.isNotBlank() }
        return ReportLedger(expenses = expenses, income = income, propertyAddress = address, propertyName = property?.name)
    }
}
