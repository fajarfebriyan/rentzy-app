package com.rentzy.tenants_impl.data

import com.rentzy.property_api.model.LeaseEnder

class LeaseEnderImpl(private val leaseRepository: LeaseRepository) : LeaseEnder {
    override suspend fun endLease(leaseId: Long) = leaseRepository.endLease(leaseId)
}
