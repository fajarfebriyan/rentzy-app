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
    val dueDay: Int = 1,
    val depositText: String = "",
    val startDate: LocalDate? = null,
    val endDate: LocalDate? = null,
    val isSaving: Boolean = false,
    val saved: Boolean = false,
) {
    val rentAmount: Double get() = rentText.toDoubleOrNull() ?: 0.0
    val depositAmount: Double get() = depositText.toDoubleOrNull() ?: 0.0
    val canSave: Boolean
        get() = unitId != null && tenantId != null && rentAmount > 0.0 && startDate != null && !isSaving
}
