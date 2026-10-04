package com.rentzy.finance_impl.presentation

import com.rentzy.baseclass.domain.AppLanguage
import com.rentzy.finance_api.model.CategoryBreakdown
import com.rentzy.finance_api.model.ExpenseCategory
import com.rentzy.finance_api.model.ReportRange
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals

class FinanceStringsTest {

    @Test fun preset_labels_localize() {
        val id = FinanceStrings(AppLanguage.ID)
        val en = FinanceStrings(AppLanguage.EN)
        assertEquals("Perbaikan", id.categoryLabel(ExpenseCategory.MAINTENANCE))
        assertEquals("Maintenance", en.categoryLabel(ExpenseCategory.MAINTENANCE))
        assertEquals("Listrik & air", id.categoryLabel(ExpenseCategory.UTILITIES))
    }

    @Test fun remainder_bucket_label_is_other() {
        val en = FinanceStrings(AppLanguage.EN)
        val bar = CategoryBreakdown(null, null, isRemainder = true, amount = 1.0, pct = 1f, color = "#000")
        assertEquals("Other", en.categoryLabel(bar))
    }

    @Test fun custom_bar_label_uses_its_text() {
        val en = FinanceStrings(AppLanguage.EN)
        val bar = CategoryBreakdown(null, "Kebersihan", isRemainder = false, amount = 1.0, pct = 1f, color = "#000")
        assertEquals("Kebersihan", en.categoryLabel(bar))
    }

    @Test fun short_date_and_printed_timestamp_localize() {
        val id = FinanceStrings(AppLanguage.ID)
        val en = FinanceStrings(AppLanguage.EN)
        assertEquals("04 Agu", id.shortDate(LocalDate(2026, 8, 4)))
        assertEquals("04 Aug", en.shortDate(LocalDate(2026, 8, 4)))
        assertEquals("1 Sep 2026 · 09.05", id.printedAt(LocalDateTime(2026, 9, 1, 9, 5)))
        assertEquals("1 Sep 2026 · 09:05", en.printedAt(LocalDateTime(2026, 9, 1, 9, 5)))
    }

    @Test fun transaction_count_and_file_name() {
        val id = FinanceStrings(AppLanguage.ID)
        val en = FinanceStrings(AppLanguage.EN)
        assertEquals("3 transaksi", id.pdfTransactionCount(3))
        assertEquals("1 transaction", en.pdfTransactionCount(1))
        assertEquals("3 transactions", en.pdfTransactionCount(3))
        assertEquals("Rentzy-Laporan-2026-08.pdf", id.reportFileName(ReportRange(2026, 8)))
        assertEquals("Rentzy-Report-2026-12.pdf", en.reportFileName(ReportRange(2026, 12)))
    }
}
