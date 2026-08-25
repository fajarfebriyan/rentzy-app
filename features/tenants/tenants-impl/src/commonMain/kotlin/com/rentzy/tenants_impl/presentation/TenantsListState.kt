package com.rentzy.tenants_impl.presentation

import com.rentzy.baseclass.state.Resource
import com.rentzy.tenants_impl.domain.TenantListItem

data class TenantsListState(
    val query: String = "",
    val items: Resource<List<TenantListItem>> = Resource.Uninitialized,
)
