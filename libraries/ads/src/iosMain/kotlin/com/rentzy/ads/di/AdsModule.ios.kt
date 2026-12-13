package com.rentzy.ads.di

import com.rentzy.ads.AdsConsent
import com.rentzy.ads.InterstitialAds
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.koin.dsl.module

private object NoAdsConsent : AdsConsent {
    override val privacyOptionsRequired: StateFlow<Boolean> = MutableStateFlow(false)
    override fun showPrivacyOptions() = Unit
}

actual val adsModule = module {
    single<AdsConsent> { NoAdsConsent }
    single<InterstitialAds> { InterstitialAds.None }
}
