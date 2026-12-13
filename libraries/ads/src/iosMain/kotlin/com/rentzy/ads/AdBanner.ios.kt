package com.rentzy.ads

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** No ads on iOS yet (needs the Google Mobile Ads iOS SDK, ATT prompt and SKAdNetwork IDs). */
@Composable
actual fun AdBanner(modifier: Modifier) = Unit
