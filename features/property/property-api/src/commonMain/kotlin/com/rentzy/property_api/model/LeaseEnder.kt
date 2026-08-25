package com.rentzy.property_api.model

/**
 * Cross-feature contract: end an active lease (mark it ENDED and free its unit).
 * Implemented by the Tenants/Leases feature and injected into the Property feature's
 * Unit-Detail screen so `property-impl` never depends on `tenants-impl`.
 */
interface LeaseEnder {
    suspend fun endLease(leaseId: Long)
}
