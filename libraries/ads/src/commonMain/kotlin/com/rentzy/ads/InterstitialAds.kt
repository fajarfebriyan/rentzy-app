package com.rentzy.ads

/**
 * Full-screen ad shown at a natural break (after a PDF export). [showIfReady] suspends
 * until the ad is dismissed, and returns at once when no ad is loaded, when one was shown
 * too recently, or on platforms without ads. It never throws for ad problems.
 */
interface InterstitialAds {
    suspend fun showIfReady()

    /** For platforms without ads, and for tests. */
    object None : InterstitialAds {
        override suspend fun showIfReady() = Unit
    }
}
