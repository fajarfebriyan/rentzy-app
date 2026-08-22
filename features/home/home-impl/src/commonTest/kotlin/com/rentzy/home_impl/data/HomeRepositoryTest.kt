package com.rentzy.home_impl.data

import com.rentzy.database.dao.UpcomingBillRow
import com.rentzy.home_api.model.BillUrgency
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class HomeRepositoryTest {

    private fun repo(
        property: FakePropertyDao = FakePropertyDao(),
        payment: FakePaymentDao = FakePaymentDao(),
        expense: FakeExpenseDao = FakeExpenseDao(),
        unit: FakeUnitDao = FakeUnitDao(),
        bill: FakeBillDao = FakeBillDao(),
        lease: FakeLeaseDao = FakeLeaseDao(),
    ) = HomeRepository(property, payment, expense, unit, bill, lease, UpcomingBillMapper())

    @Test
    fun summary_reports_properties_outstanding_overdue_and_occupancy() = runTest {
        val summary = repo(
            property = FakePropertyDao(total = 2),
            unit = FakeUnitDao(total = 22, occupied = 18),
            bill = FakeBillDao(outstanding = 8_550_000.0, overdue = 3, overdueAmount = 4_350_000.0),
        ).getSummary()

        assertEquals(2, summary.propertyCount)
        assertEquals(false, summary.isEmpty)
        assertEquals(8_550_000.0, summary.totalOutstanding)
        assertEquals(4_350_000.0, summary.overdueAmount)
        assertEquals(3, summary.overdueBillCount)
        assertEquals(22, summary.totalUnits)
        assertEquals(18, summary.occupiedUnits)
    }

    @Test
    fun summary_is_empty_when_no_properties() = runTest {
        val summary = repo(property = FakePropertyDao(total = 0)).getSummary()
        assertEquals(0, summary.propertyCount)
        assertEquals(true, summary.isEmpty)
    }

    @Test
    fun upcoming_bills_are_mapped_with_urgency() = runTest {
        val rows = listOf(
            UpcomingBillRow(1, 850_000.0, "2026-01-01", "LATE", "Siti Rahayu", "Kamar A3"),
        )
        val bills = repo(
            property = FakePropertyDao(total = 1),
            bill = FakeBillDao(upcoming = rows),
        ).getUpcomingBills()

        assertEquals(1, bills.size)
        assertEquals("Siti Rahayu", bills.first().tenantName)
        assertEquals(BillUrgency.LATE, bills.first().urgency)
    }
}
