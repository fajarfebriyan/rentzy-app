package com.rentzy.home_impl.di

import com.rentzy.home_impl.data.HomeRepository
import com.rentzy.home_impl.data.UpcomingBillMapper
import com.rentzy.home_impl.domain.GetDashboardSummaryUseCase
import com.rentzy.home_impl.domain.GetUpcomingBillsUseCase
import com.rentzy.home_impl.presentation.HomeViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val homeModule = module {
    single { UpcomingBillMapper() }
    single { HomeRepository(get(), get(), get(), get(), get(), get(), get()) }
    single { GetDashboardSummaryUseCase(get()) }
    single { GetUpcomingBillsUseCase(get()) }
    viewModelOf(::HomeViewModel)
}
