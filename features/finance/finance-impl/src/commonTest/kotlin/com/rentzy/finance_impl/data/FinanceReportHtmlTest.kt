package com.rentzy.finance_impl.data

import com.rentzy.baseclass.domain.AppLanguage
import com.rentzy.finance_api.model.FinanceReport
import com.rentzy.finance_api.model.FinanceReportMeta
import com.rentzy.finance_api.model.LedgerDirection
import com.rentzy.finance_api.model.LedgerEntry
import com.rentzy.finance_api.model.ReportSummary
import com.rentzy.finance_impl.presentation.FinanceStrings
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FinanceReportHtmlTest {

    private val id = FinanceStrings(AppLanguage.ID)
    private val en = FinanceStrings(AppLanguage.EN)

    private fun sample(entries: List<LedgerEntry>, detail: String? = "Jl. Melati No. 14, Depok") = FinanceReport(
        summary = ReportSummary(income = 9_400_000.0, expense = 3_570_000.0, net = 5_830_000.0, categories = emptyList()),
        entries = entries,
        meta = FinanceReportMeta(
            propertyName = "Kos Melati",
            propertyDetail = detail,
            periodLabel = "Agustus 2026",
            printedLabel = "1 Sep 2026 · 09.41",
            transactionCount = entries.size,
        ),
    )

    private val twoEntries = listOf(
        LedgerEntry(LocalDate(2026, 8, 4), "Listrik & air", "Kos Melati", "Listrik & air", 640_000.0, LedgerDirection.OUT),
        LedgerEntry(LocalDate(2026, 8, 20), "Sewa Agustus", "Kamar A3 · Siti", "Sewa", 850_000.0, LedgerDirection.IN),
    )

    @Test
    fun renders_header_meta_totals_and_rows() {
        val html = FinanceReportHtml.build(sample(twoEntries), id, currencyCode = "IDR")

        assertTrue(html.trimStart().startsWith("<!DOCTYPE html>"))
        assertContains(html, "LAPORAN KEUANGAN")
        assertContains(html, "Kos Melati")
        assertContains(html, "Jl. Melati No. 14, Depok")
        assertContains(html, "Agustus 2026")
        assertContains(html, "2 transaksi")
        assertContains(html, "Rp 9.400.000")   // income card
        assertContains(html, "Rp 3.570.000")   // expense card
        assertContains(html, "Rp 5.830.000")   // net card
        assertContains(html, "04 Agu")
        assertContains(html, "Kamar A3 · Siti")
        assertContains(html, "Rp 850.000")
        assertContains(html, "Rp 640.000")
        assertContains(html, "TOTAL AGUSTUS 2026")
        assertContains(html, "Nilai dalam IDR")
    }

    @Test
    fun english_labels_when_language_is_english() {
        val html = FinanceReportHtml.build(sample(twoEntries), en, currencyCode = "IDR")
        assertContains(html, "FINANCIAL REPORT")
        assertContains(html, "04 Aug")
        assertFalse(html.contains("LAPORAN KEUANGAN"))
    }

    @Test
    fun empty_month_shows_a_placeholder_row_and_no_detail_line_when_absent() {
        val html = FinanceReportHtml.build(sample(emptyList(), detail = null), id, currencyCode = "IDR")
        assertContains(html, "Tidak ada transaksi bulan ini")
        assertFalse(html.contains("Jl. Melati"))
    }

    @Test
    fun escapes_html_in_dynamic_text() {
        val entries = listOf(
            LedgerEntry(LocalDate(2026, 8, 1), "A & B <x>", "Unit \"1\"", "Cat", 1.0, LedgerDirection.OUT),
        )
        val html = FinanceReportHtml.build(sample(entries), id, currencyCode = "IDR")
        assertContains(html, "A &amp; B &lt;x&gt;")
        assertContains(html, "Unit &quot;1&quot;")
        assertFalse(html.contains("A & B <x>"))
    }
}
