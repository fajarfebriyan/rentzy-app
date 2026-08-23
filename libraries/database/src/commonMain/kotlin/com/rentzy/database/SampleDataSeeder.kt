package com.rentzy.database

import com.rentzy.baseclass.domain.BillStatus
import com.rentzy.baseclass.domain.UnitStatus
import com.rentzy.database.dao.BillDao
import com.rentzy.database.dao.ExpenseDao
import com.rentzy.database.dao.LeaseDao
import com.rentzy.database.dao.PaymentDao
import com.rentzy.database.dao.PropertyDao
import com.rentzy.database.dao.RentalTypeDao
import com.rentzy.database.dao.TenantDao
import com.rentzy.database.dao.UnitDao
import com.rentzy.database.entity.BillEntity
import com.rentzy.database.entity.ExpenseEntity
import com.rentzy.database.entity.LeaseEntity
import com.rentzy.database.entity.PaymentEntity
import com.rentzy.database.entity.PropertyEntity
import com.rentzy.database.entity.RentalTypeEntity
import com.rentzy.database.entity.TenantEntity
import com.rentzy.database.entity.UnitEntity
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn

/**
 * Populates the local database with a realistic sample dataset for demos and
 * manual review (2 properties, 22 units at 18/22 occupancy, tenants, leases,
 * bills, payments and expenses). Dates are relative to today so the dashboard's
 * "this month" figures and upcoming/overdue bills always land in range.
 */
