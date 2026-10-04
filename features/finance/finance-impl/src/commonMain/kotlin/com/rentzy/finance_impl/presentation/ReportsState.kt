package com.rentzy.finance_impl.presentation

import com.rentzy.baseclass.state.Resource
import com.rentzy.finance_api.model.FinancePropertyOption
import com.rentzy.finance_api.model.ReportRange
import com.rentzy.finance_api.model.ReportSummary

data class ReportsState(
    val range: ReportRange,
    val propertyId: Long? = null,
    val propertyOptions: List<FinancePropertyOption> = emptyList(),
    val report: Resource<ReportSummary> = Resource.Uninitialized,
    /** A PDF is being generated; the export button shows progress and ignores taps. */
    val exporting: Boolean = false,
    /** The last export failed; shown under the export button until the next attempt. */
    val exportError: Boolean = false,
)
