package com.rentzy.tenants_impl.domain

import com.rentzy.baseclass.usecase.BaseUseCase
import com.rentzy.baseclass.usecase.NoParamUseCase
import com.rentzy.tenants_impl.data.TenantRepository
import kotlinx.coroutines.flow.Flow

/** Streams the searchable, paged tenants list for the list screen (08). */
class ObserveTenantListUseCase(private val repository: TenantRepository) :
    BaseUseCase<ObserveTenantListUseCase.Params, Flow<List<TenantListItem>>>() {
    data class Params(val query: String, val limit: Int)
    override suspend fun execute(params: Params): Flow<List<TenantListItem>> =
        repository.observeTenantList(params.query, params.limit)
}

/** Streams all tenants as picker options for the lease form (10). */
class ObserveTenantOptionsUseCase(private val repository: TenantRepository) :
    NoParamUseCase<Flow<List<TenantOption>>>() {
    override suspend fun execute(): Flow<List<TenantOption>> = repository.observeTenantOptions()
}

/** Loads a tenant plus their active lease for the tenant detail screen (09). */
class GetTenantDetailUseCase(private val repository: TenantRepository) :
    BaseUseCase<Long, TenantDetail?>() {
    override suspend fun execute(params: Long): TenantDetail? = repository.getTenantDetail(params)
}

/** Loads a tenant for the add/edit sheet's edit mode. */
class GetTenantUseCase(private val repository: TenantRepository) :
    BaseUseCase<Long, Tenant?>() {
    override suspend fun execute(params: Long): Tenant? = repository.getTenant(params)
}

/** Creates or updates a tenant from the add/edit sheet. */
class SaveTenantUseCase(private val repository: TenantRepository) :
    BaseUseCase<Tenant, Long>() {
    override suspend fun execute(params: Tenant): Long = repository.saveTenant(params)
}
