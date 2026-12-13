package com.rentzy.ads

import kotlinx.coroutines.flow.StateFlow

/**
 * Ad privacy controls the user must be able to reach (Google UMP). Where privacy law
 * requires it (EEA/UK/CH), [privacyOptionsRequired] is true and Settings shows an entry
 * that calls [showPrivacyOptions] so consent can be changed at any time.
 */
interface AdsConsent {
    val privacyOptionsRequired: StateFlow<Boolean>
    fun showPrivacyOptions()
}
