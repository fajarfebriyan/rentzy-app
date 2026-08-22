package com.rentzy.property_impl.di

import com.rentzy.property_impl.data.PropertyMapper
import com.rentzy.property_impl.data.PropertyRepository
import com.rentzy.property_impl.domain.DeletePropertyUseCase
import com.rentzy.property_impl.domain.ObservePropertiesUseCase
import com.rentzy.property_impl.domain.SavePropertyUseCase
import com.rentzy.property_impl.presentation.PropertyListViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val propertyModule = module {
    single { PropertyMapper() }
    single { PropertyRepository(get(), get(), get(), get()) }
    single { ObservePropertiesUseCase(get()) }
    single { SavePropertyUseCase(get()) }
    single { DeletePropertyUseCase(get()) }
    viewModelOf(::PropertyListViewModel)
}
