package com.rentzy.finance_impl.domain

import com.rentzy.baseclass.usecase.BaseUseCase
import com.rentzy.baseclass.usecase.NoParamUseCase
import com.rentzy.finance_api.model.ExpenseCategory
import com.rentzy.finance_api.model.ExpenseFormData
import com.rentzy.finance_api.model.ExpenseListItem
import com.rentzy.finance_api.model.FinancePropertyOption
import com.rentzy.finance_api.model.ReportLedger
import com.rentzy.finance_api.model.ReportRange
import com.rentzy.finance_api.model.ReportSummary
import com.rentzy.finance_impl.data.FinanceRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

/** Streams a given month's expenses for the list (14). */
class ObserveMonthExpensesUseCase(private val repository: FinanceRepository) :
    BaseUseCase<ReportRange, Flow<List<ExpenseListItem>>>() {
    override suspend fun execute(params: ReportRange): Flow<List<ExpenseListItem>> =
        repository.observeMonthExpenses(params)
}

/** Streams properties for the expense form + report filter. */
class ObservePropertyOptionsUseCase(private val repository: FinanceRepository) :
    NoParamUseCase<Flow<List<FinancePropertyOption>>>() {
    override suspend fun execute(): Flow<List<FinancePropertyOption>> = repository.observePropertyOptions()
}

/** Saves an expense (14b): inserts when [Params.id] is 0, updates in place otherwise.
 *  [category] null + [customCategory] set = a custom category. */
class SaveExpenseUseCase(private val repository: FinanceRepository) :
    BaseUseCase<SaveExpenseUseCase.Params, Unit>() {
    data class Params(
        val id: Long,
        val amount: Double,
        val category: ExpenseCategory?,
        val customCategory: String?,
        val propertyId: Long?,
        val date: LocalDate,
    )
    override suspend fun execute(params: Params) = repository.saveExpense(
        id = params.id,
        amount = params.amount,
        category = params.category,
        customCategory = params.customCategory,
        propertyId = params.propertyId,
        date = params.date,
    )
}

/** Loads an existing expense back into the add/edit form (null if it was deleted). */
class GetExpenseUseCase(private val repository: FinanceRepository) :
    BaseUseCase<Long, ExpenseFormData?>() {
    override suspend fun execute(params: Long): ExpenseFormData? = repository.getExpense(params)
}

/** Permanently removes an expense — the fix for a mistyped entry. */
class DeleteExpenseUseCase(private val repository: FinanceRepository) :
    BaseUseCase<Long, Unit>() {
    override suspend fun execute(params: Long) = repository.deleteExpense(params)
}

/** Builds the income/expense/net + category report for a month & optional property (15). */
class BuildReportUseCase(private val repository: FinanceRepository) :
    BaseUseCase<BuildReportUseCase.Params, ReportSummary>() {
    data class Params(val range: ReportRange, val propertyId: Long?)
    override suspend fun execute(params: BuildReportUseCase.Params): ReportSummary =
        repository.buildReport(params.range, params.propertyId)
}

/** Loads the month's expense + rent-payment rows behind the report PDF (15). */
class LoadReportLedgerUseCase(private val repository: FinanceRepository) :
    BaseUseCase<LoadReportLedgerUseCase.Params, ReportLedger>() {
    data class Params(val range: ReportRange, val propertyId: Long?)
    override suspend fun execute(params: LoadReportLedgerUseCase.Params): ReportLedger =
        repository.loadReportLedger(params.range, params.propertyId)
}
