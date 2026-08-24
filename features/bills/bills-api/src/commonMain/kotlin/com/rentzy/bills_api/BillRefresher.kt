package com.rentzy.bills_api

/**
 * Cross-feature contract: (idempotently) generate any missing recurring bills for active leases.
 * Implemented by the Bills feature and injected into other features (e.g. lease creation) so they
 * never depend on `bills-impl` directly.
 */
interface BillRefresher {
    suspend fun refresh()
}
