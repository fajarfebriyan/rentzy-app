package com.rentzy.tenants_impl.data

import com.rentzy.baseclass.domain.BillStatus
import com.rentzy.baseclass.domain.BillingPeriod
import com.rentzy.baseclass.domain.LeaseStatus
import com.rentzy.database.dao.TenantListRow
import com.rentzy.database.entity.LeaseEntity
import com.rentzy.database.entity.TenantEntity
import com.rentzy.database.entity.UnitEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TenantRepositoryTest {

    private fun repo(
        tenantDao: FakeTenantDao = FakeTenantDao(),
        leaseDao: FakeLeaseDao = FakeLeaseDao(),
        unitDao: FakeUnitDao = FakeUnitDao(),
    ) = TenantRepository(tenantDao, leaseDao, unitDao, TenantMapper())

    @Test
    fun tenant_list_maps_rows() = runTest {
        val row = TenantListRow(1, "Siti Rahayu", "0812", "Kamar A3", "Kos Melati", BillStatus.LATE)
        val repo = repo(tenantDao = FakeTenantDao(listRows = listOf(row)))
        val item = repo.observeTenantList("", limit = 30).first().single()
        assertEquals("Kamar A3 · Kos Melati", item.unitLabel)
        assertEquals(BillStatus.LATE, item.paymentStatus)
    }

    @Test
    fun save_tenant_upserts_and_returns_id() = runTest {
        val dao = FakeTenantDao()
        val repo = repo(tenantDao = dao)
        val id = repo.saveTenant(com.rentzy.tenants_impl.domain.Tenant(name = "Budi", phone = "0813"))
        assertEquals("Budi", dao.upserts.single().name)
        assertEquals(dao.tenants.keys.single(), id)
    }

    @Test
    fun tenant_detail_includes_active_lease() = runTest {
        val tenant = TenantEntity(id = 1, name = "Siti", phone = "0812")
        val unit = UnitEntity(id = 4, propertyId = 1, label = "Kamar A3")
        val lease = LeaseEntity(
            id = 7, unitId = 4, tenantId = 1, startDate = LocalDate(2026, 2, 22),
            rentAmount = 850_000.0, billingPeriod = BillingPeriod.MONTHLY, status = LeaseStatus.ACTIVE,
        )
        val repo = repo(
            FakeTenantDao(initial = listOf(tenant)),
            FakeLeaseDao(initial = listOf(lease)),
            FakeUnitDao(initial = listOf(unit)),
        )
        val detail = repo.getTenantDetail(1)!!
        assertEquals("Siti", detail.tenant.name)
        val active = detail.activeLeases.single()
        assertEquals(7, active.leaseId)
        assertEquals(850_000.0, active.rentAmount)
        assertEquals("Kamar A3", active.unitLabel)
    }

    @Test
    fun tenant_detail_lists_all_active_leases() = runTest {
        val tenant = TenantEntity(id = 1, name = "Siti", phone = "0812")
        val units = listOf(
            UnitEntity(id = 4, propertyId = 1, label = "Kamar A3"),
            UnitEntity(id = 5, propertyId = 1, label = "Kamar B1"),
        )
        val leases = listOf(
            LeaseEntity(id = 7, unitId = 4, tenantId = 1, startDate = LocalDate(2026, 1, 1), rentAmount = 850_000.0, status = LeaseStatus.ACTIVE),
            LeaseEntity(id = 8, unitId = 5, tenantId = 1, startDate = LocalDate(2026, 2, 1), rentAmount = 900_000.0, status = LeaseStatus.ACTIVE),
        )
        val repo = repo(
            FakeTenantDao(initial = listOf(tenant)),
            FakeLeaseDao(initial = leases),
            FakeUnitDao(initial = units),
        )
        val active = repo.getTenantDetail(1)!!.activeLeases
        assertEquals(2, active.size)
        assertEquals(listOf("Kamar A3", "Kamar B1"), active.map { it.unitLabel })
    }

    @Test
    fun tenant_detail_null_when_missing() = runTest {
        assertNull(repo().getTenantDetail(99))
    }
}
