package com.rentzy.tenants_impl.domain

import com.rentzy.baseclass.usecase.BaseUseCase
import com.rentzy.baseclass.usecase.NoParamUseCase
import com.rentzy.tenants_impl.data.LeaseRepository
import kotlinx.coroutines.flow.Flow

class ObserveVacantUnitsUseCase(private val repository: LeaseRepository) :
    NoParamUseCase<Flow<List<UnitOption>>>() {
    override suspend fun execute(): Flow<List<UnitOption>> = repository.observeVacantUnits()
}

class CreateLeaseUseCase(private val repository: LeaseRepository) :
    BaseUseCase<NewLeaseInput, Long>() {
    override suspend fun execute(params: NewLeaseInput): Long = repository.createLease(params)
}
