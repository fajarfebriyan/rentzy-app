package com.rentzy.property_impl.data

import com.rentzy.baseclass.domain.BillStatus
import com.rentzy.baseclass.domain.LeaseStatus
import com.rentzy.baseclass.domain.UnitStatus
import com.rentzy.database.entity.BillEntity
import com.rentzy.database.entity.LeaseEntity
import com.rentzy.database.entity.PropertyEntity
import com.rentzy.database.entity.RentalTypeEntity
import com.rentzy.database.entity.TenantEntity
import com.rentzy.database.entity.UnitEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PropertyRepositoryTest {

    private val d = LocalDate(2026, 1, 1)

    private fun repo(
        properties: List<PropertyEntity> = emptyList(),
        units: List<UnitEntity> = emptyList(),
        leases: List<LeaseEntity> = emptyList(),
        tenants: List<TenantEntity> = emptyList(),
        rentalTypes: List<RentalTypeEntity> = emptyList(),
        billsByLease: Map<Long, List<BillEntity>> = emptyMap(),
    ) = PropertyRepository(
        propertyDao = FakePropertyDao(properties),
        unitDao = FakeUnitDao(units),
        rentalTypeDao = FakeRentalTypeDao(rentalTypes),
        leaseDao = FakeLeaseDao(leases),
        tenantDao = FakeTenantDao(tenants),
        billDao = FakeBillDao(billsByLease),
        paymentDao = FakePaymentDao(),
        mapper = PropertyMapper(),
    )

    @Test
    fun property_list_derives_unit_and_occupancy_counts() = runTest {
        val repo = repo(
            properties = listOf(PropertyEntity(id = 1, name = "Kos Melati")),
            units = listOf(
                UnitEntity(id = 1, propertyId = 1, label = "A1", status = UnitStatus.OCCUPIED),
                UnitEntity(id = 2, propertyId = 1, label = "A2", status = UnitStatus.OCCUPIED),
                UnitEntity(id = 3, propertyId = 1, label = "A3", status = UnitStatus.VACANT),
            ),
        )
        val items = repo.observePropertyList().first()
        assertEquals(1, items.size)
        assertEquals(3, items[0].unitCount)
        assertEquals(2, items[0].occupiedCount)
        assertEquals(1, items[0].vacantCount)
    }

    @Test
    fun unit_list_resolves_active_lease_tenant_name() = runTest {
        val repo = repo(
            units = listOf(
                UnitEntity(id = 1, propertyId = 7, label = "A1", status = UnitStatus.OCCUPIED),
                UnitEntity(id = 2, propertyId = 7, label = "A2", status = UnitStatus.VACANT),
            ),
            leases = listOf(
                LeaseEntity(id = 10, unitId = 1, tenantId = 100, startDate = d, rentAmount = 850_000.0, status = LeaseStatus.ACTIVE),
                LeaseEntity(id = 11, unitId = 2, tenantId = 101, startDate = d, rentAmount = 850_000.0, status = LeaseStatus.ENDED),
            ),
            tenants = listOf(
                TenantEntity(id = 100, name = "Siti Rahayu"),
                TenantEntity(id = 101, name = "Old Tenant"),
            ),
        )
        val items = repo.observeUnitList(7).first()
        assertEquals("Siti Rahayu", items.first { it.unit.id == 1L }.tenantName)
        assertNull(items.first { it.unit.id == 2L }.tenantName) // ended lease → no current tenant
    }

    @Test
    fun unit_detail_assembles_tenant_lease_and_bill_history() = runTest {
        val repo = repo(
            properties = listOf(PropertyEntity(id = 7, name = "Kos Melati")),
            units = listOf(UnitEntity(id = 1, propertyId = 7, label = "A3", rentalTypeId = 5, baseRentAmount = 850_000.0, status = UnitStatus.OCCUPIED)),
            rentalTypes = listOf(RentalTypeEntity(id = 5, name = "Kamar Kos")),
            leases = listOf(LeaseEntity(id = 10, unitId = 1, tenantId = 100, startDate = d, rentAmount = 850_000.0, dueDayOfPeriod = 22, depositAmount = 850_000.0, status = LeaseStatus.ACTIVE)),
            tenants = listOf(TenantEntity(id = 100, name = "Siti Rahayu", phone = "+62 812")),
            billsByLease = mapOf(10L to listOf(BillEntity(id = 1, leaseId = 10, periodStart = d, periodEnd = d, dueDate = d, amount = 850_000.0, status = BillStatus.UNPAID))),
        )
        val detail = repo.getUnitDetail(1)!!
        assertEquals("Kos Melati", detail.propertyName)
        assertEquals("Kamar Kos", detail.rentalTypeName)
        assertEquals("Siti Rahayu", detail.tenant?.name)
        assertEquals(22, detail.lease?.dueDayOfPeriod)
        assertEquals(1, detail.bills.size)
        assertEquals(BillStatus.UNPAID, detail.bills[0].status)
        assertEquals(10L, detail.activeLeaseId)
    }

    @Test
    fun unit_detail_of_vacant_unit_has_null_tenant_and_no_bills() = runTest {
        val repo = repo(
            properties = listOf(PropertyEntity(id = 7, name = "Kos Melati")),
            units = listOf(UnitEntity(id = 2, propertyId = 7, label = "A2", status = UnitStatus.VACANT)),
        )
        val detail = repo.getUnitDetail(2)!!
        assertNull(detail.tenant)
        assertNull(detail.lease)
        assertTrue(detail.bills.isEmpty())
        assertNull(detail.activeLeaseId)
    }

    @Test
    fun get_unit_detail_returns_null_for_missing_unit() = runTest {
        assertNull(repo().getUnitDetail(999))
    }
}
