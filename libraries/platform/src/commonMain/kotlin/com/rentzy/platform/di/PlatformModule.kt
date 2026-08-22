package com.rentzy.platform.di

import org.koin.core.module.Module

/**
 * Provides the platform bridges: [com.rentzy.platform.Sharer],
 * [com.rentzy.platform.Notifier] and [com.rentzy.platform.ReportExporter].
 */
expect val platformModule: Module
