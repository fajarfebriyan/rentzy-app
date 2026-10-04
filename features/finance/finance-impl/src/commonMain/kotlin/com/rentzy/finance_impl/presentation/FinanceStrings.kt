package com.rentzy.finance_impl.presentation

import com.rentzy.baseclass.domain.AppLanguage
import com.rentzy.finance_api.model.CategoryBreakdown
import com.rentzy.finance_api.model.ExpenseCategory
import com.rentzy.finance_api.model.ExpenseListItem
import com.rentzy.finance_api.model.ReportRange
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

/** In-code EN/ID strings + month formatting for the Finance feature (mirrors BillsStrings). */
class FinanceStrings(private val lang: AppLanguage) {

    // Tab + toggle
    val expensesTab get() = t("Expenses", "Pengeluaran")
    val reportTab get() = t("Report", "Laporan")

    // Expenses (14)
    val expensesTitle get() = t("Expenses", "Pengeluaran")
    val addExpense get() = t("+ Add expense", "+ Tambah pengeluaran")
    val emptyTitle get() = t("No expenses yet", "Belum ada pengeluaran")
    val emptyBody get() = t("Costs you record appear here.", "Biaya yang Anda catat muncul di sini.")
    val errorTitle get() = t("Couldn't load expenses", "Gagal memuat pengeluaran")
    fun totalThisMonth(month: ReportRange) = t("Total expenses · ", "Total pengeluaran · ") + monthName(month.month)

    // Add / edit expense sheet (14b)
    val addExpenseTitle get() = t("Add expense", "Tambah pengeluaran")
    val editExpenseTitle get() = t("Edit expense", "Ubah pengeluaran")
    val addExpenseSubtitle get() = t("Record your property's operating costs", "Catat biaya operasional properti Anda")
    val editExpenseSubtitle get() = t("Fix or remove a mistyped entry", "Perbaiki atau hapus data yang salah")
    val saveChanges get() = t("Save changes", "Simpan perubahan")
    val deleteExpense get() = t("Delete expense", "Hapus pengeluaran")
    val deleteExpenseConfirmTitle get() = t("Delete this expense?", "Hapus pengeluaran ini?")
    val deleteExpenseConfirmBody get() = t(
        "This can't be undone.",
        "Tindakan ini tidak bisa dibatalkan.",
    )
    val delete get() = t("Delete", "Hapus")
    val cancel get() = t("Cancel", "Batal")
    val amountLabel get() = t("AMOUNT", "JUMLAH")
    val categoryLabel get() = t("CATEGORY", "KATEGORI")
    val propertyLabel get() = t("PROPERTY", "PROPERTI")
    val dateLabel get() = t("DATE", "TANGGAL")
    val addCategory get() = t("+ Category", "+ Kategori")
    val customCategoryPlaceholder get() = t("Category name", "Nama kategori")
    val saveExpense get() = t("Save expense", "Simpan pengeluaran")
    val allProperties get() = t("All", "Semua")

    // Reports (15)
    val reportTitle get() = t("Report", "Laporan")
    val incomeLabel get() = t("Income", "Pemasukan")
    val expenseLabel get() = t("Expenses", "Pengeluaran")
    val netLabel get() = t("Net profit", "Laba bersih")
    val perCategory get() = t("Expenses by category", "Pengeluaran per kategori")
    val exportExcel get() = t("Excel", "Excel")
    val exportPdf get() = t("PDF", "PDF")
    val shareReport get() = t("Share report", "Bagikan laporan")
    val comingSoon get() = t("Coming soon", "Segera hadir")
    val generatingPdf get() = t("Preparing PDF…", "Menyiapkan PDF…")
    val exportFailed get() = t("Couldn't create the PDF. Please try again.", "Gagal membuat PDF. Coba lagi.")

