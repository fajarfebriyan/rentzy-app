package com.rentzy.tenants_impl.data

import com.rentzy.baseclass.domain.BillStatus
import com.rentzy.database.dao.TenantListRow
import com.rentzy.database.entity.TenantEntity
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TenantMapperTest {
    private val mapper = TenantMapper()

    @Test
    fun list_row_with_active_lease_maps_unit_and_status_and_initials() {
        val row = TenantListRow(
            tenantId = 3, name = "Siti Rahayu", phone = "0812",
            unitLabel = "Kamar A3", propertyName = "Kos Melati", latestBillStatus = BillStatus.UNPAID,
        )
        val item = mapper.toListItem(row)
        assertEquals(3, item.tenantId)
        assertEquals("Kamar A3 · Kos Melati", item.unitLabel)
        assertEquals(BillStatus.UNPAID, item.paymentStatus)
        assertEquals("SR", item.initials)
    }

    @Test
    fun list_row_without_lease_has_null_unit_and_status() {
        val row = TenantListRow(
            tenantId = 9, name = "Andi", phone = "", unitLabel = null, propertyName = null, latestBillStatus = null,
        )
        val item = mapper.toListItem(row)
        assertNull(item.unitLabel)
        assertNull(item.paymentStatus)
        assertEquals("A", item.initials)
    }

    @Test
    fun entity_maps_to_domain_and_back() {
        val entity = TenantEntity(id = 5, name = "Budi", phone = "0813", emergencyContact = "0811", idNumber = "327", notes = "x")
        val domain = mapper.toDomain(entity)
        assertEquals("Budi", domain.name)
        assertEquals(entity, mapper.toEntity(domain))
    }
}
