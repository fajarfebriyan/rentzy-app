package com.rentzy.tenants_impl.presentation

import androidx.lifecycle.viewModelScope
import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.baseclass.viewmodel.BaseViewModel
import com.rentzy.tenants_impl.domain.GetTenantUseCase
import com.rentzy.tenants_impl.domain.SaveTenantUseCase
import com.rentzy.tenants_impl.domain.Tenant
import kotlinx.coroutines.launch

class TenantFormViewModel(
    private val dispatchers: CoroutineDispatchers,
    private val getTenant: GetTenantUseCase,
    private val saveTenant: SaveTenantUseCase,
    private val tenantId: Long,
) : BaseViewModel<TenantFormState>(TenantFormState()) {

    init {
        if (tenantId != 0L) {
            viewModelScope.launch(dispatchers.io) {
                getTenant(tenantId)?.let { t ->
                    setState {
                        copy(
                            name = t.name, phone = t.phone,
                            emergencyContact = t.emergencyContact.orEmpty(),
                            idNumber = t.idNumber.orEmpty(), notes = t.notes.orEmpty(),
                        )
                    }
                }
            }
        }
    }

    fun onNameChange(v: String) = setState { copy(name = v) }
    fun onPhoneChange(v: String) = setState { copy(phone = v) }
    fun onEmergencyChange(v: String) = setState { copy(emergencyContact = v) }
    fun onIdChange(v: String) = setState { copy(idNumber = v) }
    fun onNotesChange(v: String) = setState { copy(notes = v) }

    fun onSave() {
        val s = currentState
        if (!s.canSave) return
        setState { copy(isSaving = true) }
        viewModelScope.launch(dispatchers.io) {
            val id = runCatching {
                saveTenant(
                    Tenant(
                        id = tenantId,
                        name = s.name.trim(),
                        phone = s.phone.trim(),
                        emergencyContact = s.emergencyContact.trim().ifBlank { null },
                        idNumber = s.idNumber.trim().ifBlank { null },
                        notes = s.notes.trim().ifBlank { null },
                    ),
                )
            }.getOrNull()
            setState { copy(isSaving = false, savedTenantId = id) }
        }
    }
}
