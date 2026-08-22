package com.rentzy.property_impl.domain

import com.rentzy.baseclass.usecase.BaseUseCase
import com.rentzy.baseclass.usecase.NoParamUseCase
import com.rentzy.property_api.model.Property
import com.rentzy.property_impl.data.PropertyRepository
import kotlinx.coroutines.flow.Flow

/** Streams the list of properties, ordered by name. */
class ObservePropertiesUseCase(
    private val repository: PropertyRepository,
) : NoParamUseCase<Flow<List<Property>>>() {
    override suspend fun execute(): Flow<List<Property>> = repository.observeProperties()
}

/** Creates or updates a property; returns its row id. */
class SavePropertyUseCase(
    private val repository: PropertyRepository,
) : BaseUseCase<Property, Long>() {
    override suspend fun execute(params: Property): Long = repository.saveProperty(params)
}

/** Deletes a property (and its units, via cascade). */
class DeletePropertyUseCase(
    private val repository: PropertyRepository,
) : BaseUseCase<Property, Unit>() {
    override suspend fun execute(params: Property) = repository.deleteProperty(params)
}
