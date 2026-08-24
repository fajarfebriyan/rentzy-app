package com.rentzy.tenants_impl.domain

import com.rentzy.baseclass.usecase.BaseUseCase
import com.rentzy.baseclass.usecase.NoParamUseCase
import com.rentzy.tenants_impl.data.TenantRepository
import kotlinx.coroutines.flow.Flow

class ObserveTenantListUseCase(private val repository: TenantRepository) :
    BaseUseCase<String, Flow<List<TenantListItem>>>() {
    override suspend fun execute(params: String): Flow<List<TenantListItem>> =
        repository.observeTenantList(params)
}

class ObserveTenantOptionsUseCase(private val repository: TenantRepository) :
    NoParamUseCase<Flow<List<TenantOption>>>() {
    override suspend fun execute(): Flow<List<TenantOption>> = repository.observeTenantOptions()
}

class GetTenantDetailUseCase(private val repository: TenantRepository) :
    BaseUseCase<Long, TenantDetail?>() {
    override suspend fun execute(params: Long): TenantDetail? = repository.getTenantDetail(params)
}

class GetTenantUseCase(private val repository: TenantRepository) :
    BaseUseCase<Long, Tenant?>() {
    override suspend fun execute(params: Long): Tenant? = repository.getTenant(params)
}

class SaveTenantUseCase(private val repository: TenantRepository) :
    BaseUseCase<Tenant, Long>() {
    override suspend fun execute(params: Tenant): Long = repository.saveTenant(params)
}
