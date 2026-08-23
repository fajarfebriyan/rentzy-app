package com.rentzy.finance_impl.domain

import com.rentzy.baseclass.usecase.BaseUseCase
import com.rentzy.baseclass.usecase.NoParamUseCase
import com.rentzy.finance_api.model.ExpenseCategory
import com.rentzy.finance_api.model.ExpenseListItem
import com.rentzy.finance_api.model.FinancePropertyOption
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

/** Records an expense (14b). [category] null + [customCategory] set = a custom category. */
class AddExpenseUseCase(private val repository: FinanceRepository) :
    BaseUseCase<AddExpenseUseCase.Params, Unit>() {
    data class Params(
        val amount: Double,
        val category: ExpenseCategory?,
        val customCategory: String?,
        val propertyId: Long?,
        val date: LocalDate,
    )
    override suspend fun execute(params: Params) = repository.addExpense(
        amount = params.amount,
        category = params.category,
        customCategory = params.customCategory,
        propertyId = params.propertyId,
        date = params.date,
    )
}

/** Builds the income/expense/net + category report for a month & optional property (15). */
class BuildReportUseCase(private val repository: FinanceRepository) :
    BaseUseCase<BuildReportUseCase.Params, ReportSummary>() {
    data class Params(val range: ReportRange, val propertyId: Long?)
    override suspend fun execute(params: BuildReportUseCase.Params): ReportSummary =
        repository.buildReport(params.range, params.propertyId)
}
