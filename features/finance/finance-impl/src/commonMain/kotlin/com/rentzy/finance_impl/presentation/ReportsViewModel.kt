package com.rentzy.finance_impl.presentation

import androidx.lifecycle.viewModelScope
import com.rentzy.ads.InterstitialAds
import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.baseclass.state.Resource
import com.rentzy.baseclass.viewmodel.BaseViewModel
import com.rentzy.finance_impl.data.FinanceDates
import com.rentzy.finance_impl.domain.BuildReportUseCase
import com.rentzy.finance_impl.domain.LoadReportLedgerUseCase
import com.rentzy.finance_impl.domain.ObservePropertyOptionsUseCase
import com.rentzy.finance_api.model.ReportRange
import com.rentzy.platform.FilePreviewer
import com.rentzy.platform.ReportExporter
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Clock

class ReportsViewModel(
    private val dispatchers: CoroutineDispatchers,
    private val buildReport: BuildReportUseCase,
    private val observePropertyOptions: ObservePropertyOptionsUseCase,
    private val loadLedger: LoadReportLedgerUseCase,
    private val exporter: ReportExporter,
    private val previewer: FilePreviewer,
    private val interstitials: InterstitialAds = InterstitialAds.None,
    initialMonth: ReportRange = FinanceDates.currentMonth(),
    private val now: () -> LocalDateTime = {
        Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())
    },
) : BaseViewModel<ReportsState>(ReportsState(range = initialMonth)) {

    private var loadJob: Job? = null

    init {
        viewModelScope.launch(dispatchers.io) {
            runCatching { observePropertyOptions().collect { opts -> setState { copy(propertyOptions = opts) } } }
        }
        load()
    }

    /** Recompute the report — e.g. when the Report tab is reopened after an expense was added. */
    fun refresh() = load()

    private fun load() {
        loadJob?.cancel()
        // Only flash the spinner on the first load; a refresh keeps the current figures visible.
        if (currentState.report !is Resource.Success) setState { copy(report = Resource.Loading) }
        loadJob = viewModelScope.launch(dispatchers.io) {
            runCatching { buildReport(BuildReportUseCase.Params(currentState.range, currentState.propertyId)) }
                .onSuccess { summary -> setState { copy(report = Resource.Success(summary)) } }
                .onFailure { error ->
                    if (error is CancellationException) return@onFailure
                    setState { copy(report = Resource.Error(error)) }
                }
        }
    }

    fun onPrevMonth() { setState { copy(range = FinanceDates.prev(range), exportError = false) }; load() }
    fun onNextMonth() { setState { copy(range = FinanceDates.next(range), exportError = false) }; load() }
    fun onPropertySelect(propertyId: Long?) { setState { copy(propertyId = propertyId, exportError = false) }; load() }

    /**
     * Builds the month's report as a PDF and opens the native preview (share/save live there).
     * An interstitial (if one is ready) doubles as the loading screen: it shows at once while
     * the PDF renders behind it, and the preview opens once both are done.
     * [strings] and [currencyCode] come from the screen so the document matches the UI language.
     */
    fun exportPdf(strings: FinanceStrings, currencyCode: String) {
        // Export is only offered once a report is shown; its data is not reused (it may lag the
        // just-changed range/property), so totals are rebuilt below to agree with the ledger rows.
        if (currentState.report !is Resource.Success) return
        if (currentState.exporting) return
        val range = currentState.range
        val propertyId = currentState.propertyId
        setState { copy(exporting = true, exportError = false) }
        viewModelScope.launch(dispatchers.io) {
            runCatching { coroutineScope {
                val ad = launch { interstitials.showIfReady() }
                val summary = buildReport(BuildReportUseCase.Params(range, propertyId))
                val ledger = loadLedger(LoadReportLedgerUseCase.Params(range, propertyId))
                val report = FinanceReportAssembler.assemble(
                    summary = summary,
                    ledger = ledger,
                    range = range,
                    propertyName = ledger.propertyName ?: strings.allPropertiesLong,
                    printedLabel = strings.printedAt(now()),
                    strings = strings,
                )
                val html = FinanceReportHtml.build(report, strings, currencyCode)
                val path = exporter.exportPdf(strings.reportFileName(range), html)
                ad.join()
                previewer.present(path, PDF_MIME_TYPE)
            } }.onFailure { error ->
                // Bail only when this coroutine itself was cancelled; a platform exporter's
                // withTimeout also throws a CancellationException and must surface as an error.
                if (error is CancellationException && !isActive) return@onFailure
                setState { copy(exportError = true) }
            }
            setState { copy(exporting = false) }
        }
    }

    private companion object {
        const val PDF_MIME_TYPE = "application/pdf"
    }
}
