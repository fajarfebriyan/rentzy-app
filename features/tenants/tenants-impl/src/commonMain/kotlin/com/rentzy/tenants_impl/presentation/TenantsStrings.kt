package com.rentzy.tenants_impl.presentation

import com.rentzy.baseclass.domain.AppLanguage
import com.rentzy.baseclass.domain.BillStatus
import com.rentzy.baseclass.domain.BillingPeriod
import kotlinx.datetime.LocalDate

/** In-code EN/ID strings + formatting for the Tenants & Leases feature (mirrors BillsStrings). */
class TenantsStrings(private val lang: AppLanguage) {

    // Tenants list (08)
    val title get() = t("Tenants", "Penyewa")
    val searchHint get() = t("Search name or number…", "Cari nama atau nomor…")
    val emptyTitle get() = t("No tenants yet", "Belum ada penyewa")
    val emptyBody get() = t("Create a lease to add your first tenant.", "Buat kontrak untuk menambah penyewa pertama.")
    val errorTitle get() = t("Couldn't load tenants", "Gagal memuat penyewa")
    val noActiveLease get() = t("No active lease", "Tidak ada sewa aktif")

    // Tenant detail (09)
    val chatWhatsApp get() = t("Chat via WhatsApp", "Chat via WhatsApp")
    val phoneLabel get() = t("Phone", "Telepon")
    val emergencyLabel get() = t("Emergency contact", "Kontak darurat")
    val idLabel get() = t("ID number", "No. KTP")
    val activeLeaseSection get() = t("ACTIVE LEASE", "SEWA AKTIF")
    val notesSection get() = t("NOTES", "CATATAN")
    val editTenant get() = t("Edit tenant", "Ubah penyewa")
    val now get() = t("now", "sekarang")

    // Tenant form sheet
    val addTenantTitle get() = t("New tenant", "Penyewa baru")
    val editTenantTitle get() = t("Edit tenant", "Ubah penyewa")
    val nameLabel get() = t("NAME", "NAMA")
    val phoneField get() = t("PHONE", "TELEPON")
    val emergencyField get() = t("EMERGENCY CONTACT", "KONTAK DARURAT")
    val idField get() = t("ID NUMBER", "NO. KTP")
    val notesField get() = t("NOTES", "CATATAN")
    val saveTenant get() = t("Save tenant", "Simpan penyewa")

    // Lease form (10)
    val newLeaseTitle get() = t("New lease", "Sewa baru")
    val fieldUnit get() = t("UNIT", "UNIT")
    val fieldTenant get() = t("TENANT", "PENYEWA")
    val selectUnit get() = t("Select a vacant unit", "Pilih unit kosong")
    val selectTenant get() = t("Pick or add a tenant", "Pilih atau tambah penyewa")
    val addNew get() = t("+ New", "+ Baru")
    val fieldRent get() = t("RENT AMOUNT", "NILAI SEWA")
    val fieldPeriod get() = t("PERIOD", "PERIODE")
    val fieldDueDay get() = t("DUE DAY", "HARI JATUH TEMPO")
    val fieldDeposit get() = t("DEPOSIT", "DEPOSIT")
    val fieldStart get() = t("START", "MULAI")
    val fieldEnd get() = t("END", "BERAKHIR")
    val optional get() = t("Optional", "Opsional")
    val leaseInfo get() = t(
        "Monthly bills are generated automatically per the period & due day.",
        "Tagihan bulanan akan dibuat otomatis sesuai periode & hari jatuh tempo.",
    )
    val createLease get() = t("Create lease", "Buat kontrak")
    fun dueDayValue(day: Int) = t("Day $day", "Tanggal $day")

    // End lease (Unit Detail confirm)
    val endLeaseTitle get() = t("End this lease?", "Akhiri sewa ini?")
    val endLeaseBody get() = t("The unit will become vacant.", "Unit akan menjadi kosong.")
    val endLeaseConfirm get() = t("End lease", "Akhiri sewa")
    val cancel get() = t("Cancel", "Batal")

    fun periodLabel(p: BillingPeriod): String = when (p) {
        BillingPeriod.MONTHLY -> t("Monthly", "Bulanan")
        BillingPeriod.YEARLY -> t("Yearly", "Tahunan")
        BillingPeriod.CUSTOM -> t("Custom", "Khusus")
    }

    fun rentSuffix(p: BillingPeriod): String = when (p) {
        BillingPeriod.MONTHLY -> t("/mo", "/bln")
        BillingPeriod.YEARLY -> t("/yr", "/thn")
        BillingPeriod.CUSTOM -> ""
    }

    /** Design status labels for the tenant-list dot (08). Null status → no lease. */
    fun paymentStatusLabel(status: BillStatus?): String? = when (status) {
        BillStatus.PAID -> t("Paid", "Lunas")
        BillStatus.LATE -> t("Late", "Telat")
        BillStatus.PARTIAL -> t("Partial", "Sebagian")
        BillStatus.UNPAID -> t("Unpaid", "Belum bayar")
        null -> null
    }

    private val monthsEn = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    private val monthsId = listOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des")

    /** e.g. "22 Feb 2026". */
    fun shortDate(date: LocalDate): String {
        val months = if (lang == AppLanguage.ID) monthsId else monthsEn
        return "${date.dayOfMonth} ${months[date.monthNumber - 1]} ${date.year}"
    }

    private fun t(en: String, id: String) = if (lang == AppLanguage.ID) id else en
}
