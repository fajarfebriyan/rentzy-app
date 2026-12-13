package com.rentzy.settings_impl.presentation

import com.rentzy.baseclass.domain.AppLanguage

/** EN/ID strings for the first-run flow (splash, onboarding) and the Pengaturan screen. */
class SettingsStrings(private val lang: AppLanguage) {
    // Splash
    val tagline get() = t("Manage your rentals", "Kelola sewaan Anda")
    fun splashFooter(version: String) = t("v$version · data stored on device", "v$version · data tersimpan di perangkat")

    // Onboarding — shared
    val back get() = t("Back", "Kembali")
    val next get() = t("Next", "Lanjut")
    fun stepOf(n: Int) = t("Step $n of 3", "Langkah $n dari 3")

    // Onboarding — step 1
    val welcomeTitle get() = t("Welcome to Rentzy", "Selamat datang di Rentzy")
    val welcomeSubtitle get() = t(
        "Manage properties, tenants, bills & finances — all stored on your phone.",
        "Kelola properti, penyewa, tagihan & keuangan — semua tersimpan di ponsel Anda.",
    )
    val languageLabel get() = t("LANGUAGE", "BAHASA")
    val currencyLabel get() = t("CURRENCY", "MATA UANG")
    val currencyRupiah get() = t("Indonesian Rupiah", "Rupiah Indonesia")

    // Onboarding — step 2
    val nameTitle get() = t("What's your name?", "Siapa nama Anda?")
    val nameSubtitle get() = t(
        "Used to greet you on the home screen and as the sender name on receipts.",
        "Dipakai untuk sapaan di beranda dan nama pengirim struk ke penyewa.",
    )
    val fullNameLabel get() = t("FULL NAME", "NAMA LENGKAP")
    val fullNamePlaceholder get() = t("e.g. Hendra Pratama", "cth. Hendra Pratama")
    val whatsappOptionalLabel get() = t("WHATSAPP NUMBER · optional", "NOMOR WHATSAPP · opsional")
    val phonePlaceholder get() = t("e.g. 0812 3456 7890", "cth. 0812 3456 7890")
    val nameHint get() = t(
        "You can change your name anytime in More › Profile.",
        "Nama bisa diubah kapan saja di Lainnya › Profil.",
    )

    // Onboarding — step 3
    val firstPropertyTitle get() = t("Your first property", "Properti pertama Anda")
    val firstPropertySubtitle get() = t(
        "Name the building/location, then add its units later.",
        "Beri nama gedung/lokasi, unitnya bisa ditambah nanti.",
    )
    val propertyNameLabel get() = t("PROPERTY NAME", "NAMA PROPERTI")
    val propertyNamePlaceholder get() = t("e.g. Kos Melati", "cth. Kos Melati")
    val addressLabel get() = t("ADDRESS", "ALAMAT")
    val addressPlaceholder get() = t("e.g. Jl. Melati No. 12", "cth. Jl. Melati No. 12")
    val finish get() = t("Finish & start", "Selesai & mulai")

    // Settings (Pengaturan)
    val settingsTitle get() = t("Settings", "Pengaturan")
    val prefsSection get() = t("PREFERENCES", "PREFERENSI")
    val languageRow get() = t("Language", "Bahasa")
    val currencyRow get() = t("Currency", "Mata uang")
    val dataSection get() = t("DATA", "DATA")
    val profileTitle get() = t("Profile", "Profil")
    val profileNotSet get() = t("Not set", "Belum diatur")
    val cancel get() = t("Cancel", "Batal")
    val ownerNameLabel get() = t("USER NAME", "NAMA PENGGUNA")
    val ownerNamePlaceholder get() = t("Your name", "Nama Anda")
    val whatsappLabel get() = t("WHATSAPP NUMBER", "NOMOR WHATSAPP")
    val saveProfile get() = t("Save profile", "Simpan profil")
    val allTenants get() = t("All tenants", "Semua penyewa")
    val remindersSection get() = t("REMINDERS", "PENGINGAT")
    val remindersHint get() = t(
        "Get a heads-up before bills are due and leases end.",
        "Dapat peringatan sebelum tagihan jatuh tempo dan kontrak berakhir.",
    )
    val billDueReminder get() = t("Bill due", "Tagihan jatuh tempo")
    val billDueReminderDetail get() = t("Before the due date", "Sebelum jatuh tempo")
    val leaseEndReminder get() = t("Lease ending", "Kontrak berakhir")
    val leaseEndDetail2 get() = t("30 days before it ends", "30 hari sebelum berakhir")
    val reminderOffsetRow get() = t("Remind me", "Ingatkan saya")
    fun reminderOffsetValue(days: Int) = t("$days days before", "$days hari sebelum")
    val permissionDeniedHint get() = t(
        "Notifications are off. Enable them for Rentzy in your phone's Settings.",
        "Notifikasi mati. Aktifkan untuk Rentzy di Pengaturan ponsel Anda.",
    )
    val aboutSection get() = t("ABOUT", "TENTANG")
    val privacyPolicyRow get() = t("Privacy policy", "Kebijakan privasi")
    val adPrivacyRow get() = t("Ad privacy choices", "Pilihan privasi iklan")
    val clearAllData get() = t("Delete all data", "Hapus semua data")
    val clearAllDataDetail get() = t("Start over with an empty app", "Mulai lagi dari aplikasi kosong")
    val clearAllDataConfirmTitle get() = t("Delete all data?", "Hapus semua data?")
    val clearAllDataConfirmBody get() = t(
        "Every property, unit, tenant, lease, bill, payment and expense, plus your profile, reminders and exported reports, will be permanently deleted from this device. There is no backup, so this cannot be undone.",
        "Semua properti, unit, penyewa, kontrak, tagihan, pembayaran, dan pengeluaran, beserta profil, pengingat, dan laporan yang sudah diekspor, akan dihapus permanen dari perangkat ini. Tidak ada cadangan, jadi tindakan ini tidak bisa dibatalkan.",
    )
    val clearAllDataConfirm get() = t("Delete everything", "Hapus semuanya")
    val clearAllDataFailed get() = t(
        "Couldn't delete the data. Please try again.",
        "Data gagal dihapus. Silakan coba lagi.",
    )
    fun footer(version: String) = t("Rentzy v$version · Data stored on this device", "Rentzy v$version · Data tersimpan di perangkat ini")

    private fun t(en: String, id: String) = if (lang == AppLanguage.ID) id else en
}
