package com.rentzy.tenants_impl.presentation

import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.baseclass.state.Resource
import com.rentzy.database.entity.TenantEntity
import com.rentzy.tenants_impl.data.FakeLeaseDao
import com.rentzy.tenants_impl.data.FakeTenantDao
import com.rentzy.tenants_impl.data.FakeUnitDao
import com.rentzy.tenants_impl.data.TenantMapper
import com.rentzy.tenants_impl.data.TenantRepository
import com.rentzy.tenants_impl.domain.GetTenantDetailUseCase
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
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class TenantDetailViewModelTest {
    private val d = StandardTestDispatcher()
    private val dispatchers = object : CoroutineDispatchers {
        override val main = d; override val io = d; override val default = d; override val unconfined = d
    }
    @BeforeTest fun s() = Dispatchers.setMain(d)
    @AfterTest fun t() = Dispatchers.resetMain()

    @Test
    fun loads_tenant_detail_success() = runTest {
        val repo = TenantRepository(FakeTenantDao(initial = listOf(TenantEntity(id = 1, name = "Siti", phone = "0812"))), FakeLeaseDao(), FakeUnitDao(), TenantMapper())
        val vm = TenantDetailViewModel(dispatchers, GetTenantDetailUseCase(repo), 1)
        advanceUntilIdle()
        assertTrue(vm.state.value.detail is Resource.Success)
    }
}
