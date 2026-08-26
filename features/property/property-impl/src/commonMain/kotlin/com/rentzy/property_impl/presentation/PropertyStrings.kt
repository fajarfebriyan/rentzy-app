package com.rentzy.property_impl.presentation

import com.rentzy.baseclass.domain.AppLanguage
import com.rentzy.baseclass.domain.BillStatus
import com.rentzy.baseclass.domain.BillingPeriod
import kotlinx.datetime.LocalDate

/**
 * In-code EN/ID strings + locale-aware date/period formatting for the Property feature,
 * selected by the app's own [AppLanguage] (from SettingsStore). Mirrors HomeStrings —
 * composeResources are intentionally not used (not packaged by the KMP-library plugin,
 * and the in-app toggle must win over the system locale).
 */
class PropertyStrings(private val lang: AppLanguage) {

    // Properti list (05)
    val propertiesTitle get() = t("Properties", "Properti")
    val searchPlaceholder get() = t("Search properties…", "Cari properti…")
    val emptyTitle get() = t("No properties yet", "Belum ada properti")
    val emptyBody get() = t("Add your first property to get started.", "Tambahkan properti pertama Anda untuk memulai.")
    val addProperty get() = t("Add property", "Tambah properti")
    val errorTitle get() = t("Couldn't load properties", "Gagal memuat properti")

    // Detail properti (06)
    val totalUnits get() = t("Total units", "Total unit")
    val occupied get() = t("Occupied", "Terisi")
    val vacant get() = t("Vacant", "Kosong")
    val filterAll get() = t("All", "Semua")
    val addUnit get() = t("+ Add unit", "+ Tambah unit")
    val unitsEmpty get() = t("No units yet", "Belum ada unit")

    // Detail unit (07)
    val currentTenant get() = t("CURRENT TENANT", "PENYEWA SAAT INI")
    val noTenant get() = t("No tenant — available", "Belum ada penyewa — siap disewakan")
    val billPeriodLabel get() = t("Billing period", "Periode tagih")
    val leaseStart get() = t("Lease start", "Mulai sewa")
    val deposit get() = t("Deposit", "Deposit")
    val billHistory get() = t("BILL HISTORY", "RIWAYAT TAGIHAN")
    val billsEmpty get() = t("No bills yet", "Belum ada tagihan")
    val endLease get() = t("End lease", "Akhiri sewa")
    val endLeaseConfirmTitle get() = t("End this lease?", "Akhiri sewa ini?")
    val endLeaseConfirmBody get() = t("The unit will become vacant.", "Unit akan menjadi kosong.")
    val addBill get() = t("+ Bill", "+ Tagihan")
    val newLease get() = t("New lease", "Sewa baru")

    // Forms
    val newProperty get() = t("New property", "Properti baru")
    val editProperty get() = t("Edit property", "Edit properti")
    val fieldPropertyName get() = t("PROPERTY NAME", "NAMA PROPERTI")
    val fieldAddress get() = t("ADDRESS", "ALAMAT")
    val save get() = t("Save", "Simpan")
    val newUnit get() = t("New unit", "Unit baru")
    val editUnit get() = t("Edit unit", "Edit unit")
    val fieldUnitLabel get() = t("UNIT LABEL", "LABEL UNIT")
    val fieldRentalType get() = t("RENTAL TYPE", "TIPE SEWA")
    val fieldBaseRent get() = t("RENT AMOUNT", "NILAI SEWA")
    val editRentNote get() = t(
        "Changing the rent only applies to new leases. Existing leases and their bills stay the same.",
        "Perubahan nilai sewa hanya berlaku untuk sewa baru. Sewa berjalan dan tagihannya tidak berubah.",
    )
    val fieldBillingPeriod get() = t("PERIOD", "PERIODE")
    val selectType get() = t("Select type", "Pilih tipe")
    val addType get() = t("+ Add type", "+ Tambah tipe")
    val newTypeTitle get() = t("New rental type", "Tipe sewa baru")
    val typeNamePlaceholder get() = t("Type name", "Nama tipe")
    val cancel get() = t("Cancel", "Batal")
    val add get() = t("Add", "Tambah")

    fun unitsCount(n: Int) = t("$n units", "$n unit")
    fun occupiedOfTotal(occupied: Int, total: Int) = t("$occupied/$total occupied", "$occupied/$total terisi")

    fun billingPeriodLabel(p: BillingPeriod) = when (p) {
        BillingPeriod.MONTHLY -> t("Monthly", "Bulanan")
        BillingPeriod.YEARLY -> t("Yearly", "Tahunan")
        BillingPeriod.CUSTOM -> t("Custom", "Kustom")
    }

    fun rentSuffix(p: BillingPeriod) = when (p) {
        BillingPeriod.MONTHLY -> t(" / month", " / bulan")
        BillingPeriod.YEARLY -> t(" / year", " / tahun")
        BillingPeriod.CUSTOM -> ""
    }

    fun billingPeriodWithDueDay(p: BillingPeriod, day: Int) =
        t("${billingPeriodLabel(p)} · day $day", "${billingPeriodLabel(p)} · tgl $day")

    fun statusLabel(status: BillStatus) = when (status) {
        BillStatus.PAID -> t("Paid", "Lunas")
        BillStatus.PARTIAL -> t("Partial", "Sebagian")
        BillStatus.LATE -> t("Late", "Telat")
        BillStatus.UNPAID -> t("Unpaid", "Belum bayar")
    }

    fun dueOn(date: LocalDate) = t("Due ${shortDate(date)}", "Jatuh tempo ${shortDate(date)}")
    fun paidOn(date: LocalDate) = t("Paid ${shortDate(date)}", "Dibayar ${shortDate(date)}")

    fun shortDate(date: LocalDate): String = "${date.dayOfMonth} ${monthAbbr(date.monthNumber)} ${date.year}"
    fun billPeriod(date: LocalDate): String = "${monthAbbr(date.monthNumber)} ${date.year}"

    /** Trailing token of a unit label as a compact badge, e.g. "Kamar A3" → "A3", "Kios" → "K". */
    fun unitShortBadge(label: String): String {
        val trimmed = label.trim()
        val lastToken = trimmed.substringAfterLast(' ', missingDelimiterValue = "")
        return if (lastToken.isNotEmpty()) lastToken.take(3) else trimmed.take(1).uppercase()
    }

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
