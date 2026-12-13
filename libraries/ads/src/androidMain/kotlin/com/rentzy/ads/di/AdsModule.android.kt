package com.rentzy.ads.di

import com.rentzy.ads.AdsConsent
import com.rentzy.ads.AndroidAds
import com.rentzy.ads.InterstitialAds
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.binds
import org.koin.dsl.module

actual val adsModule = module {
    single { AndroidAds(androidContext()) } binds arrayOf(AdsConsent::class, InterstitialAds::class)
}
