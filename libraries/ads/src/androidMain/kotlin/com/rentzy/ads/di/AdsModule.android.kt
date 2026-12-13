package com.rentzy.ads.di

import com.rentzy.ads.AdsConsent
import com.rentzy.ads.AndroidAds
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.bind
import org.koin.dsl.module

actual val adsModule = module {
    single { AndroidAds(androidContext()) } bind AdsConsent::class
}
