package com.rentzy.tenants_impl.data

import com.rentzy.baseclass.domain.BillStatus
import com.rentzy.baseclass.domain.BillingPeriod
import com.rentzy.baseclass.domain.LeaseStatus
import com.rentzy.database.dao.TenantListRow
import com.rentzy.database.entity.LeaseEntity
import com.rentzy.database.entity.TenantEntity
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
    ) = TenantRepository(tenantDao, leaseDao, TenantMapper())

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
        val lease = LeaseEntity(
            id = 7, unitId = 4, tenantId = 1, startDate = LocalDate(2026, 2, 22),
            rentAmount = 850_000.0, billingPeriod = BillingPeriod.MONTHLY, status = LeaseStatus.ACTIVE,
        )
        val repo = repo(FakeTenantDao(initial = listOf(tenant)), FakeLeaseDao(initial = listOf(lease)))
        val detail = repo.getTenantDetail(1)!!
        assertEquals("Siti", detail.tenant.name)
        assertEquals(7, detail.activeLease!!.leaseId)
        assertEquals(850_000.0, detail.activeLease!!.rentAmount)
    }

    @Test
    fun tenant_detail_null_when_missing() = runTest {
        assertNull(repo().getTenantDetail(99))
    }
}
