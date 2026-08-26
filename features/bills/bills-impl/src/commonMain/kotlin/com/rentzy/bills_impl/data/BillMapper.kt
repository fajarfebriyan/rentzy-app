package com.rentzy.bills_impl.data

import com.rentzy.bills_api.model.BillListItem
import com.rentzy.database.dao.BillListRow

/** Pure entity/row → read-model conversions for the Bills feature. */
class BillMapper {
    fun toListItem(row: BillListRow): BillListItem = BillListItem(
        id = row.billId,
        leaseId = row.leaseId,
        tenant = row.tenantName,
        unit = row.unitLabel,
        propertyName = row.propertyName,
        phone = row.phone,
        amount = row.amount,
        paid = row.paid,
        status = row.status,
        periodStart = row.periodStart,
        dueDate = row.dueDate,
        description = row.description,
    )
}
