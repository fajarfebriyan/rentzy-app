package com.rentzy.bills_impl.di

import com.rentzy.bills_api.BillRefresher
import com.rentzy.bills_impl.data.BillMapper
import com.rentzy.bills_impl.data.BillRefresherImpl
import com.rentzy.bills_impl.data.BillRepository
import com.rentzy.bills_impl.domain.BillScheduleGenerator
import com.rentzy.bills_impl.domain.CreateManualBillUseCase
import com.rentzy.bills_impl.domain.DeleteBillUseCase
import com.rentzy.bills_impl.domain.GetPaymentTargetUseCase
import com.rentzy.bills_impl.domain.ObserveBillsUseCase
import com.rentzy.bills_impl.domain.ObserveLeaseOptionsUseCase
import com.rentzy.bills_impl.domain.RecordPaymentUseCase
import com.rentzy.bills_impl.domain.RefreshBillsUseCase
import com.rentzy.bills_impl.presentation.BillsListViewModel
import com.rentzy.bills_impl.presentation.NewBillViewModel
import com.rentzy.bills_impl.presentation.RecordPaymentViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val billsModule = module {
    single { BillMapper() }
    single { BillScheduleGenerator() }
    single {
        BillRepository(
            billDao = get(),
            paymentDao = get(),
            leaseDao = get(),
            mapper = get(),
            generator = get(),
        )
    }

    single { ObserveBillsUseCase(get()) }
    single { ObserveLeaseOptionsUseCase(get()) }
    single { GetPaymentTargetUseCase(get()) }
    single { RecordPaymentUseCase(get()) }
    single { CreateManualBillUseCase(get()) }
    single { DeleteBillUseCase(get()) }
    single { RefreshBillsUseCase(get()) }
    single<BillRefresher> { BillRefresherImpl(get()) }

    viewModelOf(::BillsListViewModel)
    viewModel { (billId: Long) -> RecordPaymentViewModel(get(), get(), get(), billId) }
    viewModel { (leaseId: Long) -> NewBillViewModel(get(), get(), get(), leaseId) }
}
