package com.rentzy.ads

import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import com.google.android.gms.ads.MobileAds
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
import java.lang.ref.WeakReference
import java.util.concurrent.atomic.AtomicBoolean

/**
 * AdMob + Google UMP for Android. The host Activity calls [attach] on create: that asks
 * UMP for the user's consent status (showing the consent form where the law requires it)
 * and starts the Mobile Ads SDK once ads may be requested. [AdBanner] waits on
 * [canRequestAds], so no ad request is made before consent is settled.
 */
class AndroidAds(context: Context) : AdsConsent {
    private val appContext = context.applicationContext
    private val consentInfo: ConsentInformation = UserMessagingPlatform.getConsentInformation(appContext)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val sdkStarted = AtomicBoolean(false)
    private var activityRef: WeakReference<Activity>? = null

    /** The banner ad-unit id, from the app manifest's `com.rentzy.ads.BANNER_UNIT_ID` meta-data. */
    val bannerUnitId: String = appContext.packageManager
        .getApplicationInfo(appContext.packageName, PackageManager.GET_META_DATA)
        .metaData?.getString(META_BANNER_UNIT_ID)
        .orEmpty()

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
            scope.launch { MobileAds.initialize(appContext) { _canRequestAds.value = true } }
        } else {
            _canRequestAds.value = true
        }
    }

    private companion object {
        const val META_BANNER_UNIT_ID = "com.rentzy.ads.BANNER_UNIT_ID"
    }
}
