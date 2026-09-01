package com.rentzy.database.dao

import com.rentzy.baseclass.domain.LeaseStatus
import com.rentzy.database.entity.LeaseEntity
import com.rentzy.database.entity.PropertyEntity
import com.rentzy.database.entity.TenantEntity
import com.rentzy.database.entity.UnitEntity
import com.rentzy.database.newTestDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TenantDaoTest {

    /**
     * A tenant renting two units at once (two active leases) must appear as ONE list row,
     * with both unit labels aggregated — not one row per lease. Duplicate tenant rows crash
     * the list (duplicate LazyColumn keys); the aggregated label is the desired presentation.
     */
    @Test
    fun tenant_with_two_active_leases_is_one_row_with_both_units() = runTest {
        val db = newTestDatabase()
        try {
            val propertyId = db.propertyDao().upsert(PropertyEntity(name = "Kos Melati"))
            val unitA = db.unitDao().upsert(UnitEntity(propertyId = propertyId, label = "Kamar A3"))
            val unitB = db.unitDao().upsert(UnitEntity(propertyId = propertyId, label = "Kamar B1"))
            val tenantId = db.tenantDao().upsert(TenantEntity(name = "Siti Rahayu", phone = "0812"))
            db.leaseDao().upsert(
                LeaseEntity(unitId = unitA, tenantId = tenantId, startDate = LocalDate(2026, 1, 1), rentAmount = 850_000.0, status = LeaseStatus.ACTIVE),
            )
            db.leaseDao().upsert(
                LeaseEntity(unitId = unitB, tenantId = tenantId, startDate = LocalDate(2026, 2, 1), rentAmount = 900_000.0, status = LeaseStatus.ACTIVE),
            )

            val rows = db.tenantDao().observeTenantListRows(query = "", limit = 30).first()

            val row = rows.single()
            assertEquals(tenantId, row.tenantId)
            assertEquals("Kos Melati", row.propertyName)
            val unitLabel = row.unitLabel!!
            assertTrue(unitLabel.contains("Kamar A3"), "unitLabel should list first unit: $unitLabel")
            assertTrue(unitLabel.contains("Kamar B1"), "unitLabel should list second unit: $unitLabel")
        } finally {
            db.close()
        }
    }

    /** A tenant with no active lease still appears, with no unit/property. */
    @Test
    fun tenant_without_active_lease_appears_with_null_unit() = runTest {
        val db = newTestDatabase()
        try {
            val tenantId = db.tenantDao().upsert(TenantEntity(name = "Budi", phone = "0813"))

            val row = db.tenantDao().observeTenantListRows(query = "", limit = 30).first().single()

            assertEquals(tenantId, row.tenantId)
            assertEquals(null, row.unitLabel)
            assertEquals(null, row.propertyName)
        } finally {
            db.close()
        }
    }
}
