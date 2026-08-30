package com.rentzy.tenants_impl.presentation

import com.rentzy.baseclass.state.Resource
import com.rentzy.tenants_impl.domain.TenantListItem

data class TenantsListState(
    val query: String = "",
    val items: Resource<List<TenantListItem>> = Resource.Uninitialized,
    val hasMore: Boolean = false,   // the DB may hold more rows beyond the loaded window
    val appending: Boolean = false, // a load-more is in flight (footer spinner)
)
