package com.rentzy.tenants_impl.data

import com.rentzy.database.dao.TenantListRow
import com.rentzy.database.entity.TenantEntity
import com.rentzy.tenants_impl.domain.Tenant
import com.rentzy.tenants_impl.domain.TenantListItem

/** Pure entity/row ↔ domain conversions for the Tenants feature. */
class TenantMapper {

    fun toListItem(row: TenantListRow): TenantListItem = TenantListItem(
        tenantId = row.tenantId,
        name = row.name,
        initials = initials(row.name),
        unitLabel = unitSubtitle(row.unitLabel, row.propertyName),
        paymentStatus = row.latestBillStatus,
    )

    fun toDomain(entity: TenantEntity): Tenant = Tenant(
        id = entity.id,
        name = entity.name,
        phone = entity.phone,
        emergencyContact = entity.emergencyContact,
        idNumber = entity.idNumber,
        notes = entity.notes,
    )

    fun toEntity(tenant: Tenant): TenantEntity = TenantEntity(
        id = tenant.id,
        name = tenant.name,
        phone = tenant.phone,
        emergencyContact = tenant.emergencyContact,
        idNumber = tenant.idNumber,
        notes = tenant.notes,
    )

    companion object {
        /** "Kamar A3" + "Kos Melati" → "Kamar A3 · Kos Melati"; null when there's no unit. */
        fun unitSubtitle(unitLabel: String?, propertyName: String?): String? {
            if (unitLabel == null) return null
            return listOfNotNull(unitLabel, propertyName).joinToString(" · ")
        }

        fun initials(name: String): String =
            name.trim().split(" ").filter { it.isNotBlank() }
                .take(2).joinToString("") { it.first().uppercase() }.ifEmpty { "?" }
    }
}
