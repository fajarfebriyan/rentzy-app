package com.rentzy.tenants_impl.di

import com.rentzy.property_api.model.LeaseEnder
import com.rentzy.tenants_impl.data.LeaseEnderImpl
import com.rentzy.tenants_impl.data.LeaseRepository
import com.rentzy.tenants_impl.data.TenantMapper
import com.rentzy.tenants_impl.data.TenantRepository
import com.rentzy.tenants_impl.domain.CreateLeaseUseCase
import com.rentzy.tenants_impl.domain.GetTenantDetailUseCase
import com.rentzy.tenants_impl.domain.GetTenantUseCase
import com.rentzy.tenants_impl.domain.ObserveTenantListUseCase
import com.rentzy.tenants_impl.domain.ObserveTenantOptionsUseCase
import com.rentzy.tenants_impl.domain.ObserveVacantUnitsUseCase
import com.rentzy.tenants_impl.domain.SaveTenantUseCase
// uncommented in Task 8:
// import com.rentzy.tenants_impl.presentation.LeaseFormViewModel
// import com.rentzy.tenants_impl.presentation.TenantDetailViewModel
// import com.rentzy.tenants_impl.presentation.TenantFormViewModel
// import com.rentzy.tenants_impl.presentation.TenantsListViewModel
import org.koin.core.module.Module
// import org.koin.core.module.dsl.viewModel
// import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val tenantsModule: Module = module {
    single { TenantMapper() }
    single { TenantRepository(get(), get(), get()) }
    single { LeaseRepository(get(), get(), get()) }
    single<LeaseEnder> { LeaseEnderImpl(get()) }

    single { ObserveTenantListUseCase(get()) }
    single { ObserveTenantOptionsUseCase(get()) }
    single { GetTenantDetailUseCase(get()) }
    single { GetTenantUseCase(get()) }
    single { SaveTenantUseCase(get()) }
    single { ObserveVacantUnitsUseCase(get()) }
    single { CreateLeaseUseCase(get()) }

    // uncommented in Task 8, once the ViewModels exist:
    // viewModelOf(::TenantsListViewModel)
    // viewModel { (tenantId: Long) -> TenantDetailViewModel(get(), get(), tenantId) }
    // viewModel { (tenantId: Long) -> TenantFormViewModel(get(), get(), get(), tenantId) }
    // viewModel { (unitId: Long) -> LeaseFormViewModel(get(), get(), get(), get(), unitId) }
}
