package com.rentzy.property_impl.presentation

data class PropertyFormState(
    val isEditing: Boolean = false,
    val name: String = "",
    val address: String = "",
    val isSaving: Boolean = false,
    val saved: Boolean = false,
) {
    val canSave: Boolean get() = name.isNotBlank() && !isSaving
}
