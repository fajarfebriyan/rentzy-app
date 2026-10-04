package com.rentzy.database.dao

import com.rentzy.database.entity.LeaseEntity
import com.rentzy.database.entity.PaymentEntity
import com.rentzy.database.entity.PropertyEntity
import com.rentzy.database.entity.TenantEntity
import com.rentzy.database.entity.UnitEntity
import com.rentzy.database.newTestDatabase
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class PaymentDaoTest {

    @Test
    fun ledger_rows_join_unit_and_tenant_within_the_window_oldest_first() = runTest {
        val db = newTestDatabase()
        try {
            val propertyId = db.propertyDao().upsert(PropertyEntity(name = "Kos Melati"))
            val unitId = db.unitDao().upsert(UnitEntity(propertyId = propertyId, label = "Kamar A3"))
            val tenantId = db.tenantDao().upsert(TenantEntity(name = "Siti Rahayu"))
            val leaseId = db.leaseDao().upsert(
                LeaseEntity(unitId = unitId, tenantId = tenantId, startDate = LocalDate(2026, 8, 1), rentAmount = 850_000.0),
            )
            db.paymentDao().upsert(PaymentEntity(leaseId = leaseId, date = LocalDate(2026, 8, 20), amount = 850_000.0, note = "Sewa Agustus"))
            db.paymentDao().upsert(PaymentEntity(leaseId = leaseId, date = LocalDate(2026, 8, 2), amount = 50_000.0))
            // Outside the window — excluded.
            db.paymentDao().upsert(PaymentEntity(leaseId = leaseId, date = LocalDate(2026, 7, 20), amount = 100_000.0))

            val rows = db.paymentDao().ledgerBetween("2026-08-01", "2026-08-31")

            assertEquals(listOf(LocalDate(2026, 8, 2), LocalDate(2026, 8, 20)), rows.map { it.date })
            val row = rows.last()
            assertEquals(850_000.0, row.amount)
            assertEquals("Kamar A3", row.unitLabel)
            assertEquals("Siti Rahayu", row.tenantName)
            assertEquals("Sewa Agustus", row.note)
        } finally {
            db.close()
        }
    }

    @Test
    fun property_ledger_excludes_other_properties() = runTest {
        val db = newTestDatabase()
        try {
            val melati = db.propertyDao().upsert(PropertyEntity(name = "Kos Melati"))
            val mawar = db.propertyDao().upsert(PropertyEntity(name = "Kos Mawar"))
            val unitA = db.unitDao().upsert(UnitEntity(propertyId = melati, label = "A1"))
            val unitB = db.unitDao().upsert(UnitEntity(propertyId = mawar, label = "B1"))
            val tenant = db.tenantDao().upsert(TenantEntity(name = "Budi"))
            val leaseA = db.leaseDao().upsert(LeaseEntity(unitId = unitA, tenantId = tenant, startDate = LocalDate(2026, 8, 1), rentAmount = 1.0))
            val leaseB = db.leaseDao().upsert(LeaseEntity(unitId = unitB, tenantId = tenant, startDate = LocalDate(2026, 8, 1), rentAmount = 1.0))
            db.paymentDao().upsert(PaymentEntity(leaseId = leaseA, date = LocalDate(2026, 8, 5), amount = 100.0))
            db.paymentDao().upsert(PaymentEntity(leaseId = leaseB, date = LocalDate(2026, 8, 6), amount = 200.0))

            val rows = db.paymentDao().ledgerBetweenForProperty("2026-08-01", "2026-08-31", melati)

            assertEquals(listOf("A1"), rows.map { it.unitLabel })
        } finally {
            db.close()
        }
    }
}
