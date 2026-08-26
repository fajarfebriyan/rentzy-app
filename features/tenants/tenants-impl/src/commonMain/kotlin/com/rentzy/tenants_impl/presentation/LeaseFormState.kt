package com.rentzy.tenants_impl.presentation

import com.rentzy.baseclass.domain.BillingPeriod
import com.rentzy.tenants_impl.domain.TenantOption
import com.rentzy.tenants_impl.domain.UnitOption
import kotlinx.datetime.LocalDate

data class LeaseFormState(
    val unitOptions: List<UnitOption> = emptyList(),
    val tenantOptions: List<TenantOption> = emptyList(),
    val unitId: Long? = null,
    val tenantId: Long? = null,
    val rentText: String = "",
    val period: BillingPeriod = BillingPeriod.MONTHLY,
    // Raw text so the field can be cleared while typing; parsed to a 1..31 day on save.
    val dueDayText: String = "1",
    val depositText: String = "",
    val startDate: LocalDate? = null,
    val endDate: LocalDate? = null,
    val isSaving: Boolean = false,
    val saved: Boolean = false,
) {
    val rentAmount: Double get() = rentText.toDoubleOrNull() ?: 0.0
    val depositAmount: Double get() = depositText.toDoubleOrNull() ?: 0.0
    val dueDay: Int get() = dueDayText.toIntOrNull()?.coerceIn(1, 31) ?: 1
    val canSave: Boolean
        get() = unitId != null && tenantId != null && rentAmount > 0.0 &&
            dueDayText.toIntOrNull() != null && startDate != null && !isSaving
}
