package com.rentzy.property_impl.di

import com.rentzy.property_impl.data.PropertyMapper
import com.rentzy.property_impl.data.PropertyRepository
import com.rentzy.property_impl.domain.DeletePropertyUseCase
import com.rentzy.property_impl.domain.DeleteUnitUseCase
import com.rentzy.property_impl.domain.EnsureDefaultRentalTypesUseCase
import com.rentzy.property_impl.domain.GetPropertyUseCase
import com.rentzy.property_impl.domain.GetUnitDetailUseCase
import com.rentzy.property_impl.domain.GetUnitUseCase
import com.rentzy.property_impl.domain.ObservePropertyListUseCase
import com.rentzy.property_impl.domain.ObserveRentalTypesUseCase
import com.rentzy.property_impl.domain.ObserveUnitListUseCase
import com.rentzy.property_impl.domain.SavePropertyUseCase
import com.rentzy.property_impl.domain.SaveRentalTypeUseCase
import com.rentzy.property_impl.domain.SaveUnitUseCase
import com.rentzy.property_impl.presentation.PropertyDetailViewModel
import com.rentzy.property_impl.presentation.PropertyFormViewModel
import com.rentzy.property_impl.presentation.PropertyListViewModel
import com.rentzy.property_impl.presentation.UnitDetailViewModel
import com.rentzy.property_impl.presentation.UnitFormViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val propertyModule = module {
    single { PropertyMapper() }
    single {
        PropertyRepository(
            propertyDao = get(),
            unitDao = get(),
            rentalTypeDao = get(),
            leaseDao = get(),
            tenantDao = get(),
            billDao = get(),
            paymentDao = get(),
            mapper = get(),
        )
    }

    single { ObservePropertyListUseCase(get()) }
    single { ObserveUnitListUseCase(get()) }
    single { GetPropertyUseCase(get()) }
    single { SavePropertyUseCase(get()) }
    single { DeletePropertyUseCase(get()) }
    single { GetUnitDetailUseCase(get()) }
    single { GetUnitUseCase(get()) }
    single { SaveUnitUseCase(get()) }
    single { DeleteUnitUseCase(get()) }
    single { ObserveRentalTypesUseCase(get()) }
    single { SaveRentalTypeUseCase(get()) }
    single { EnsureDefaultRentalTypesUseCase(get()) }

    viewModelOf(::PropertyListViewModel)
    viewModel { (propertyId: Long) -> PropertyDetailViewModel(get(), get(), get(), propertyId) }
    viewModel { (unitId: Long) -> UnitDetailViewModel(get(), get(), get(), unitId) }
    viewModel { (propertyId: Long) -> PropertyFormViewModel(get(), get(), get(), propertyId) }
    viewModel { (params: UnitFormViewModel.Args) ->
        UnitFormViewModel(get(), get(), get(), get(), get(), get(), params)
    }
}
