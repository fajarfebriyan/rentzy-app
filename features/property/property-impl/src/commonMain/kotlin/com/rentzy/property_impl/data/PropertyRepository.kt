package com.rentzy.property_impl.data

import com.rentzy.baseclass.domain.BillStatus
import com.rentzy.baseclass.domain.LeaseStatus
import com.rentzy.baseclass.domain.UnitStatus
import com.rentzy.database.dao.BillDao
import com.rentzy.database.dao.LeaseDao
import com.rentzy.database.dao.PaymentDao
import com.rentzy.database.dao.PropertyDao
import com.rentzy.database.dao.RentalTypeDao
import com.rentzy.database.dao.TenantDao
import com.rentzy.database.dao.UnitDao
import com.rentzy.property_api.model.BillHistoryItem
import com.rentzy.property_api.model.LeaseSummary
import com.rentzy.property_api.model.Property
import com.rentzy.property_api.model.PropertyListItem
import com.rentzy.property_api.model.RentalType
import com.rentzy.property_api.model.RentalUnit
import com.rentzy.property_api.model.TenantContact
import com.rentzy.property_api.model.UnitDetail
import com.rentzy.property_api.model.UnitListItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class PropertyRepository(
    private val propertyDao: PropertyDao,
    private val unitDao: UnitDao,
    private val rentalTypeDao: RentalTypeDao,
    private val leaseDao: LeaseDao,
    private val tenantDao: TenantDao,
    private val billDao: BillDao,
    private val paymentDao: PaymentDao,
    private val mapper: PropertyMapper,
) {
    // ---- Properties (list 05) ----

    fun observePropertyList(): Flow<List<PropertyListItem>> =
        combine(propertyDao.observeAll(), unitDao.observeAll()) { properties, units ->
            val unitsByProperty = units.groupBy { it.propertyId }
            properties.map { property ->
                val propertyUnits = unitsByProperty[property.id].orEmpty()
                PropertyListItem(
                    property = mapper.toDomain(property),
                    unitCount = propertyUnits.size,
                    occupiedCount = propertyUnits.count { it.status == UnitStatus.OCCUPIED },
                )
            }
        }

    fun observeProperties(): Flow<List<Property>> =
        propertyDao.observeAll().map { list -> list.map(mapper::toDomain) }

    suspend fun getProperty(id: Long): Property? =
        propertyDao.getById(id)?.let(mapper::toDomain)

    suspend fun saveProperty(property: Property): Long =
        propertyDao.upsert(mapper.toEntity(property))

    suspend fun deleteProperty(property: Property) =
        propertyDao.delete(mapper.toEntity(property))

    // ---- Units (list 06 + detail 07) ----

    fun observeUnitList(propertyId: Long): Flow<List<UnitListItem>> =
        combine(
            unitDao.observeByProperty(propertyId),
            leaseDao.observeAll(),
            tenantDao.observeAll(),
        ) { units, leases, tenants ->
            val tenantById = tenants.associateBy { it.id }
            val activeLeaseByUnit = leases.filter { it.status == LeaseStatus.ACTIVE }.associateBy { it.unitId }
            units.map { unit ->
                val tenantName = activeLeaseByUnit[unit.id]?.let { tenantById[it.tenantId]?.name }
                UnitListItem(unit = mapper.toDomain(unit), tenantName = tenantName)
            }
        }

    suspend fun getUnit(id: Long): RentalUnit? = unitDao.getById(id)?.let(mapper::toDomain)

    suspend fun saveUnit(unit: RentalUnit): Long = unitDao.upsert(mapper.toEntity(unit))

    suspend fun deleteUnit(unit: RentalUnit) = unitDao.delete(mapper.toEntity(unit))

    suspend fun getUnitDetail(unitId: Long): UnitDetail? {
        val unit = unitDao.getById(unitId) ?: return null
        val property = propertyDao.getById(unit.propertyId)
        val rentalType = unit.rentalTypeId?.let { rentalTypeDao.getById(it) }
        val activeLease = leaseDao.observeByUnit(unitId).first().firstOrNull { it.status == LeaseStatus.ACTIVE }
        val tenant = activeLease?.let { tenantDao.getById(it.tenantId) }
        val bills = activeLease?.let { lease ->
            billDao.observeByLease(lease.id).first().map { bill ->
                val paidDate = if (bill.status == BillStatus.PAID) {
                    paymentDao.observeByBill(bill.id).first().maxByOrNull { it.date }?.date
                } else null
                BillHistoryItem(
                    id = bill.id,
                    periodStart = bill.periodStart,
                    dueDate = bill.dueDate,
                    paidDate = paidDate,
                    amount = bill.amount,
                    status = bill.status,
                )
            }
        }.orEmpty()
        return UnitDetail(
            unit = mapper.toDomain(unit),
            propertyName = property?.name.orEmpty(),
            rentalTypeName = rentalType?.name,
            tenant = tenant?.let { TenantContact(name = it.name, phone = it.phone) },
            lease = activeLease?.let {
                LeaseSummary(
                    billingPeriod = it.billingPeriod,
                    dueDayOfPeriod = it.dueDayOfPeriod,
                    startDate = it.startDate,
                    depositAmount = it.depositAmount,
                )
            },
            bills = bills,
            activeLeaseId = activeLease?.id,
            tenantId = activeLease?.tenantId,
        )
    }

    // ---- Rental types (unit form) ----

    fun observeRentalTypes(): Flow<List<RentalType>> =
        rentalTypeDao.observeAll().map { list -> list.map(mapper::toDomain) }

    suspend fun saveRentalType(rentalType: RentalType): Long =
        rentalTypeDao.upsert(mapper.toEntity(rentalType))

    /** Seeds a small default set the first time the unit form opens on an empty DB. */
    suspend fun ensureDefaultRentalTypes(defaults: List<String>) {
        if (rentalTypeDao.observeAll().first().isEmpty()) {
            defaults.forEach { name -> rentalTypeDao.upsert(mapper.toEntity(RentalType(name = name))) }
        }
    }
}
