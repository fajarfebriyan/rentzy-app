package com.rentzy.home_impl.presentation

import com.rentzy.baseclass.domain.AppLanguage
import kotlin.math.abs

/**
 * In-code EN/ID localization for the Beranda screen, selected by the app's own
 * [AppLanguage] (from SettingsStore) rather than the system locale. Compose
 * Multiplatform `stringResource` isn't used because the current KMP-library
 * plugin does not package `composeResources` into the Android app, and because
 * the in-app language toggle must win over the device locale.
 */
class HomeStrings(private val lang: AppLanguage) {
    val homeTitle get() = t("Home", "Beranda")
    val incomeThisMonth get() = t("Income this month", "Pemasukan bulan ini")
    val arrears get() = t("Arrears", "Tunggakan")
    val occupancy get() = t("Occupancy", "Hunian")
    val actionRecordPayment get() = t("Record payment", "Catat bayar")
    val actionAddExpense get() = t("Add expense", "Tambah biaya")
    val actionNewBill get() = t("New bill", "Tagihan baru")
    val upcomingBills get() = t("Upcoming bills", "Tagihan mendatang")
    val seeAll get() = t("See all ›", "Semua ›")
    val billsEmpty get() = t("No upcoming bills", "Tidak ada tagihan mendatang")
    val emptyTitle get() = t("No properties yet", "Belum ada properti")
    val emptyBody get() = t(
        "Add your first property to start managing units, tenants and bills.",
        "Tambahkan properti pertama Anda untuk mulai mengelola unit, penyewa, dan tagihan.",
    )
    val emptyCta get() = t("+ Add property", "+ Tambah properti")
    val errorTitle get() = t("Couldn't load dashboard", "Gagal memuat beranda")

    fun greeting(name: String) = t("Hi, $name 👋", "Halo, $name 👋")

    /** Fallback greeting name when the owner hasn't set a profile name yet. */
    val ownerFallback get() = t("Owner", "Pemilik")

    fun monthYear(year: Int, month1to12: Int): String {
        val names = if (lang == AppLanguage.ID) ID_MONTHS else EN_MONTHS
        return "${names[(month1to12 - 1).coerceIn(0, 11)]} $year"
    }
    fun arrearsCount(n: Int) = t("$n late bills", "$n tagihan telat")
    fun occupancyUnits(occupied: Int, total: Int) = "$occupied/$total"
    fun dueOn(date: String) = t("Due $date", "Jatuh tempo $date")

    fun trend(pct: Int): String {
        val arrow = if (pct >= 0) "▲" else "▼"
        return t("$arrow ${abs(pct)}% vs last month", "$arrow ${abs(pct)}% vs bulan lalu")
    }

    private fun t(en: String, id: String) = if (lang == AppLanguage.ID) id else en

    private companion object {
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
