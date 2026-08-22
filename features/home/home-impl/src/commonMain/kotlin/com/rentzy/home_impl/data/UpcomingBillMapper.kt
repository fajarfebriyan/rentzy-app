package com.rentzy.home_impl.data

import com.rentzy.database.dao.UpcomingBillRow
import com.rentzy.home_api.model.BillUrgency
import com.rentzy.home_api.model.UpcomingBill
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil

/** Maps a database [UpcomingBillRow] to the domain [UpcomingBill], deriving urgency from [today]. */
class UpcomingBillMapper {

    fun toDomain(row: UpcomingBillRow, today: LocalDate): UpcomingBill {
        val due = LocalDate.parse(row.dueDate)
        val daysLeft = today.daysUntil(due)
        val urgency = when {
            row.status == "LATE" || daysLeft < 0 -> BillUrgency.LATE
            daysLeft <= DUE_SOON_DAYS -> BillUrgency.DUE_SOON
            else -> BillUrgency.UPCOMING
        }
        return UpcomingBill(
            billId = row.billId,
            tenantName = row.tenantName,
            unitLabel = row.unitLabel,
            amount = row.amount,
            dueDate = due,
            urgency = urgency,
        )
    }

    private companion object {
        const val DUE_SOON_DAYS = 7
    }
}
