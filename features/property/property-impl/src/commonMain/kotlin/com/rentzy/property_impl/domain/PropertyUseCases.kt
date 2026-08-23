package com.rentzy.property_impl.domain

import com.rentzy.baseclass.usecase.BaseUseCase
import com.rentzy.baseclass.usecase.NoParamUseCase
import com.rentzy.property_api.model.Property
import com.rentzy.property_api.model.PropertyListItem
import com.rentzy.property_api.model.RentalType
import com.rentzy.property_api.model.RentalUnit
import com.rentzy.property_api.model.UnitDetail
import com.rentzy.property_api.model.UnitListItem
import com.rentzy.property_impl.data.PropertyRepository
import kotlinx.coroutines.flow.Flow

/** Streams properties with derived unit/occupancy counts (Properti list 05). */
class ObservePropertyListUseCase(private val repository: PropertyRepository) :
    NoParamUseCase<Flow<List<PropertyListItem>>>() {
    override suspend fun execute(): Flow<List<PropertyListItem>> = repository.observePropertyList()
}

/** Streams a property's units with the current tenant name (Detail properti 06). */
class ObserveUnitListUseCase(private val repository: PropertyRepository) :
    BaseUseCase<Long, Flow<List<UnitListItem>>>() {
    override suspend fun execute(params: Long): Flow<List<UnitListItem>> = repository.observeUnitList(params)
}

/** Loads a single property (for the detail header + edit form). */
class GetPropertyUseCase(private val repository: PropertyRepository) : BaseUseCase<Long, Property?>() {
    override suspend fun execute(params: Long): Property? = repository.getProperty(params)
}

/** Creates or updates a property; returns its row id. */
class SavePropertyUseCase(private val repository: PropertyRepository) : BaseUseCase<Property, Long>() {
    override suspend fun execute(params: Property): Long = repository.saveProperty(params)
}

/** Deletes a property (units cascade). */
class DeletePropertyUseCase(private val repository: PropertyRepository) : BaseUseCase<Property, Unit>() {
    override suspend fun execute(params: Property) = repository.deleteProperty(params)
}

/** Assembles the unit-detail read-model (07), reading lease/tenant/bill data. */
class GetUnitDetailUseCase(private val repository: PropertyRepository) : BaseUseCase<Long, UnitDetail?>() {
    override suspend fun execute(params: Long): UnitDetail? = repository.getUnitDetail(params)
}

/** Loads a single unit (for the edit form). */
class GetUnitUseCase(private val repository: PropertyRepository) : BaseUseCase<Long, RentalUnit?>() {
    override suspend fun execute(params: Long): RentalUnit? = repository.getUnit(params)
}

/** Creates or updates a unit; returns its row id. */
class SaveUnitUseCase(private val repository: PropertyRepository) : BaseUseCase<RentalUnit, Long>() {
    override suspend fun execute(params: RentalUnit): Long = repository.saveUnit(params)
}

/** Deletes a unit. */
class DeleteUnitUseCase(private val repository: PropertyRepository) : BaseUseCase<RentalUnit, Unit>() {
    override suspend fun execute(params: RentalUnit) = repository.deleteUnit(params)
}

/** Streams landlord-defined rental types (unit form dropdown). */
class ObserveRentalTypesUseCase(private val repository: PropertyRepository) :
    NoParamUseCase<Flow<List<RentalType>>>() {
    override suspend fun execute(): Flow<List<RentalType>> = repository.observeRentalTypes()
}

/** Adds a rental type; returns its row id. */
class SaveRentalTypeUseCase(private val repository: PropertyRepository) : BaseUseCase<RentalType, Long>() {
    override suspend fun execute(params: RentalType): Long = repository.saveRentalType(params)
}

/** Seeds default rental types when none exist yet. */
class EnsureDefaultRentalTypesUseCase(private val repository: PropertyRepository) :
    BaseUseCase<List<String>, Unit>() {
    override suspend fun execute(params: List<String>) = repository.ensureDefaultRentalTypes(params)
}
