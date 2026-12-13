package com.rentzy.ads.di

import org.koin.core.module.Module

/** Binds [com.rentzy.ads.AdsConsent] (and on Android the AdMob controller itself). */
expect val adsModule: Module
