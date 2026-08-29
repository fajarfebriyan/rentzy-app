package com.rentzy.settings_impl.reminders

import com.rentzy.baseclass.domain.AppLanguage
import kotlinx.datetime.LocalDate

/**
 * EN/ID content for reminder notifications. Kept separate from SettingsStrings
 * (which holds on-screen labels) because these strings are baked into scheduled
 * notifications. See ShellStrings for why Compose resources aren't used here.
 */
class ReminderStrings(private val lang: AppLanguage) {

    val billTitle get() = t("Bill due soon", "Tagihan segera jatuh tempo")
    val leaseTitle get() = t("Lease ending soon", "Kontrak segera berakhir")

    fun billBody(tenant: String, unit: String, dueDate: LocalDate, amount: String): String =
        t(
            "$tenant – $unit: $amount due ${shortDate(dueDate)}",
            "$tenant – $unit: $amount jatuh tempo ${shortDate(dueDate)}",
        )

    fun leaseBody(tenant: String, unit: String, endDate: LocalDate): String =
        t(
            "$tenant – $unit: lease ends ${shortDate(endDate)}",
            "$tenant – $unit: kontrak berakhir ${shortDate(endDate)}",
        )

    /** e.g. "26 Aug 2026" / "26 Agu 2026". Month 1..12 -> 0-based index. */
    fun shortDate(date: LocalDate): String {
        val months = if (lang == AppLanguage.ID) MONTHS_ID else MONTHS_EN
        return "${date.dayOfMonth} ${months[date.monthNumber - 1]} ${date.year}"
    }

    private fun t(en: String, id: String) = if (lang == AppLanguage.ID) id else en

    private companion object {
        val MONTHS_EN = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        val MONTHS_ID = listOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des")
    }
}
