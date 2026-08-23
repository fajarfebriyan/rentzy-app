package com.rentzy.shared.ui

import com.rentzy.baseclass.domain.AppLanguage
import com.rentzy.shared.navigation.RentzyDestination

/**
 * In-code EN/ID localization for the app shell (tab labels + placeholder
 * screens), selected by the app's own [AppLanguage] from SettingsStore.
 * See HomeStrings for why Compose resources aren't used here.
 */
class ShellStrings(private val lang: AppLanguage) {
    val comingSoon get() = t("Coming soon", "Segera hadir")
    val bills get() = t("Bills", "Tagihan")
    val finance get() = t("Finance", "Keuangan")
    val more get() = t("More", "Lainnya")
    val sampleDataSection get() = t("SAMPLE DATA", "DATA CONTOH")
    val fillSampleData get() = t("Fill sample data", "Isi data contoh")
    val clearAllData get() = t("Clear all data", "Hapus semua data")
    val sampleDataHint get() = t(
        "Populate the app with example properties, tenants, bills and payments.",
        "Isi app dengan contoh properti, penyewa, tagihan, dan pembayaran.",
    )

    fun tabLabel(destination: RentzyDestination): String = when (destination) {
        RentzyDestination.BERANDA -> t("Home", "Beranda")
        RentzyDestination.PROPERTI -> t("Properties", "Properti")
        RentzyDestination.TAGIHAN -> t("Bills", "Tagihan")
        RentzyDestination.KEUANGAN -> t("Finance", "Keuangan")
        RentzyDestination.LAINNYA -> t("More", "Lainnya")
    }

    private fun t(en: String, id: String) = if (lang == AppLanguage.ID) id else en
}
