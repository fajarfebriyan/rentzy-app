package com.rentzy.ads

import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.os.SystemClock
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import java.lang.ref.WeakReference
import java.util.concurrent.atomic.AtomicBoolean

/**
 * AdMob + Google UMP for Android. The host Activity calls [attach] on create: that asks
 * UMP for the user's consent status (showing the consent form where the law requires it)
 * and starts the Mobile Ads SDK once ads may be requested. [AdBanner] waits on
 * [canRequestAds], so no ad request is made before consent is settled. Also serves the
 * post-export interstitial, preloaded so it can show without a wait.
 */
class AndroidAds(context: Context) : AdsConsent, InterstitialAds {
    private val appContext = context.applicationContext
    private val consentInfo: ConsentInformation = UserMessagingPlatform.getConsentInformation(appContext)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val sdkStarted = AtomicBoolean(false)
    private var activityRef: WeakReference<Activity>? = null

    private val metaData = appContext.packageManager
        .getApplicationInfo(appContext.packageName, PackageManager.GET_META_DATA)
        .metaData

    /** The banner ad-unit id, from the app manifest's `com.rentzy.ads.BANNER_UNIT_ID` meta-data. */
    val bannerUnitId: String = metaData?.getString(META_BANNER_UNIT_ID).orEmpty()
    private val interstitialUnitId: String = metaData?.getString(META_INTERSTITIAL_UNIT_ID).orEmpty()

    // Interstitial state: touched on the main thread only.
    private var interstitial: InterstitialAd? = null
    private var interstitialLoading = false
    private var lastInterstitialAt = 0L

    private val _canRequestAds = MutableStateFlow(false)
    val canRequestAds: StateFlow<Boolean> = _canRequestAds.asStateFlow()

    private val _privacyOptionsRequired = MutableStateFlow(false)
    override val privacyOptionsRequired: StateFlow<Boolean> = _privacyOptionsRequired.asStateFlow()

    fun attach(activity: Activity) {
        activityRef = WeakReference(activity)
        // Consent given in an earlier session is valid right away; don't hold ads back
        // while the (network) status refresh below runs.
        onConsentSettled()
        val params = ConsentRequestParameters.Builder().build()
        consentInfo.requestConsentInfoUpdate(
            activity,
            params,
            {
                val current = activityRef?.get() ?: return@requestConsentInfoUpdate
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(current) { onConsentSettled() }
            },
            { onConsentSettled() }, // offline or misconfigured: fall back to the last known status
        )
    }

    fun detach(activity: Activity) {
        if (activityRef?.get() === activity) activityRef = null
    }

    override fun showPrivacyOptions() {
        val activity = activityRef?.get() ?: return
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { onConsentSettled() }
    }

    private fun onConsentSettled() {
        _privacyOptionsRequired.value =
            consentInfo.privacyOptionsRequirementStatus == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
        if (!consentInfo.canRequestAds() || bannerUnitId.isEmpty()) return
        if (sdkStarted.compareAndSet(false, true)) {
            // Google recommends initializing off the main thread.
            scope.launch {
                MobileAds.initialize(appContext) {
                    _canRequestAds.value = true
                    scope.launch(Dispatchers.Main) { preloadInterstitial() }
                }
            }
        } else {
            _canRequestAds.value = true
        }
    }

    override suspend fun showIfReady() = withContext(Dispatchers.Main) {
        val ad = interstitial
        val activity = activityRef?.get()
        val tooSoon = SystemClock.elapsedRealtime() - lastInterstitialAt < MIN_INTERSTITIAL_GAP_MS
        if (ad == null || activity == null || tooSoon || !_canRequestAds.value) {
            preloadInterstitial()
            return@withContext
        }
        interstitial = null // an interstitial can only be shown once
        suspendCancellableCoroutine { cont ->
            ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdShowedFullScreenContent() {
                    lastInterstitialAt = SystemClock.elapsedRealtime()
                }
                override fun onAdDismissedFullScreenContent() {
                    if (cont.isActive) cont.resume(Unit)
                }
                override fun onAdFailedToShowFullScreenContent(error: AdError) {
                    if (cont.isActive) cont.resume(Unit)
                }
            }
            ad.show(activity)
        }
        preloadInterstitial()
    }

    private fun preloadInterstitial() {
        if (interstitialUnitId.isEmpty() || interstitial != null || interstitialLoading || !_canRequestAds.value) return
        interstitialLoading = true
        InterstitialAd.load(
            appContext,
            interstitialUnitId,
            AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    interstitial = ad
                    interstitialLoading = false
                }
                override fun onAdFailedToLoad(error: LoadAdError) {
                    interstitialLoading = false
                }
            },
        )
    }

    private companion object {
        const val META_BANNER_UNIT_ID = "com.rentzy.ads.BANNER_UNIT_ID"
        const val META_INTERSTITIAL_UNIT_ID = "com.rentzy.ads.INTERSTITIAL_UNIT_ID"
        /** At most one full-screen ad every 3 minutes, however many reports are exported. */
        const val MIN_INTERSTITIAL_GAP_MS = 3 * 60 * 1000L
    }
}
