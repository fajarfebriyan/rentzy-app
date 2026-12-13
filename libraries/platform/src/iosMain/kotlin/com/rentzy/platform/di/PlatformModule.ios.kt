package com.rentzy.platform.di

import com.rentzy.platform.AppInfo
import com.rentzy.platform.IosAppInfo
import com.rentzy.platform.FilePreviewer
import com.rentzy.platform.IosFilePreviewer
import com.rentzy.platform.IosNotifier
import com.rentzy.platform.IosReportExporter
import com.rentzy.platform.IosSharer
import com.rentzy.platform.Notifier
import com.rentzy.platform.ReportExporter
import com.rentzy.platform.Sharer
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformModule: Module = module {
    single<AppInfo> { IosAppInfo() }
    single<Sharer> { IosSharer() }
    single<Notifier> { IosNotifier() }
    single<ReportExporter> { IosReportExporter() }
    single<FilePreviewer> { IosFilePreviewer() }
}
