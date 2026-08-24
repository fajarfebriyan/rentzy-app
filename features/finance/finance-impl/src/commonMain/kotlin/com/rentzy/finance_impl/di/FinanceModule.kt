package com.rentzy.finance_impl.di

import com.rentzy.finance_impl.data.ExpenseMapper
import com.rentzy.finance_impl.data.FinanceRepository
import com.rentzy.finance_impl.data.ReportBuilder
import com.rentzy.finance_impl.domain.AddExpenseUseCase
import com.rentzy.finance_impl.domain.BuildReportUseCase
import com.rentzy.finance_impl.domain.ObserveMonthExpensesUseCase
import com.rentzy.finance_impl.domain.ObservePropertyOptionsUseCase
import com.rentzy.finance_impl.presentation.AddExpenseViewModel
import com.rentzy.finance_impl.presentation.ExpensesViewModel
import com.rentzy.finance_impl.presentation.ReportsViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val financeModule = module {
    single { ExpenseMapper() }
    single { ReportBuilder() }
    single {
        FinanceRepository(
            expenseDao = get(),
            paymentDao = get(),
            propertyDao = get(),
            mapper = get(),
            reportBuilder = get(),
        )
    }

    single { ObserveMonthExpensesUseCase(get()) }
    single { ObservePropertyOptionsUseCase(get()) }
    single { AddExpenseUseCase(get()) }
    single { BuildReportUseCase(get()) }

    viewModelOf(::ExpensesViewModel)
    viewModelOf(::AddExpenseViewModel)
    viewModel { ReportsViewModel(get(), get(), get()) }
}
