package com.rentzy.tenants_impl.presentation

import com.rentzy.baseclass.state.Resource
import com.rentzy.tenants_impl.domain.TenantDetail

data class TenantDetailState(
    val detail: Resource<TenantDetail> = Resource.Uninitialized,
)
