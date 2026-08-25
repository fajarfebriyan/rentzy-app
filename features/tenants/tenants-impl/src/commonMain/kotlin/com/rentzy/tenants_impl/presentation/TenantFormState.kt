package com.rentzy.tenants_impl.presentation

data class TenantFormState(
    val name: String = "",
    val phone: String = "",
    val emergencyContact: String = "",
    val idNumber: String = "",
    val notes: String = "",
    val isSaving: Boolean = false,
    val savedTenantId: Long? = null,
) {
    val canSave: Boolean get() = name.isNotBlank() && !isSaving
}
