package com.rentzy.bills_impl.data

import com.rentzy.baseclass.domain.BillSource
import com.rentzy.baseclass.domain.BillStatus
import com.rentzy.baseclass.domain.BillingPeriod
import com.rentzy.baseclass.domain.LeaseStatus
import com.rentzy.bills_api.model.PaymentMethod
import com.rentzy.bills_impl.domain.BillScheduleGenerator
import com.rentzy.database.dao.BillListRow
import com.rentzy.database.entity.BillEntity
import com.rentzy.database.entity.LeaseEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BillRepositoryTest {

    private fun repo(
        billDao: FakeBillDao = FakeBillDao(),
        paymentDao: FakePaymentDao = FakePaymentDao(),
        leaseDao: FakeLeaseDao = FakeLeaseDao(),
    ) = BillRepository(billDao, paymentDao, leaseDao, BillMapper(), BillScheduleGenerator())

    @Test
    fun maps_list_rows_to_items_with_remaining_and_actionable() = runTest {
        val row = BillListRow(
            billId = 7, leaseId = 1, tenantName = "Rudi", unitLabel = "A1", propertyName = "Kos Melati", phone = "0812",
            amount = 850_000.0, paid = 450_000.0, status = BillStatus.PARTIAL,
            periodStart = LocalDate(2026, 8, 1), dueDate = LocalDate(2026, 8, 5), description = null,
        )
        val repo = repo(billDao = FakeBillDao(listRows = listOf(row)))
        val item = repo.observeBills(LocalDate(2026, 8, 26)).first().single()
        assertEquals(400_000.0, item.remaining)
        assertTrue(item.actionable)
        assertEquals("Rudi", item.tenant)
    }

    @Test
    fun record_partial_payment_sets_status_partial() = runTest {
        val bill = BillEntity(id = 7, leaseId = 1, periodStart = LocalDate(2026, 8, 1),
            periodEnd = LocalDate(2026, 8, 31), dueDate = LocalDate(2026, 8, 5), amount = 850_000.0,
            status = BillStatus.UNPAID)
        val billDao = FakeBillDao(initial = listOf(bill))
        val paymentDao = FakePaymentDao()
        val repo = repo(billDao, paymentDao)
        repo.recordPayment(billId = 7, amount = 450_000.0, date = LocalDate(2026, 8, 6),
            method = PaymentMethod.TRANSFER, note = null, today = LocalDate(2026, 8, 6))
        assertEquals(450_000.0, paymentDao.upserts.single().amount)
        assertEquals(BillStatus.PARTIAL, billDao.bills[7]!!.status)
    }

    @Test
    fun cumulative_full_payment_sets_status_paid() = runTest {
        val bill = BillEntity(id = 7, leaseId = 1, periodStart = LocalDate(2026, 8, 1),
            periodEnd = LocalDate(2026, 8, 31), dueDate = LocalDate(2026, 8, 5), amount = 850_000.0,
            status = BillStatus.PARTIAL)
        val billDao = FakeBillDao(initial = listOf(bill))
        val paymentDao = FakePaymentDao(mutableMapOf(7L to 450_000.0))
        val repo = repo(billDao, paymentDao)
        repo.recordPayment(7, 400_000.0, LocalDate(2026, 8, 7), PaymentMethod.CASH, null, LocalDate(2026, 8, 7))
        assertEquals(BillStatus.PAID, billDao.bills[7]!!.status)
    }

    @Test
    fun create_manual_bill_persists_manual_source_with_description() = runTest {
        val billDao = FakeBillDao()
        val repo = repo(billDao)
        repo.createManualBill(leaseId = 3, description = "Denda", amount = 150_000.0,
            dueDate = LocalDate(2026, 8, 25), periodStart = LocalDate(2026, 8, 1), periodEnd = LocalDate(2026, 8, 31))
        val saved = billDao.upserts.single()
        assertEquals(BillSource.MANUAL, saved.source)
        assertEquals("Denda", saved.description)
        assertEquals(BillStatus.UNPAID, saved.status)
    }

    @Test
    fun refresh_generates_missing_bills_for_active_leases() = runTest {
        val lease = LeaseEntity(id = 1, unitId = 1, tenantId = 1, startDate = LocalDate(2026, 6, 1),
            rentAmount = 1_000_000.0, billingPeriod = BillingPeriod.MONTHLY, dueDayOfPeriod = 5,
            status = LeaseStatus.ACTIVE)
        val billDao = FakeBillDao()
        val repo = repo(billDao, leaseDao = FakeLeaseDao(active = listOf(lease)))
        repo.refreshBills(today = LocalDate(2026, 8, 15))
        // Jun/Jul/Aug generated (fresh inserts carry id == 0L; a later LATE recompute re-saves
        // them with real ids, so count only the generation inserts here).
        assertEquals(3, billDao.upserts.count { it.id == 0L })
    }

    @Test
    fun refresh_marks_overdue_unpaid_bill_as_late() = runTest {
        // No active leases → generation is a no-op; only LATE recompute runs.
        val overdue = BillEntity(id = 1, leaseId = 1, periodStart = LocalDate(2026, 6, 1),
            periodEnd = LocalDate(2026, 6, 30), dueDate = LocalDate(2026, 6, 5), amount = 1_000_000.0,
            status = BillStatus.UNPAID)
        val billDao = FakeBillDao(initial = listOf(overdue))
        val repo = repo(billDao)
        repo.refreshBills(today = LocalDate(2026, 8, 15))
        assertEquals(BillStatus.LATE, billDao.bills[1]!!.status)
    }

    @Test
    fun refresh_is_idempotent() = runTest {
        val lease = LeaseEntity(id = 1, unitId = 1, tenantId = 1, startDate = LocalDate(2026, 8, 1),
            rentAmount = 1_000_000.0, billingPeriod = BillingPeriod.MONTHLY, dueDayOfPeriod = 5,
            status = LeaseStatus.ACTIVE)
        val existing = BillEntity(id = 1, leaseId = 1, periodStart = LocalDate(2026, 8, 1),
            periodEnd = LocalDate(2026, 8, 31), dueDate = LocalDate(2026, 8, 5), amount = 1_000_000.0)
        val billDao = FakeBillDao(initial = listOf(existing))
        val repo = repo(billDao, leaseDao = FakeLeaseDao(active = listOf(lease)))
        repo.refreshBills(today = LocalDate(2026, 8, 15))
        // No NEW bill generated for the already-covered period (fresh inserts carry id == 0L).
        assertTrue(billDao.upserts.none { it.id == 0L })
    }

    @Test
    fun delete_manual_bill_hard_removes_it() = runTest {
        val bill = BillEntity(id = 9, leaseId = 1, periodStart = LocalDate(2026, 8, 1),
            periodEnd = LocalDate(2026, 8, 31), dueDate = LocalDate(2026, 8, 25), amount = 150_000.0,
            source = BillSource.MANUAL)
        val billDao = FakeBillDao(initial = listOf(bill))
        val repo = repo(billDao)
        repo.deleteBill(9)
        assertNull(billDao.bills[9])
    }

    @Test
    fun delete_auto_bill_voids_it_and_keeps_the_row() = runTest {
        val bill = BillEntity(id = 9, leaseId = 1, periodStart = LocalDate(2026, 8, 1),
            periodEnd = LocalDate(2026, 8, 31), dueDate = LocalDate(2026, 8, 5), amount = 1_000_000.0,
            source = BillSource.AUTO)
        val billDao = FakeBillDao(initial = listOf(bill))
        val repo = repo(billDao)
        repo.deleteBill(9)
        assertTrue(billDao.bills[9]!!.voided, "auto bill row must be kept and flagged voided")
    }

    @Test
    fun voided_auto_bill_period_is_not_regenerated_on_refresh() = runTest {
        val lease = LeaseEntity(id = 1, unitId = 1, tenantId = 1, startDate = LocalDate(2026, 8, 1),
            rentAmount = 1_000_000.0, billingPeriod = BillingPeriod.MONTHLY, dueDayOfPeriod = 5,
            status = LeaseStatus.ACTIVE)
        val voided = BillEntity(id = 1, leaseId = 1, periodStart = LocalDate(2026, 8, 1),
            periodEnd = LocalDate(2026, 8, 31), dueDate = LocalDate(2026, 8, 5), amount = 1_000_000.0,
            source = BillSource.AUTO, voided = true)
        val billDao = FakeBillDao(initial = listOf(voided))
        val repo = repo(billDao, leaseDao = FakeLeaseDao(active = listOf(lease)))
        repo.refreshBills(today = LocalDate(2026, 8, 15))
        // The voided row still claims the August period, so no fresh bill (id == 0L) is inserted.
        assertTrue(billDao.upserts.none { it.id == 0L })
    }

    @Test
    fun payment_target_reads_amount_and_already_paid() = runTest {
        val bill = BillEntity(id = 7, leaseId = 1, periodStart = LocalDate(2026, 8, 1),
            periodEnd = LocalDate(2026, 8, 31), dueDate = LocalDate(2026, 8, 5), amount = 850_000.0)
        val lease = LeaseEntity(id = 1, unitId = 1, tenantId = 1, startDate = LocalDate(2026, 8, 1),
            rentAmount = 850_000.0, status = LeaseStatus.ACTIVE)
        val repo = repo(FakeBillDao(initial = listOf(bill)), FakePaymentDao(mutableMapOf(7L to 100_000.0)),
            FakeLeaseDao(active = listOf(lease)))
        // tenant/unit come from the list-row join in production; target uses bill+lease+paid only here
        val target = repo.getPaymentTarget(7)!!
        assertEquals(850_000.0, target.amount)
        assertEquals(100_000.0, target.alreadyPaid)
        assertEquals(750_000.0, target.remaining)
    }

    @Test
    fun payment_target_null_for_missing_bill() = runTest {
        assertNull(repo().getPaymentTarget(999))
    }
}
