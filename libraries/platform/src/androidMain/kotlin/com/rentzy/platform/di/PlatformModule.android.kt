package com.rentzy.platform.di

import com.rentzy.platform.AndroidFilePreviewer
import com.rentzy.platform.AndroidNotifier
import com.rentzy.platform.AndroidReportExporter
import com.rentzy.platform.AndroidSharer
import com.rentzy.platform.AppInfo
import com.rentzy.platform.AndroidAppInfo
import com.rentzy.platform.FilePreviewer
import com.rentzy.platform.NotificationPermissionGateway
import com.rentzy.platform.Notifier
import com.rentzy.platform.ReportExporter
import com.rentzy.platform.Sharer
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformModule: Module = module {
    single<AppInfo> { AndroidAppInfo(androidContext()) }
    single<Sharer> { AndroidSharer(androidContext()) }
    single { NotificationPermissionGateway() }
    single<Notifier> { AndroidNotifier(androidContext(), get()) }
    single<ReportExporter> { AndroidReportExporter(androidContext()) }
    single<FilePreviewer> { AndroidFilePreviewer(androidContext(), get()) }
}
