package com.rentzy.property_impl.data

import com.rentzy.database.dao.PropertyDao
import com.rentzy.database.dao.RentalTypeDao
import com.rentzy.database.dao.UnitDao
import com.rentzy.property_api.model.Property
import com.rentzy.property_api.model.RentalType
import com.rentzy.property_api.model.RentalUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class PropertyRepository(
    private val propertyDao: PropertyDao,
    private val unitDao: UnitDao,
    private val rentalTypeDao: RentalTypeDao,
    private val mapper: PropertyMapper,
) {
    fun observeProperties(): Flow<List<Property>> =
        propertyDao.observeAll().map { list -> list.map(mapper::toDomain) }

    suspend fun getProperty(id: Long): Property? =
        propertyDao.getById(id)?.let(mapper::toDomain)

    suspend fun saveProperty(property: Property): Long =
        propertyDao.upsert(mapper.toEntity(property))

    suspend fun deleteProperty(property: Property) =
        propertyDao.delete(mapper.toEntity(property))

    fun observeUnits(propertyId: Long): Flow<List<RentalUnit>> =
        unitDao.observeByProperty(propertyId).map { list -> list.map(mapper::toDomain) }

    suspend fun saveUnit(unit: RentalUnit): Long =
        unitDao.upsert(mapper.toEntity(unit))

    suspend fun deleteUnit(unit: RentalUnit) =
        unitDao.delete(mapper.toEntity(unit))

    fun observeRentalTypes(): Flow<List<RentalType>> =
        rentalTypeDao.observeAll().map { list -> list.map(mapper::toDomain) }

    suspend fun saveRentalType(rentalType: RentalType): Long =
        rentalTypeDao.upsert(mapper.toEntity(rentalType))
}
