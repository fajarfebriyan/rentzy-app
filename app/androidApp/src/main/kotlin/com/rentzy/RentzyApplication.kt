package com.rentzy

import android.app.Application
import android.content.pm.ApplicationInfo
import com.rentzy.baseclass.domain.AppLanguage
import com.rentzy.localstorage.SettingsStore
import com.rentzy.platform.ReminderNotifications
import com.rentzy.shared.di.initKoin
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import org.koin.android.ext.android.get
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger

class RentzyApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        initKoin {
            if ((applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0) androidLogger()
            androidContext(this@RentzyApplication)
        }
        setUpReminderNotifications()
    }

    /** Runs before any reminder receiver, so the channel and icon are ready when one fires. */
    private fun setUpReminderNotifications() {
        ReminderNotifications.smallIconRes = R.drawable.ic_stat_rentzy
        val settings: SettingsStore = get()
        // Create it synchronously so a receiver firing right after this sees it, then
        // keep its name (shown in system settings) in step with the in-app language.
        ReminderNotifications.ensureChannel(this, channelName(settings.language.value))
        MainScope().launch {
            settings.language.drop(1).collect { language ->
                ReminderNotifications.ensureChannel(this@RentzyApplication, channelName(language))
            }
        }
    }

    private fun channelName(language: AppLanguage): String =
        if (language == AppLanguage.ID) "Pengingat tagihan & kontrak" else "Bill & lease reminders"
}
