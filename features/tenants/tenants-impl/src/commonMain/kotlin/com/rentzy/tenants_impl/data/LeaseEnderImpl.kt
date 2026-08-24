package com.rentzy.tenants_impl.data

import com.rentzy.property_api.model.LeaseEnder

/** Adapts the Tenants feature's [LeaseRepository] to the cross-feature [LeaseEnder] contract (property-api). */
class LeaseEnderImpl(private val leaseRepository: LeaseRepository) : LeaseEnder {
    override suspend fun endLease(leaseId: Long) = leaseRepository.endLease(leaseId)
}
