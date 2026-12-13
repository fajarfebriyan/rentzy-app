package com.rentzy.finance_impl.presentation

import kotlin.test.assertNotNull
import kotlinx.coroutines.CompletableDeferred
import com.rentzy.ads.InterstitialAds
import com.rentzy.platform.FilePreviewer
import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.baseclass.domain.AppLanguage
import com.rentzy.baseclass.state.Resource
import com.rentzy.database.dao.CategoryTotalRow
import com.rentzy.database.dao.PaymentLedgerRow
import com.rentzy.finance_impl.data.ExpenseMapper
import com.rentzy.finance_impl.data.FakeExpenseDao
import com.rentzy.finance_impl.data.FakePaymentDao
import com.rentzy.finance_impl.data.FakePropertyDao
import com.rentzy.finance_impl.data.FinanceRepository
import com.rentzy.finance_impl.data.ReportBuilder
import com.rentzy.finance_impl.domain.BuildReportUseCase
import com.rentzy.finance_impl.domain.LoadReportLedgerUseCase
import com.rentzy.finance_impl.domain.ObservePropertyOptionsUseCase
import com.rentzy.finance_api.model.ReportRange
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ReportsViewModelTest {
    private val testDispatcher = StandardTestDispatcher()
    private val dispatchers = object : CoroutineDispatchers {
        override val main = testDispatcher; override val io = testDispatcher
        override val default = testDispatcher; override val unconfined = Dispatchers.Unconfined
    }
    private val strings = FinanceStrings(AppLanguage.ID)

    private fun repo(
        expenseDao: FakeExpenseDao = FakeExpenseDao(
            expenseTotal = 2_720_000.0,
            categoryTotals = listOf(CategoryTotalRow("MAINTENANCE", 2_720_000.0)),
        ),
        paymentDao: FakePaymentDao = FakePaymentDao(income = 18_400_000.0),
    ) = FinanceRepository(expenseDao, paymentDao, FakePropertyDao(), ExpenseMapper(), ReportBuilder())

    private fun vm(
        repo: FinanceRepository = repo(),
        exporter: FakeReportExporter = FakeReportExporter(),
        previewer: FakeFilePreviewer = FakeFilePreviewer(),
        interstitials: InterstitialAds = InterstitialAds.None,
    ) = ReportsViewModel(
        dispatchers,
        BuildReportUseCase(repo),
        ObservePropertyOptionsUseCase(repo),
        LoadReportLedgerUseCase(repo),
        exporter,
        previewer,
        interstitials,
        initialMonth = ReportRange(2026, 8),
        now = { LocalDateTime(2026, 9, 1, 9, 41) },
    )

    @Test fun loads_report_with_net() = runTest(testDispatcher) {
        val vm = vm()
        advanceUntilIdle()
        val report = vm.state.value.report
        assertTrue(report is Resource.Success)
        assertEquals(15_680_000.0, report.data.net)
    }

    @Test fun stepping_the_month_reloads() = runTest(testDispatcher) {
        val vm = vm()
        advanceUntilIdle()
        vm.onPrevMonth()
        advanceUntilIdle()
        assertEquals(ReportRange(2026, 7), vm.state.value.range)
        assertTrue(vm.state.value.report is Resource.Success)
    }

    @Test fun selecting_a_property_reloads_with_property_scoped_totals() = runTest(testDispatcher) {
        val vm = vm(
            repo = repo(
                expenseDao = FakeExpenseDao(
                    expenseTotal = 2_720_000.0,
                    propertyExpenseTotal = 1_000_000.0,
                    categoryTotals = listOf(CategoryTotalRow("MAINTENANCE", 2_720_000.0)),
                    propertyCategoryTotals = listOf(CategoryTotalRow("TAX", 1_000_000.0)),
                ),
                paymentDao = FakePaymentDao(income = 18_400_000.0, propertyIncome = 5_000_000.0),
            ),
        )
        advanceUntilIdle()
        vm.onPropertySelect(5L)
        advanceUntilIdle()
        val report = vm.state.value.report
        assertTrue(report is Resource.Success)
        assertEquals(5_000_000.0, report.data.income)
        assertEquals(1_000_000.0, report.data.expense)
        assertEquals(4_000_000.0, report.data.net)
    }

    @Test fun export_pdf_renders_the_report_and_previews_the_file() = runTest(testDispatcher) {
        val exporter = FakeReportExporter()
        val previewer = FakeFilePreviewer()
        val vm = vm(
            repo = repo(
                paymentDao = FakePaymentDao(
                    income = 850_000.0,
                    ledger = listOf(PaymentLedgerRow(LocalDate(2026, 8, 20), 850_000.0, "Kamar A3", "Siti", null)),
                ),
            ),
            exporter = exporter,
            previewer = previewer,
        )
        advanceUntilIdle()

        vm.exportPdf(strings, currencyCode = "IDR")
        assertTrue(vm.state.value.exporting)
        advanceUntilIdle()

        assertEquals("Rentzy-Laporan-2026-08.pdf", exporter.lastFileName)
        assertContains(exporter.lastHtml, "LAPORAN KEUANGAN")
        assertContains(exporter.lastHtml, "Kamar A3 · Siti")
        assertContains(exporter.lastHtml, "Seluruh properti")          // no property filter
        assertContains(exporter.lastHtml, "1 Sep 2026 · 09.41")         // injected clock
        assertEquals("/cache/Rentzy-Laporan-2026-08.pdf" to "application/pdf", previewer.presented)
        assertFalse(vm.state.value.exporting)
        assertFalse(vm.state.value.exportError)
    }

    @Test fun the_interstitial_covers_the_render_and_the_preview_waits_for_it() = runTest(testDispatcher) {
        val adClosed = CompletableDeferred<Unit>()
        var adShown = false
        val exporter = FakeReportExporter()
        val previewer = FakeFilePreviewer()
        val interstitials = object : InterstitialAds {
            override suspend fun showIfReady() { adShown = true; adClosed.await() }
        }
        val vm = vm(exporter = exporter, previewer = previewer, interstitials = interstitials)
        advanceUntilIdle()

        vm.exportPdf(strings, currencyCode = "IDR")
        advanceUntilIdle()
        // The ad is up and the PDF was rendered behind it, but the preview waits.
        assertTrue(adShown)
        assertNotNull(exporter.lastFileName)
        assertNull(previewer.presented)
        assertTrue(vm.state.value.exporting)

        adClosed.complete(Unit)
        advanceUntilIdle()
        assertNotNull(previewer.presented)
        assertFalse(vm.state.value.exporting)
    }

    @Test fun export_failure_sets_the_error_flag_and_skips_preview() = runTest(testDispatcher) {
        val previewer = FakeFilePreviewer()
        val vm = vm(exporter = FakeReportExporter(failWith = IllegalStateException("boom")), previewer = previewer)
        advanceUntilIdle()

        vm.exportPdf(strings, currencyCode = "IDR")
        advanceUntilIdle()

        assertTrue(vm.state.value.exportError)
        assertFalse(vm.state.value.exporting)
        assertNull(previewer.presented)
    }

    @Test fun a_platform_timeout_surfaces_the_error_flag_and_skips_preview() = runTest(testDispatcher) {
        val previewer = FakeFilePreviewer()
        val vm = vm(exporter = FakeReportExporter(timesOut = true), previewer = previewer)
        advanceUntilIdle()

        vm.exportPdf(strings, currencyCode = "IDR")
        advanceUntilIdle()

        assertTrue(vm.state.value.exportError)
        assertFalse(vm.state.value.exporting)
        assertNull(previewer.presented)
    }

    @Test fun export_uses_freshly_built_totals_when_the_filter_just_changed() = runTest(testDispatcher) {
        val exporter = FakeReportExporter()
        val vm = vm(
            repo = repo(
                expenseDao = FakeExpenseDao(
                    expenseTotal = 2_720_000.0,
                    propertyExpenseTotal = 1_000_000.0,
                    categoryTotals = listOf(CategoryTotalRow("MAINTENANCE", 2_720_000.0)),
                    propertyCategoryTotals = listOf(CategoryTotalRow("TAX", 1_000_000.0)),
                ),
                paymentDao = FakePaymentDao(income = 18_400_000.0, propertyIncome = 5_000_000.0),
            ),
            exporter = exporter,
        )
        advanceUntilIdle()   // report for all properties is now shown

        vm.onPropertySelect(5L)
        vm.exportPdf(strings, currencyCode = "IDR")   // state still holds the all-properties summary
        advanceUntilIdle()

        assertContains(exporter.lastHtml, "Rp 5.000.000")
        assertFalse(exporter.lastHtml.contains("Rp 18.400.000"))
    }

    @Test fun changing_month_or_property_clears_a_stale_export_error() = runTest(testDispatcher) {
        val vm = vm(exporter = FakeReportExporter(failWith = IllegalStateException("boom")))
        advanceUntilIdle()
        vm.exportPdf(strings, currencyCode = "IDR")
        advanceUntilIdle()
        assertTrue(vm.state.value.exportError)

        vm.onPrevMonth()
        assertFalse(vm.state.value.exportError)

        vm.exportPdf(strings, currencyCode = "IDR")
        advanceUntilIdle()
        assertTrue(vm.state.value.exportError)
        vm.onNextMonth()
        assertFalse(vm.state.value.exportError)

        vm.exportPdf(strings, currencyCode = "IDR")
        advanceUntilIdle()
        assertTrue(vm.state.value.exportError)
        vm.onPropertySelect(5L)
        assertFalse(vm.state.value.exportError)
    }
}
