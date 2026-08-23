package com.rentzy.finance_impl.di

import com.rentzy.finance_impl.data.ExpenseMapper
import com.rentzy.finance_impl.data.FinanceRepository
import com.rentzy.finance_impl.data.ReportBuilder
import com.rentzy.finance_impl.domain.AddExpenseUseCase
import com.rentzy.finance_impl.domain.BuildReportUseCase
import com.rentzy.finance_impl.domain.ObserveMonthExpensesUseCase
import com.rentzy.finance_impl.domain.ObservePropertyOptionsUseCase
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

    // ViewModels registered in Task 8
}