class SampleDataSeeder(
    private val propertyDao: PropertyDao,
    private val unitDao: UnitDao,
    private val rentalTypeDao: RentalTypeDao,
    private val tenantDao: TenantDao,
    private val leaseDao: LeaseDao,
    private val billDao: BillDao,
    private val paymentDao: PaymentDao,
    private val expenseDao: ExpenseDao,
) {
    /** Wipes every table (children first to respect foreign keys). */
    suspend fun clear() {
        paymentDao.deleteAll()
        billDao.deleteAll()
        expenseDao.deleteAll()
        leaseDao.deleteAll()
        unitDao.deleteAll()
        tenantDao.deleteAll()
        propertyDao.deleteAll()
        rentalTypeDao.deleteAll()
    }

    @OptIn(ExperimentalTime::class)
    suspend fun seed() {
        clear()

        val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
        val thisMonth = LocalDate(today.year, today.month, 10)
        val prev = today.minus(1, DateTimeUnit.MONTH)
        val lastMonth = LocalDate(prev.year, prev.month, 10)
        // Leases start at the beginning of the current month so the auto-generator produces
        // exactly one current-period bill per lease — keeping the seeded demo list lean
        // (one row per tenant) instead of backfilling months of history.
        val leaseStart = LocalDate(today.year, today.month, 1)

        val rentalTypeId = rentalTypeDao.upsert(RentalTypeEntity(name = "Kamar Kos"))
        val kosMelati = propertyDao.upsert(
            PropertyEntity(name = "Kos Melati", address = "Jl. Melati No. 12, Bandung"),
        )
        val rukoMawar = propertyDao.upsert(
            PropertyEntity(name = "Ruko Mawar", address = "Jl. Mawar No. 3, Jakarta"),
        )

        // 22 units total, 18 occupied → 18/22 occupancy.
        val occupiedUnits = mutableListOf<Pair<Long, Double>>() // unitId to rent
        for (i in 1..12) {
            val occupied = i <= 10
            val id = unitDao.upsert(
                UnitEntity(
                    propertyId = kosMelati,
                    label = "Kamar A$i",
                    rentalTypeId = rentalTypeId,
                    baseRentAmount = 850_000.0,
                    status = if (occupied) UnitStatus.OCCUPIED else UnitStatus.VACANT,
                ),
            )
            if (occupied) occupiedUnits += id to 850_000.0
        }
        for (i in 1..10) {
            val occupied = i <= 8
            val id = unitDao.upsert(
                UnitEntity(
                    propertyId = rukoMawar,
                    label = "Ruko B$i",
                    rentalTypeId = rentalTypeId,
                    baseRentAmount = 2_500_000.0,
                    status = if (occupied) UnitStatus.OCCUPIED else UnitStatus.VACANT,
                ),
            )
            if (occupied) occupiedUnits += id to 2_500_000.0
        }

        // Every occupied unit gets a tenant + active lease, so occupancy status and
        // tenant presence stay consistent (an OCCUPIED unit always has a tenant).
        val tenantNames = listOf(
            "Siti Rahayu", "Budi Santoso", "Andi Wijaya", "Dewi Lestari",
            "Rudi Hartono", "Maya Sari", "Joko Prasetyo", "Nur Aisyah",
            "Agus Salim", "Rina Wati", "Hendra Gunawan", "Lestari Ningsih",
            "Fajar Nugroho", "Sri Wahyuni", "Bambang Iryanto", "Wati Susanti",
            "Eko Prasetyo", "Dian Puspita",
        )
        val leases = occupiedUnits.mapIndexed { index, (unitId, rent) ->
            val name = tenantNames.getOrElse(index) { "Penyewa ${index + 1}" }
            val tenantId = tenantDao.upsert(
                TenantEntity(name = name, phone = "+62 812-3456-${7890 + index}"),
            )
            leaseDao.upsert(
                LeaseEntity(
                    unitId = unitId,
                    tenantId = tenantId,
                    startDate = leaseStart,
                    rentAmount = rent,
                    dueDayOfPeriod = 22,
                    depositAmount = rent,
                ),
            ) to rent
        }

        // Overdue (LATE) bills → arrears Rp 4.350.000 across 3 late bills.
        val overdueAmounts = listOf(850_000.0, 850_000.0, 2_650_000.0)
        overdueAmounts.forEachIndexed { i, amount ->
            billDao.upsert(
                BillEntity(
                    leaseId = leases[i].first,
                    periodStart = LocalDate(thisMonth.year, thisMonth.month, 1),
                    periodEnd = thisMonth,
                    dueDate = today.minus(5, DateTimeUnit.DAY),
                    amount = amount,
                    status = BillStatus.LATE,
                ),
            )
        }

        // Upcoming UNPAID bills → shown in the "Tagihan mendatang" list.
        val upcoming = listOf(
            Triple(leases[3].first, 850_000.0, today.plus(3, DateTimeUnit.DAY)),
            Triple(leases[4].first, 2_500_000.0, today.plus(6, DateTimeUnit.DAY)),
            Triple(leases[5].first, 850_000.0, today.plus(9, DateTimeUnit.DAY)),
        )
        upcoming.forEach { (leaseId, amount, due) ->
            billDao.upsert(
                BillEntity(
                    leaseId = leaseId,
                    periodStart = LocalDate(thisMonth.year, thisMonth.month, 1),
                    periodEnd = thisMonth,
                    dueDate = due,
                    amount = amount,
                    status = BillStatus.UNPAID,
                ),
            )
        }

        // Income: this month Rp 15.680.000 vs last month Rp 14.000.000 (+12%).
        val thisMonthPayments = listOf(
            850_000.0, 850_000.0, 850_000.0, 850_000.0, 850_000.0, 850_000.0, 850_000.0, 850_000.0,
            2_500_000.0, 2_500_000.0, 2_500_000.0, 1_380_000.0,
        )
        thisMonthPayments.forEachIndexed { i, amount ->
            paymentDao.upsert(
                PaymentEntity(leaseId = leases[i % leases.size].first, date = thisMonth, amount = amount),
            )
        }
        val lastMonthPayments = listOf(
            850_000.0, 850_000.0, 850_000.0, 850_000.0, 850_000.0, 850_000.0, 850_000.0, 850_000.0,
            2_500_000.0, 2_500_000.0, 2_200_000.0,
        )
        lastMonthPayments.forEachIndexed { i, amount ->
            paymentDao.upsert(
                PaymentEntity(leaseId = leases[i % leases.size].first, date = lastMonth, amount = amount),
            )
        }

        // Expenses this month → Rp 2.720.000.
        listOf(
            "Listrik" to 720_000.0,
            "Air" to 500_000.0,
            "Perbaikan" to 1_500_000.0,
        ).forEach { (category, amount) ->
            expenseDao.upsert(
                ExpenseEntity(propertyId = kosMelati, category = category, amount = amount, date = thisMonth),
            )
        }
    }
}
