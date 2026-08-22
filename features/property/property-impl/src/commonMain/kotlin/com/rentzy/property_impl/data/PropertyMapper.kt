package com.rentzy.property_impl.data

import com.rentzy.database.entity.PropertyEntity
import com.rentzy.database.entity.RentalTypeEntity
import com.rentzy.database.entity.UnitEntity
import com.rentzy.property_api.model.Property
import com.rentzy.property_api.model.RentalType
import com.rentzy.property_api.model.RentalUnit

/** Pure mapping between database entities and domain models. */
class PropertyMapper {

    fun toDomain(entity: PropertyEntity) = Property(
        id = entity.id,
        name = entity.name,
        address = entity.address,
        notes = entity.notes,
    )

    fun toEntity(model: Property) = PropertyEntity(
        id = model.id,
        name = model.name,
        address = model.address,
        notes = model.notes,
    )

    fun toDomain(entity: UnitEntity) = RentalUnit(
        id = entity.id,
        propertyId = entity.propertyId,
        label = entity.label,
        rentalTypeId = entity.rentalTypeId,
        baseRentAmount = entity.baseRentAmount,
        billingPeriod = entity.billingPeriod,
        status = entity.status,
        notes = entity.notes,
    )

    fun toEntity(model: RentalUnit) = UnitEntity(
        id = model.id,
        propertyId = model.propertyId,
        label = model.label,
        rentalTypeId = model.rentalTypeId,
        baseRentAmount = model.baseRentAmount,
        billingPeriod = model.billingPeriod,
        status = model.status,
        notes = model.notes,
    )

    fun toDomain(entity: RentalTypeEntity) = RentalType(
        id = entity.id,
        name = entity.name,
        defaultBillingPeriod = entity.defaultBillingPeriod,
    )

    fun toEntity(model: RentalType) = RentalTypeEntity(
        id = model.id,
        name = model.name,
        defaultBillingPeriod = model.defaultBillingPeriod,
    )
}
