package com.rentzy.settings_impl.presentation

import androidx.compose.animation.core.Animatable
import com.rentzy.platform.AppInfo
import org.koin.compose.koinInject
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rentzy.baseclass.domain.AppLanguage
import com.rentzy.design.component.RentzyMark
import com.rentzy.design.theme.RentzyTheme

private const val SPLASH_MS = 2100

@Composable
fun SplashScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
    appInfo: AppInfo = koinInject(),
) {
    val strings = SettingsStrings(AppLanguage.ID)
    val markScale = remember { Animatable(0.45f) }
    val progress = remember { Animatable(0f) }
    val done = remember { mutableStateOf(false) }
    fun finishOnce() { if (!done.value) { done.value = true; onFinished() } }

    LaunchedEffect(Unit) {
        markScale.animateTo(1f, tween(700))
    }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(SPLASH_MS, easing = LinearEasing))
        finishOnce()
    }

    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier
            .fillMaxSize()
            .background(RentzyTheme.tokens.headerGradient)
            .clickable(interactionSource = interaction, indication = null) { finishOnce() },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Box(
                Modifier.size(132.dp).clip(RoundedCornerShape(36.dp)).background(Color.White.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                RentzyMark(Modifier.size(74.dp).scale(markScale.value))
            }
            Text("Rentzy", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 42.sp, modifier = Modifier.padding(top = 26.dp))
            Text(strings.tagline, color = Color.White.copy(alpha = 0.9f), fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 10.dp))
        }
        Column(
            Modifier.fillMaxSize().padding(bottom = 50.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Bottom,
        ) {
            Box(Modifier.width(132.dp).height(4.dp).clip(RoundedCornerShape(3.dp)).background(Color.White.copy(alpha = 0.28f))) {
                Box(Modifier.fillMaxWidth(progress.value).height(4.dp).clip(RoundedCornerShape(3.dp)).background(Color.White))
            }
            Text(
                strings.splashFooter(appInfo.versionName),
                color = Color.White.copy(alpha = 0.75f),
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 20.dp).alpha(0.9f),
            )
        }
    }
}
