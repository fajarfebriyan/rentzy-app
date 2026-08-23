package com.rentzy.bills_impl.presentation

import com.rentzy.baseclass.domain.AppLanguage
import com.rentzy.baseclass.domain.BillStatus
import com.rentzy.bills_api.model.BillFilter
import com.rentzy.bills_api.model.PaymentMethod
import kotlinx.datetime.LocalDate

/** In-code EN/ID strings + date formatting for the Bills feature (mirrors PropertyStrings). */
class BillsStrings(private val lang: AppLanguage) {

    // Bills list (11)
    val title get() = t("Bills", "Tagihan")
    val emptyTitle get() = t("No bills yet", "Belum ada tagihan")
    val emptyBody get() = t("Bills appear here as they come due.", "Tagihan muncul di sini saat jatuh tempo.")
    val errorTitle get() = t("Couldn't load bills", "Gagal memuat tagihan")
    val recordPayment get() = t("Record payment", "Catat bayar")
    val newBill get() = t("New bill", "Tagihan baru")

    // Record payment (12)
    val recordPaymentTitle get() = t("Record payment", "Catat pembayaran")
    val amountPaid get() = t("Amount paid", "Jumlah dibayar")
    val dateLabel get() = t("DATE", "TANGGAL")
    val methodLabel get() = t("METHOD", "METODE")
    val remainingAfter get() = t("Remaining after payment", "Sisa setelah bayar")
    val savePayment get() = t("Save payment", "Simpan pembayaran")

    // New bill (13)
    val newBillTitle get() = t("New bill", "Tagihan baru")
    val fieldUnitLease get() = t("UNIT / LEASE", "UNIT / SEWA")
    val fieldDescription get() = t("DESCRIPTION", "DESKRIPSI")
    val fieldAmount get() = t("AMOUNT", "NOMINAL")
    val fieldDueDate get() = t("DUE DATE", "JATUH TEMPO")
    val fieldPeriod get() = t("PERIOD", "PERIODE")
    val manualBillToggle get() = t("One-off bill (manual)", "Tagihan sekali (manual)")
    val manualBillHint get() = t("Not part of the auto schedule", "Bukan bagian jadwal otomatis")
    val saveBill get() = t("Save bill", "Simpan tagihan")
    val selectLease get() = t("Select unit / lease", "Pilih unit / sewa")

    fun filterLabel(f: BillFilter) = when (f) {
        BillFilter.ALL -> t("All", "Semua")
        BillFilter.UNPAID -> t("Unpaid", "Belum bayar")
        BillFilter.PARTIAL -> t("Partial", "Sebagian")
        BillFilter.LATE -> t("Late", "Telat")
    }

    fun statusLabel(status: BillStatus) = when (status) {
        BillStatus.PAID -> t("Paid", "Lunas")
        BillStatus.PARTIAL -> t("Partial", "Sebagian")
        BillStatus.LATE -> t("Late", "Telat")
        BillStatus.UNPAID -> t("Unpaid", "Belum bayar")
    }

    fun methodLabel(m: PaymentMethod) = when (m) {
        PaymentMethod.CASH -> t("Cash", "Tunai")
        PaymentMethod.TRANSFER -> t("Transfer", "Transfer")
        PaymentMethod.OTHER -> t("Other", "Lainnya")
    }

    fun dueOn(date: LocalDate) = t("Due ${shortDate(date)}", "Jatuh tempo ${shortDate(date)}")
    fun remainingOf(amount: String) = t("Remaining of $amount", "Sisa dari $amount")
    fun periodLabel(date: LocalDate) = "${monthAbbr(date.monthNumber)} ${date.year}"
    fun shortDate(date: LocalDate) = "${date.dayOfMonth} ${monthAbbr(date.monthNumber)} ${date.year}"

    /** "tenant · unit · period" subtitle used on the sheet + list description line. */
    fun billSubtitle(tenant: String, unit: String, period: LocalDate) =
        "$tenant · $unit · ${periodLabel(period)}"

    private fun monthAbbr(month1to12: Int): String {
        val names = if (lang == AppLanguage.ID) ID_MONTHS else EN_MONTHS
        return names[(month1to12 - 1).coerceIn(0, 11)]
    }

    private fun t(en: String, id: String) = if (lang == AppLanguage.ID) id else en

    private companion object {
        val EN_MONTHS = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        val ID_MONTHS = listOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des")
    }
}
