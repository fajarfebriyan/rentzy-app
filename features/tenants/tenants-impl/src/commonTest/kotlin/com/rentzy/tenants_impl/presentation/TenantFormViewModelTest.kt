package com.rentzy.tenants_impl.presentation

import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.tenants_impl.data.FakeLeaseDao
import com.rentzy.tenants_impl.data.FakeTenantDao
import com.rentzy.tenants_impl.data.TenantMapper
import com.rentzy.tenants_impl.data.TenantRepository
import com.rentzy.tenants_impl.domain.GetTenantUseCase
import com.rentzy.tenants_impl.domain.SaveTenantUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull

@OptIn(ExperimentalCoroutinesApi::class)
class TenantFormViewModelTest {
    private val d = StandardTestDispatcher()
    private val dispatchers = object : CoroutineDispatchers {
        override val main = d; override val io = d; override val default = d; override val unconfined = d
    }
    @BeforeTest fun s() = Dispatchers.setMain(d)
    @AfterTest fun t() = Dispatchers.resetMain()

    private fun vm(tenantId: Long = 0): Pair<TenantFormViewModel, FakeTenantDao> {
        val dao = FakeTenantDao()
        val repo = TenantRepository(dao, FakeLeaseDao(), com.rentzy.tenants_impl.data.FakeUnitDao(), TenantMapper())
        return TenantFormViewModel(dispatchers, GetTenantUseCase(repo), SaveTenantUseCase(repo), tenantId) to dao
    }

    @Test
    fun blank_name_cannot_save() {
        val (vm, _) = vm()
        assertFalse(vm.state.value.canSave)
    }

    @Test
    fun save_upserts_and_exposes_new_id() = runTest {
        val (vm, dao) = vm()
        vm.onNameChange("Budi")
        vm.onPhoneChange("0813")
        vm.onSave()
        advanceUntilIdle()
        assertEquals("Budi", dao.upserts.single().name)
        assertNotNull(vm.state.value.savedTenantId)
    }
}