    // Report PDF (15) — labels inside the exported document
    val allPropertiesLong get() = t("All properties", "Seluruh properti")
    val rentPayment get() = t("Rent payment", "Pembayaran sewa")
    val rentCategory get() = t("Rent", "Sewa")
    val pdfTagline get() = t("Manage your rentals", "Kelola sewaan Anda")
    val pdfTitle get() = t("FINANCIAL REPORT", "LAPORAN KEUANGAN")
    val pdfPeriod get() = t("Period", "Periode")
    val pdfPrinted get() = t("Printed", "Dicetak")
    val pdfPeriodCaps get() = t("PERIOD", "PERIODE")
    val pdfPrintedCaps get() = t("PRINTED", "DICETAK")
    val pdfTotalIn get() = t("TOTAL MONEY IN", "TOTAL UANG MASUK")
    val pdfTotalOut get() = t("TOTAL MONEY OUT", "TOTAL UANG KELUAR")
    val pdfNet get() = t("NET PROFIT", "LABA BERSIH")
    val pdfDetails get() = t("TRANSACTION DETAILS", "DETAIL CATATAN KELUAR MASUK UANG")
    val pdfColDescription get() = t("DESCRIPTION", "KETERANGAN")
    val pdfColUnit get() = t("UNIT / TENANT", "UNIT / PENYEWA")
    val pdfColIn get() = t("IN", "MASUK")
    val pdfColOut get() = t("OUT", "KELUAR")
    val pdfTotal get() = t("TOTAL", "TOTAL")
    val pdfNoTransactions get() = t("No transactions this month", "Tidak ada transaksi bulan ini")
    val pdfNotesTitle get() = t("NOTES", "CATATAN")
    fun pdfNotes(currencyCode: String) = t(
        "Amounts in $currencyCode. Unpaid arrears are not counted as money in.",
        "Nilai dalam $currencyCode. Tunggakan yang belum dibayar tidak dihitung sebagai uang masuk.",
    )
    val pdfFooter get() = t("Generated automatically by Rentzy", "Dibuat otomatis oleh Rentzy")
    fun pdfTransactionCount(n: Int) =
        if (lang == AppLanguage.ID) "$n transaksi" else if (n == 1) "1 transaction" else "$n transactions"

    /** "04 Agu" — the PDF table's date column. */
    fun shortDate(date: LocalDate) =
        "${date.dayOfMonth.toString().padStart(2, '0')} ${shortMonth(date.monthNumber)}"

    /** "1 Sep 2026 · 09.41" (ID uses "." between hour and minute, EN ":"). */
    fun printedAt(at: LocalDateTime): String {
        val sep = if (lang == AppLanguage.ID) "." else ":"
        val time = "${at.hour.toString().padStart(2, '0')}$sep${at.minute.toString().padStart(2, '0')}"
        return "${at.dayOfMonth} ${shortMonth(at.monthNumber)} ${at.year} · $time"
    }

    fun reportFileName(range: ReportRange) =
        t("Rentzy-Report-", "Rentzy-Laporan-") + "${range.year}-${range.month.toString().padStart(2, '0')}.pdf"

    fun categoryLabel(c: ExpenseCategory) = when (c) {
        ExpenseCategory.MAINTENANCE -> t("Maintenance", "Perbaikan")
        ExpenseCategory.UTILITIES -> t("Utilities", "Listrik & air")
        ExpenseCategory.STAFF -> t("Staff", "Gaji penjaga")
        ExpenseCategory.TAX -> t("Tax", "Pajak")
        ExpenseCategory.OTHER -> t("Other", "Lainnya")
    }

    fun categoryLabel(item: ExpenseListItem): String =
        item.category?.let { categoryLabel(it) } ?: item.customLabel.orEmpty()

    fun categoryLabel(bar: CategoryBreakdown): String = when {
        bar.isRemainder -> t("Other", "Lainnya")
        bar.category != null -> categoryLabel(bar.category)
        else -> bar.customLabel.orEmpty()
    }

    fun monthYear(range: ReportRange) = "${monthName(range.month)} ${range.year}"

    private fun monthName(month1to12: Int): String {
        val names = if (lang == AppLanguage.ID) ID_MONTHS else EN_MONTHS
        return names[(month1to12 - 1).coerceIn(0, 11)]
    }

    private fun shortMonth(month1to12: Int): String {
        val names = if (lang == AppLanguage.ID) ID_SHORT_MONTHS else EN_SHORT_MONTHS
        return names[(month1to12 - 1).coerceIn(0, 11)]
    }

    private fun t(en: String, id: String) = if (lang == AppLanguage.ID) id else en

    private companion object {
        val EN_SHORT_MONTHS = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        val ID_SHORT_MONTHS = listOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des")
        val EN_MONTHS = listOf(
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December",
        )
        val ID_MONTHS = listOf(
            "Januari", "Februari", "Maret", "April", "Mei", "Juni",
            "Juli", "Agustus", "September", "Oktober", "November", "Desember",
        )
    }
}
