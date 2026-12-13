package com.rentzy.database

import androidx.room.useReaderConnection
import com.rentzy.database.entity.BillEntity
import com.rentzy.database.entity.ExpenseEntity
import com.rentzy.database.entity.LeaseEntity
import com.rentzy.database.entity.PaymentEntity
import com.rentzy.database.entity.PropertyEntity
import com.rentzy.database.entity.RentalTypeEntity
import com.rentzy.database.entity.TenantEntity
import com.rentzy.database.entity.UnitEntity
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class LocalDataWiperTest {

    private val tables = listOf("properties", "units", "rental_types", "tenants", "leases", "bills", "payments", "expenses")

    private suspend fun RentzyDatabase.rowCounts(): Map<String, Long> = useReaderConnection { conn ->
        tables.associateWith { table ->
            conn.usePrepared("SELECT COUNT(*) FROM $table") { stmt -> stmt.step(); stmt.getLong(0) }
        }
    }

    @Test
    fun wipe_empties_every_table_despite_foreign_keys() = runTest {
        val db = newTestDatabase()
        try {
            val day = LocalDate(2026, 8, 1)
            val typeId = db.rentalTypeDao().upsert(RentalTypeEntity(name = "Kos"))
            val propertyId = db.propertyDao().upsert(PropertyEntity(name = "Kos Melati"))
            val unitId = db.unitDao().upsert(UnitEntity(propertyId = propertyId, label = "A1", rentalTypeId = typeId))
            val tenantId = db.tenantDao().upsert(TenantEntity(name = "Siti"))
            val leaseId = db.leaseDao().upsert(LeaseEntity(unitId = unitId, tenantId = tenantId, startDate = day, rentAmount = 1.0))
            db.billDao().upsert(BillEntity(leaseId = leaseId, periodStart = day, periodEnd = day, dueDate = day, amount = 1.0))
            db.paymentDao().upsert(PaymentEntity(leaseId = leaseId, date = day, amount = 1.0))
            db.expenseDao().upsert(ExpenseEntity(propertyId = propertyId, category = "Listrik", amount = 1.0, date = day))
            assertEquals(tables.associateWith { 1L }, db.rowCounts())

            LocalDataWiper(db).wipe()

            assertEquals(tables.associateWith { 0L }, db.rowCounts())
        } finally {
            db.close()
        }
    }
}
