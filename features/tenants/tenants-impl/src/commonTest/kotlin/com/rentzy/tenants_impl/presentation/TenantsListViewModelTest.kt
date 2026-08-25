package com.rentzy.tenants_impl.presentation

import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.baseclass.domain.BillStatus
import com.rentzy.baseclass.state.Resource
import com.rentzy.database.dao.TenantListRow
import com.rentzy.tenants_impl.data.FakeTenantDao
import com.rentzy.tenants_impl.data.TenantMapper
import com.rentzy.tenants_impl.data.TenantRepository
import com.rentzy.tenants_impl.domain.ObserveTenantListUseCase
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
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class TenantsListViewModelTest {
    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = object : CoroutineDispatchers {
        override val main = testDispatcher
        override val io = testDispatcher
        override val default = testDispatcher
        override val unconfined = testDispatcher
    }

    @BeforeTest fun setup() = Dispatchers.setMain(testDispatcher)
    @AfterTest fun teardown() = Dispatchers.resetMain()

    private fun vm(rows: List<TenantListRow>): TenantsListViewModel {
        val repo = TenantRepository(FakeTenantDao(listRows = rows), com.rentzy.tenants_impl.data.FakeLeaseDao(), TenantMapper())
        return TenantsListViewModel(dispatchers, ObserveTenantListUseCase(repo))
    }

    @Test
    fun emits_success_when_tenants_present() = runTest {
        val vm = vm(listOf(TenantListRow(1, "Siti", "0812", "A3", "Kos Melati", BillStatus.PAID)))
        advanceUntilIdle()
        val items = vm.state.value.items
        assertTrue(items is Resource.Success)
        assertEquals(1, (items as Resource.Success).data.size)
    }

    @Test
    fun emits_empty_when_no_tenants() = runTest {
        val vm = vm(emptyList())
        advanceUntilIdle()
        assertEquals(Resource.Empty, vm.state.value.items)
    }
}
