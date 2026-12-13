package com.rentzy.ads

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Full-width anchored banner ad. Takes no space until an ad has actually loaded, and
 * renders nothing while the user's ad consent is unknown or on platforms without ads
 * (iOS, for now).
 */
@Composable
expect fun AdBanner(modifier: Modifier = Modifier)
