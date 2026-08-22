package com.rentzy.home_impl.data

import com.rentzy.database.dao.UpcomingBillRow
import com.rentzy.home_api.model.BillUrgency
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class UpcomingBillMapperTest {

    private val today = LocalDate(2026, 8, 22)
    private val mapper = UpcomingBillMapper()

    @Test
    fun late_status_is_LATE() {
        val row = row(dueDate = "2026-08-30", status = "LATE")
        assertEquals(BillUrgency.LATE, mapper.toDomain(row, today).urgency)
    }

    @Test
    fun past_due_unpaid_is_LATE() {
        val row = row(dueDate = "2026-08-20", status = "UNPAID")
        assertEquals(BillUrgency.LATE, mapper.toDomain(row, today).urgency)
    }

    @Test
    fun within_seven_days_is_DUE_SOON() {
        val row = row(dueDate = "2026-08-27", status = "UNPAID")
        assertEquals(BillUrgency.DUE_SOON, mapper.toDomain(row, today).urgency)
    }

    @Test
    fun beyond_seven_days_is_UPCOMING() {
        val row = row(dueDate = "2026-09-15", status = "UNPAID")
        assertEquals(BillUrgency.UPCOMING, mapper.toDomain(row, today).urgency)
    }

    @Test
    fun maps_scalar_fields() {
        val result = mapper.toDomain(row(dueDate = "2026-08-27", status = "UNPAID"), today)
        assertEquals(1L, result.billId)
        assertEquals("Siti Rahayu", result.tenantName)
        assertEquals("Kamar A3", result.unitLabel)
        assertEquals(850_000.0, result.amount)
        assertEquals(LocalDate(2026, 8, 27), result.dueDate)
    }

    private fun row(dueDate: String, status: String) = UpcomingBillRow(
        billId = 1, amount = 850_000.0, dueDate = dueDate, status = status,
        tenantName = "Siti Rahayu", unitLabel = "Kamar A3",
    )
}
