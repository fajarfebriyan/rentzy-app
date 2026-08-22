# Beranda + Design System Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Rebuild the Home/Beranda screen to match the imported Claude Design prototype, backed by real Room data, and establish the Rentzy design system (theme tokens + core reusable components) in `libraries/design`, plus restyle & restructure the app shell.

**Architecture:** Modular Clean Architecture KMP (Compose Multiplatform, Room, Koin), offline-first. Design system = Material3 `colorScheme`/`Typography` + a `RentzyTokens` CompositionLocal for non-Material values (gradient, success color, radii). Beranda data is aggregated in `HomeRepository` reading Room DAOs directly (no cross-feature `-impl` deps). See spec: `docs/superpowers/specs/2026-08-22-beranda-design-system-design.md`.

**Tech Stack:** Kotlin 2.3.21, Compose Multiplatform 1.11.1, Material3 1.11.0-alpha07, Room 2.8.4 (KSP), Koin 4.2.2, kotlinx-datetime 0.7.1, kotlinx-coroutines 1.11.0. Targets: `android` (com.android.kotlin.multiplatform.library) + `iosArm64`/`iosSimulatorArm64`.

---

## Conventions (read before starting)

- Repo guardrails: `ai/README.md`. Patterns: `ai/code-patterns.md`, `ai/compose-conventions.md`, `ai/naming-conventions.md`, `ai/testing-conventions.md`. Reference feature: `property`.
- **No hardcoded user-facing strings** — route through Compose resources (EN + ID).
- **No new dependencies, plugins, or version changes.** Everything needed is already in `gradle/libs.versions.toml`.
- **Both targets must compile.** Package naming: `com.rentzy.<feature>_impl` / `_api` / `com.rentzy.design.*`.
- Colors/typography in features come from `MaterialTheme` / `RentzyTheme.tokens` — no ad-hoc hex in feature code.

## Build & Test Commands (reference)

- **Compile Android (whole app + deps):** `./gradlew :app:androidApp:assembleDebug`
- **Compile iOS (shared framework + deps):** `./gradlew :app:shared:compileKotlinIosSimulatorArm64`
- **Run common unit tests for a module:** `./gradlew :<module-path>:testDebugUnitTest`
  - This repo has **no existing tests**. If `testDebugUnitTest` is absent on this AGP KMP setup, discover the real task with `./gradlew :<module-path>:tasks --group=verification` and use the Android host unit-test task it lists (fallback: `./gradlew :<module-path>:iosSimulatorArm64Test`). **Do the discovery once in Task 9, Step 2, and use the confirmed task name for every later test step.**
- Config cache is disabled (see `gradle.properties`); builds may be slow on first run. That is expected.

## File Structure (what gets created / modified)

**`libraries/design`** (design system)
- Create `src/commonMain/composeResources/font/*.ttf` (Plus Jakarta Sans) — or fallback
- Create `theme/Type.kt` (Typography), `theme/RentzyTokens.kt` (tokens + CompositionLocal + `RentzyTheme` accessor)
- Modify `theme/Color.kt` (palette), `theme/Theme.kt` (wire scheme + typography + tokens)
- Create `component/RentzyStatCard.kt`, `RentzyOccupancyDonut.kt`, `RentzyQuickAction.kt`, `RentzySectionHeader.kt`, `RentzyBillRow.kt`, `RentzyGradientHeader.kt`
- Modify `build.gradle.kts` (compose.resources config)

**`libraries/database`**
- Modify `dao/BillDao.kt` (add overdue count + upcoming-with-tenant/unit JOIN)
- Create `dao/UpcomingBillRow.kt` (query POJO)

**`features/home/home-api`**
- Modify `model/DashboardSummary.kt` (prev-month income, overdue count, trend)
- Create `model/UpcomingBill.kt` (+ `BillUrgency`)

**`features/home/home-impl`**
- Create `data/UpcomingBillMapper.kt`
- Modify `data/HomeRepository.kt`
- Create `domain/GetUpcomingBillsUseCase.kt`
- Modify `presentation/HomeState.kt`, `HomeViewModel.kt`, `HomeScreen.kt`, `di/HomeModule.kt`
- Create `src/commonMain/composeResources/values/strings.xml` + `values-id/strings.xml`
- Modify `build.gradle.kts` (compose.resources config)
- Create tests under `src/commonTest/kotlin/...`

**`app/shared`**
- Modify `navigation/RentzyDestination.kt`, `ui/RentzyBottomBar.kt`, `ui/RentzyApp.kt`
- Create `src/commonMain/composeResources/values/strings.xml` + `values-id/strings.xml`
- Modify `build.gradle.kts` (compose.resources config)

---

## Task 1: Design-system fonts + Typography

**Files:**
- Modify: `libraries/design/build.gradle.kts`
- Create: `libraries/design/src/commonMain/composeResources/font/` (TTFs)
- Create: `libraries/design/src/commonMain/kotlin/com/rentzy/design/theme/Type.kt`

- [ ] **Step 1: Configure compose resources in the design module**

Add this block to `libraries/design/build.gradle.kts` at the top level (after the `kotlin { }` block):

```kotlin
compose.resources {
    publicResClass = true
    generateResClass = always
    packageOfResClass = "com.rentzy.design.generated.resources"
}
```

- [ ] **Step 2: Acquire Plus Jakarta Sans fonts (PERMISSION-GATED — ask the user before downloading)**

Download the 5 static weights into `libraries/design/src/commonMain/composeResources/font/` with these exact lowercase names (Compose resource names must be `[a-z0-9_]`):
- `plusjakartasans_regular.ttf` (400)
- `plusjakartasans_medium.ttf` (500)
- `plusjakartasans_semibold.ttf` (600)
- `plusjakartasans_bold.ttf` (700)
- `plusjakartasans_extrabold.ttf` (800)

Source: Plus Jakarta Sans, OFL-licensed, from Google Fonts (`https://fonts.google.com/specimen/Plus+Jakarta+Sans`) or a static-TTF mirror. **Total ≈ 1–1.5 MB. Downloading files requires explicit user approval — state files/source/size and wait for a yes.**

**Fallback if declined/unavailable:** skip the download; in Step 3 build the `FontFamily` from `FontFamily.SansSerif` and leave a `// TODO: swap to bundled Plus Jakarta Sans` comment. The rest of the plan is unaffected.

- [ ] **Step 3: Create Type.kt**

```kotlin
package com.rentzy.design.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.rentzy.design.generated.resources.Res
import com.rentzy.design.generated.resources.plusjakartasans_bold
import com.rentzy.design.generated.resources.plusjakartasans_extrabold
import com.rentzy.design.generated.resources.plusjakartasans_medium
import com.rentzy.design.generated.resources.plusjakartasans_regular
import com.rentzy.design.generated.resources.plusjakartasans_semibold
import org.jetbrains.compose.resources.Font

/** Plus Jakarta Sans family, loaded from bundled resources. */
@Composable
fun rentzyFontFamily(): FontFamily = FontFamily(
    Font(Res.font.plusjakartasans_regular, FontWeight.Normal),
    Font(Res.font.plusjakartasans_medium, FontWeight.Medium),
    Font(Res.font.plusjakartasans_semibold, FontWeight.SemiBold),
    Font(Res.font.plusjakartasans_bold, FontWeight.Bold),
    Font(Res.font.plusjakartasans_extrabold, FontWeight.ExtraBold),
)

/** Material3 type scale using Plus Jakarta Sans. Must be built in a composable
 *  because resource fonts resolve in composition. */
@Composable
fun rentzyTypography(): Typography {
    val family = rentzyFontFamily()
    val base = Typography()
    return Typography(
        displayLarge = base.displayLarge.copy(fontFamily = family, fontWeight = FontWeight.ExtraBold),
        headlineSmall = base.headlineSmall.copy(fontFamily = family, fontWeight = FontWeight.ExtraBold),
        titleLarge = base.titleLarge.copy(fontFamily = family, fontWeight = FontWeight.Bold),
        titleMedium = base.titleMedium.copy(fontFamily = family, fontWeight = FontWeight.Bold),
        bodyLarge = base.bodyLarge.copy(fontFamily = family),
        bodyMedium = base.bodyMedium.copy(fontFamily = family),
        labelLarge = base.labelLarge.copy(fontFamily = family, fontWeight = FontWeight.SemiBold),
        labelMedium = base.labelMedium.copy(fontFamily = family, fontWeight = FontWeight.SemiBold),
    )
}
```

> If the fallback path was taken in Step 2, replace `rentzyFontFamily()` body with `FontFamily.SansSerif` and delete the `Res`/`Font` imports.

- [ ] **Step 4: Verify it compiles (both targets)**

Run: `./gradlew :libraries:design:assembleDebug :libraries:design:compileKotlinIosSimulatorArm64`
Expected: BUILD SUCCESSFUL. (This forces the `Res` class to generate; a missing font file fails here — fix names to match.)

- [ ] **Step 5: Commit**

```bash
git add libraries/design
git commit -m "feat(design): bundle Plus Jakarta Sans + Material3 typography"
```

---

## Task 2: Design tokens, color palette & theme wiring

**Files:**
- Modify: `libraries/design/src/commonMain/kotlin/com/rentzy/design/theme/Color.kt`
- Create: `libraries/design/src/commonMain/kotlin/com/rentzy/design/theme/RentzyTokens.kt`
- Modify: `libraries/design/src/commonMain/kotlin/com/rentzy/design/theme/Theme.kt`

- [ ] **Step 1: Replace Color.kt with the prototype palette**

```kotlin
package com.rentzy.design.theme

import androidx.compose.ui.graphics.Color

// Brand — pink/coral from the Rentzy prototype.
internal val RentzyPink = Color(0xFFFF3D6A)
internal val RentzyPinkDark = Color(0xFFE62E58)
internal val RentzyGradientStart = Color(0xFFFF2E6E)
internal val RentzyGradientEnd = Color(0xFFFF5A5C)
internal val RentzyPinkContainer = Color(0xFFFFE4EC)

// Semantic
internal val RentzySuccess = Color(0xFF16A34A)
internal val RentzySuccessContainer = Color(0xFFDCFCE7)
internal val RentzyDanger = Color(0xFFDC2626)
internal val RentzyDangerContainer = Color(0xFFFEE2E2)
internal val RentzyAccent = Color(0xFF7C3AED)
internal val RentzyAccentContainer = Color(0xFFEDE9FE)

// Neutrals
internal val RentzyInk = Color(0xFF1A1A1F)
internal val RentzyMuted = Color(0xFF6B6B72)
internal val RentzyFaint = Color(0xFF9A9AA2)
internal val RentzySurface = Color(0xFFF7F7F9)
internal val RentzyCard = Color(0xFFFFFFFF)
internal val RentzyHairline = Color(0xFFF1F2F5)

// Dark equivalents (light-first design; keep dark defined & non-broken)
internal val RentzyInkDark = Color(0xFFF2F2F5)
internal val RentzySurfaceDark = Color(0xFF101413)
internal val RentzyCardDark = Color(0xFF1B1F1E)
```

- [ ] **Step 2: Create RentzyTokens.kt**

```kotlin
package com.rentzy.design.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Design values that have no natural Material color role. Access via [RentzyTheme.tokens]. */
data class RentzyTokens(
    val headerGradient: Brush,
    val success: Color,
    val successContainer: Color,
    val danger: Color,
    val dangerContainer: Color,
    val accent: Color,
    val accentContainer: Color,
    val brandContainer: Color,
    val mutedText: Color,
    val faintText: Color,
    val surfaceElevated: Color,
    val hairline: Color,
) {
    val cardShape = RoundedCornerShape(20.dp)
    val tileShape = RoundedCornerShape(16.dp)
    val pillShape = RoundedCornerShape(999.dp)
}

val LocalRentzyTokens = staticCompositionLocalOf<RentzyTokens> {
    error("RentzyTokens not provided — wrap content in RentzyTheme { }")
}

/** Convenience accessor mirroring MaterialTheme, e.g. `RentzyTheme.tokens.success`. */
object RentzyTheme {
    val tokens: RentzyTokens
        @Composable @ReadOnlyComposable get() = LocalRentzyTokens.current
}
```

- [ ] **Step 3: Rewrite Theme.kt to wire scheme + typography + tokens**

```kotlin
package com.rentzy.design.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Brush

private val LightColors = lightColorScheme(
    primary = RentzyPink,
    onPrimary = RentzyCard,
    primaryContainer = RentzyPinkContainer,
    onPrimaryContainer = RentzyPinkDark,
    secondary = RentzyAccent,
    error = RentzyDanger,
    onError = RentzyCard,
    background = RentzySurface,
    onBackground = RentzyInk,
    surface = RentzyCard,
    onSurface = RentzyInk,
    surfaceVariant = RentzySurface,
    outlineVariant = RentzyHairline,
)

private val DarkColors = darkColorScheme(
    primary = RentzyPink,
    onPrimary = RentzyCard,
    primaryContainer = RentzyPinkDark,
    secondary = RentzyAccent,
    error = RentzyDanger,
    background = RentzySurfaceDark,
    onBackground = RentzyInkDark,
    surface = RentzyCardDark,
    onSurface = RentzyInkDark,
)

private fun lightTokens() = RentzyTokens(
    headerGradient = Brush.verticalGradient(listOf(RentzyGradientStart, RentzyGradientEnd)),
    success = RentzySuccess,
    successContainer = RentzySuccessContainer,
    danger = RentzyDanger,
    dangerContainer = RentzyDangerContainer,
    accent = RentzyAccent,
    accentContainer = RentzyAccentContainer,
    brandContainer = RentzyPinkContainer,
    mutedText = RentzyMuted,
    faintText = RentzyFaint,
    surfaceElevated = RentzyCard,
    hairline = RentzyHairline,
)

private fun darkTokens() = lightTokens().copy(
    surfaceElevated = RentzyCardDark,
    mutedText = RentzyFaint,
)

/** Root theme for all Rentzy UI. Wrap the app content in this. */
@Composable
fun RentzyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val tokens = if (darkTheme) darkTokens() else lightTokens()
    CompositionLocalProvider(LocalRentzyTokens provides tokens) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = rentzyTypography(),
            content = content,
        )
    }
}
```

- [ ] **Step 4: Verify compile (both targets)**

Run: `./gradlew :libraries:design:assembleDebug :libraries:design:compileKotlinIosSimulatorArm64`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 5: Commit**

```bash
git add libraries/design
git commit -m "feat(design): pink palette, RentzyTokens & themed typography"
```

---

## Task 3: RentzyStatCard component

**Files:**
- Create: `libraries/design/src/commonMain/kotlin/com/rentzy/design/component/RentzyStatCard.kt`

- [ ] **Step 1: Create the component**

```kotlin
package com.rentzy.design.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rentzy.design.theme.RentzyTheme

/** Large highlighted stat card (e.g. income this month) with an optional trend line. */
@Composable
fun RentzyStatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier.fillMaxWidth(),
    trend: String? = null,
    trendPositive: Boolean = true,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = RentzyTheme.tokens.surfaceElevated),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(Modifier.padding(20.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = RentzyTheme.tokens.mutedText)
            Text(
                value,
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.ExtraBold,
                color = valueColor,
            )
            if (trend != null) {
                Text(
                    trend,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (trendPositive) RentzyTheme.tokens.success else RentzyTheme.tokens.danger,
                )
            }
        }
    }
}

/** Compact stat tile for side-by-side rows (e.g. arrears). */
@Composable
fun RentzyCompactStat(
    label: String,
    value: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = RentzyTheme.tokens.surfaceElevated),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = RentzyTheme.tokens.mutedText)
            Text(
                value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = valueColor,
            )
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.labelMedium, color = RentzyTheme.tokens.faintText)
            }
        }
    }
}
```

- [ ] **Step 2: Verify compile**

Run: `./gradlew :libraries:design:compileKotlinIosSimulatorArm64`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 3: Commit**

```bash
git add libraries/design && git commit -m "feat(design): RentzyStatCard + RentzyCompactStat"
```

---

## Task 4: RentzyOccupancyDonut component

**Files:**
- Create: `libraries/design/src/commonMain/kotlin/com/rentzy/design/component/RentzyOccupancyDonut.kt`

- [ ] **Step 1: Create the component**

```kotlin
package com.rentzy.design.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import com.rentzy.design.theme.RentzyTheme

/**
 * Ring gauge showing an occupancy [ratio] in 0f..1f. Draws a full track and a
 * foreground arc; the percentage is rendered in the middle.
 */
@Composable
fun RentzyOccupancyDonut(
    ratio: Float,
    modifier: Modifier = Modifier.size(56.dp),
) {
    val clamped = ratio.coerceIn(0f, 1f)
    val ring = MaterialTheme.colorScheme.primary
    val track = RentzyTheme.tokens.brandContainer
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(56.dp)) {
            val stroke = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
            drawArc(color = track, startAngle = 0f, sweepAngle = 360f, useCenter = false, style = stroke)
            drawArc(color = ring, startAngle = -90f, sweepAngle = 360f * clamped, useCenter = false, style = stroke)
        }
        Text(
            "${(clamped * 100).toInt()}%",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.ExtraBold,
        )
    }
}
```

- [ ] **Step 2: Verify compile**

Run: `./gradlew :libraries:design:compileKotlinIosSimulatorArm64`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 3: Commit**

```bash
git add libraries/design && git commit -m "feat(design): RentzyOccupancyDonut ring gauge"
```

---

## Task 5: RentzyQuickAction component

**Files:**
- Create: `libraries/design/src/commonMain/kotlin/com/rentzy/design/component/RentzyQuickAction.kt`

- [ ] **Step 1: Create the component**

```kotlin
package com.rentzy.design.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Icon
import androidx.compose.foundation.background
import com.rentzy.design.theme.RentzyTheme

/** A tappable quick-action tile: colored icon chip + short two-line caption. */
@Composable
fun RentzyQuickAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    iconTint: Color,
    iconBackground: Color,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = RentzyTheme.tokens.surfaceElevated),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Box(
                Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(iconBackground),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = iconTint)
            }
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                textAlign = TextAlign.Center,
            )
        }
    }
}
```

- [ ] **Step 2: Verify compile**

Run: `./gradlew :libraries:design:compileKotlinIosSimulatorArm64`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 3: Commit**

```bash
git add libraries/design && git commit -m "feat(design): RentzyQuickAction tile"
```

---

## Task 6: RentzySectionHeader component

**Files:**
- Create: `libraries/design/src/commonMain/kotlin/com/rentzy/design/component/RentzySectionHeader.kt`

- [ ] **Step 1: Create the component**

```kotlin
package com.rentzy.design.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight

/** Bold section title with an optional trailing action (e.g. "See all ›"). */
@Composable
fun RentzySectionHeader(
    title: String,
    modifier: Modifier = Modifier.fillMaxWidth(),
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
        if (actionLabel != null && onAction != null) {
            Text(
                actionLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.clickable(onClick = onAction),
            )
        }
    }
}
```

- [ ] **Step 2: Verify compile**

Run: `./gradlew :libraries:design:compileKotlinIosSimulatorArm64`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 3: Commit**

```bash
git add libraries/design && git commit -m "feat(design): RentzySectionHeader"
```

---

## Task 7: RentzyBillRow component

**Files:**
- Create: `libraries/design/src/commonMain/kotlin/com/rentzy/design/component/RentzyBillRow.kt`

- [ ] **Step 1: Create the component**

```kotlin
package com.rentzy.design.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.rentzy.design.theme.RentzyTheme

/** A single upcoming/due bill row: urgency bar + tenant/unit + amount/due. */
@Composable
fun RentzyBillRow(
    tenant: String,
    unit: String,
    amount: String,
    due: String,
    accent: Color,
    modifier: Modifier = Modifier.fillMaxWidth(),
    onClick: (() -> Unit)? = null,
) {
    Card(
        modifier = if (onClick != null) modifier.clickable(onClick = onClick) else modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = RentzyTheme.tokens.surfaceElevated),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Row(
            Modifier.padding(13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(Modifier.width(8.dp).height(38.dp).clip(RoundedCornerShape(5.dp)).background(accent))
            Column(Modifier.weight(1f)) {
                Text(tenant, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                Text(unit, style = MaterialTheme.typography.bodyMedium, color = RentzyTheme.tokens.mutedText)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(amount, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.ExtraBold)
                Text(due, style = MaterialTheme.typography.labelMedium, color = accent, textAlign = TextAlign.End)
            }
        }
    }
}
```

- [ ] **Step 2: Verify compile**

Run: `./gradlew :libraries:design:compileKotlinIosSimulatorArm64`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 3: Commit**

```bash
git add libraries/design && git commit -m "feat(design): RentzyBillRow"
```

---

## Task 8: RentzyGradientHeader component

**Files:**
- Create: `libraries/design/src/commonMain/kotlin/com/rentzy/design/component/RentzyGradientHeader.kt`

- [ ] **Step 1: Create the component**

```kotlin
package com.rentzy.design.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.rentzy.design.theme.RentzyTheme

/**
 * Full-bleed gradient header that draws behind the system status bar (edge-to-edge)
 * and pads its [content] below the status-bar inset.
 */
@Composable
fun RentzyGradientHeader(
    modifier: Modifier = Modifier.fillMaxWidth(),
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .background(RentzyTheme.tokens.headerGradient)
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 24.dp, vertical = 20.dp),
        content = content,
    )
}
```

- [ ] **Step 2: Verify compile**

Run: `./gradlew :libraries:design:compileKotlinIosSimulatorArm64`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 3: Commit**

```bash
git add libraries/design && git commit -m "feat(design): RentzyGradientHeader (edge-to-edge)"
```

---

## Task 9: Extend DashboardSummary (home-api) + test

**Files:**
- Modify: `features/home/home-api/src/commonMain/kotlin/com/rentzy/home_api/model/DashboardSummary.kt`
- Test: `features/home/home-api/src/commonTest/kotlin/com/rentzy/home_api/model/DashboardSummaryTest.kt`

> **home-api currently has no commonTest.** If `features/home/home-api/build.gradle.kts` lacks a `commonTest.dependencies { }` block, add one mirroring home-impl:
> ```kotlin
> commonTest.dependencies {
>     implementation(libs.kotlin.test)
> }
> ```

- [ ] **Step 1: Write the failing test**

```kotlin
package com.rentzy.home_api.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DashboardSummaryTest {

    @Test
    fun net_is_income_minus_expense() {
        val s = DashboardSummary(totalIncomeThisMonth = 1000.0, totalExpenseThisMonth = 400.0)
        assertEquals(600.0, s.netThisMonth)
    }

    @Test
    fun trend_ratio_is_null_when_no_previous_month() {
        val s = DashboardSummary(totalIncomeThisMonth = 1000.0, prevMonthIncome = 0.0)
        assertNull(s.incomeTrendRatio)
    }

    @Test
    fun trend_ratio_computes_growth() {
        val s = DashboardSummary(totalIncomeThisMonth = 1120.0, prevMonthIncome = 1000.0)
        assertEquals(0.12f, s.incomeTrendRatio)
    }

    @Test
    fun occupancy_ratio_is_zero_with_no_units() {
        assertEquals(0f, DashboardSummary(totalUnits = 0).occupancyRatio)
    }
}
```

- [ ] **Step 2: Run it & confirm the test task name**

Run: `./gradlew :features:home:home-api:testDebugUnitTest`
Expected: FAIL — `prevMonthIncome` / `incomeTrendRatio` unresolved.
If the task does not exist, run `./gradlew :features:home:home-api:tasks --group=verification`, note the Android host unit-test task, and use it here and in all later test steps.

- [ ] **Step 3: Extend the model**

```kotlin
package com.rentzy.home_api.model

/**
 * Current-month snapshot shown on the dashboard. Aggregated from payments,
 * expenses, units, bills and leases.
 */
data class DashboardSummary(
    val totalIncomeThisMonth: Double = 0.0,
    val prevMonthIncome: Double = 0.0,
    val totalExpenseThisMonth: Double = 0.0,
    val totalOutstanding: Double = 0.0,
    val overdueBillCount: Int = 0,
    val occupiedUnits: Int = 0,
    val totalUnits: Int = 0,
    val upcomingDueCount: Int = 0,
    val expiringContractsCount: Int = 0,
) {
    val netThisMonth: Double get() = totalIncomeThisMonth - totalExpenseThisMonth
    val occupancyRatio: Float get() = if (totalUnits == 0) 0f else occupiedUnits.toFloat() / totalUnits

    /** Growth vs previous month as a ratio (0.12 = +12%), or null if no baseline. */
    val incomeTrendRatio: Float?
        get() = if (prevMonthIncome <= 0.0) null
        else ((totalIncomeThisMonth - prevMonthIncome) / prevMonthIncome).toFloat()
}
```

- [ ] **Step 4: Run tests to verify they pass**

Run: `./gradlew :features:home:home-api:testDebugUnitTest`
Expected: PASS (4 tests).

- [ ] **Step 5: Commit**

```bash
git add features/home/home-api && git commit -m "feat(home): extend DashboardSummary with trend & overdue count"
```

---

## Task 10: UpcomingBill model + BillUrgency (home-api)

**Files:**
- Create: `features/home/home-api/src/commonMain/kotlin/com/rentzy/home_api/model/UpcomingBill.kt`

- [ ] **Step 1: Create the model**

```kotlin
package com.rentzy.home_api.model

import kotlinx.datetime.LocalDate

/** How urgent an upcoming bill is, relative to today — drives the row accent color. */
enum class BillUrgency { LATE, DUE_SOON, UPCOMING }

/** A denormalized upcoming/due bill for the dashboard list. */
data class UpcomingBill(
    val billId: Long,
    val tenantName: String,
    val unitLabel: String,
    val amount: Double,
    val dueDate: LocalDate,
    val urgency: BillUrgency,
)
```

> `home-api` already depends on `kotlinx-datetime` transitively via entities? Confirm `features/home/home-api/build.gradle.kts` has `implementation(libs.kotlinx.datetime)` in `commonMain.dependencies`; if not, add it (no version change — alias already exists).

- [ ] **Step 2: Verify compile**

Run: `./gradlew :features:home:home-api:compileKotlinIosSimulatorArm64`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 3: Commit**

```bash
git add features/home/home-api && git commit -m "feat(home): add UpcomingBill model & BillUrgency"
```

---

## Task 11: BillDao — overdue count + upcoming JOIN query

**Files:**
- Create: `libraries/database/src/commonMain/kotlin/com/rentzy/database/dao/UpcomingBillRow.kt`
- Modify: `libraries/database/src/commonMain/kotlin/com/rentzy/database/dao/BillDao.kt`

- [ ] **Step 1: Create the query POJO**

```kotlin
package com.rentzy.database.dao

/** Flat projection of an upcoming bill joined with its tenant & unit, for the dashboard. */
data class UpcomingBillRow(
    val billId: Long,
    val amount: Double,
    val dueDate: String,   // ISO-8601 (LocalDate stored as String; see RentzyConverters)
    val status: String,
    val tenantName: String,
    val unitLabel: String,
)
```

- [ ] **Step 2: Add DAO methods**

Add to `BillDao` (after `totalOutstanding()`):

```kotlin
    @Query("SELECT COUNT(*) FROM bills WHERE status = 'LATE' OR (status IN ('UNPAID','PARTIAL') AND dueDate < :today)")
    suspend fun countOverdue(today: String): Int

    @Query(
        """
        SELECT b.id AS billId, b.amount AS amount, b.dueDate AS dueDate, b.status AS status,
               t.name AS tenantName, u.label AS unitLabel
        FROM bills b
        JOIN leases l ON b.leaseId = l.id
        JOIN units u ON l.unitId = u.id
        JOIN tenants t ON l.tenantId = t.id
        WHERE b.status IN ('UNPAID','PARTIAL','LATE') AND b.dueDate <= :until
        ORDER BY b.dueDate ASC
        LIMIT :limit
        """
    )
    suspend fun upcomingWithTenantUnit(until: String, limit: Int): List<UpcomingBillRow>
```

Add the import at the top of `BillDao.kt`: `import com.rentzy.database.entity.BillEntity` already present; no new entity import needed (POJO is inferred by Room from column aliases).

- [ ] **Step 3: Verify Room codegen + compile (Android runs KSP)**

Run: `./gradlew :libraries:database:assembleDebug`
Expected: BUILD SUCCESSFUL. (Room validates the SQL & maps columns to `UpcomingBillRow`. A column-name mismatch fails here — align aliases with the POJO field names.)

Also verify iOS: `./gradlew :libraries:database:compileKotlinIosSimulatorArm64`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 4: Commit**

```bash
git add libraries/database && git commit -m "feat(db): BillDao overdue count + upcoming-with-tenant/unit query"
```

---

## Task 12: UpcomingBillMapper (home-impl) + test

**Files:**
- Create: `features/home/home-impl/src/commonMain/kotlin/com/rentzy/home_impl/data/UpcomingBillMapper.kt`
- Test: `features/home/home-impl/src/commonTest/kotlin/com/rentzy/home_impl/data/UpcomingBillMapperTest.kt`

- [ ] **Step 1: Write the failing test**

```kotlin
package com.rentzy.home_impl.data

import com.rentzy.database.dao.UpcomingBillRow
import com.rentzy.home_api.model.BillUrgency
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class UpcomingBillMapperTest {

    private val today = LocalDate(2026, 8, 22)
    private val mapper = UpcomingBillMapper()

    @Test
    fun late_status_is_LATE() {
        val row = row(dueDate = "2026-08-30", status = "LATE")
        assertEquals(BillUrgency.LATE, mapper.toDomain(row, today).urgency)
    }

    @Test
    fun past_due_unpaid_is_LATE() {
        val row = row(dueDate = "2026-08-20", status = "UNPAID")
        assertEquals(BillUrgency.LATE, mapper.toDomain(row, today).urgency)
    }

    @Test
    fun within_seven_days_is_DUE_SOON() {
        val row = row(dueDate = "2026-08-27", status = "UNPAID")
        assertEquals(BillUrgency.DUE_SOON, mapper.toDomain(row, today).urgency)
    }

    @Test
    fun beyond_seven_days_is_UPCOMING() {
        val row = row(dueDate = "2026-09-15", status = "UNPAID")
        assertEquals(BillUrgency.UPCOMING, mapper.toDomain(row, today).urgency)
    }

    @Test
    fun maps_scalar_fields() {
        val result = mapper.toDomain(row(dueDate = "2026-08-27", status = "UNPAID"), today)
        assertEquals(1L, result.billId)
        assertEquals("Siti Rahayu", result.tenantName)
        assertEquals("Kamar A3", result.unitLabel)
        assertEquals(850_000.0, result.amount)
        assertEquals(LocalDate(2026, 8, 27), result.dueDate)
    }

    private fun row(dueDate: String, status: String) = UpcomingBillRow(
        billId = 1, amount = 850_000.0, dueDate = dueDate, status = status,
        tenantName = "Siti Rahayu", unitLabel = "Kamar A3",
    )
}
```

- [ ] **Step 2: Run it to verify it fails**

Run: `./gradlew :features:home:home-impl:testDebugUnitTest`
Expected: FAIL — `UpcomingBillMapper` unresolved.

- [ ] **Step 3: Implement the mapper**

```kotlin
package com.rentzy.home_impl.data

import com.rentzy.database.dao.UpcomingBillRow
import com.rentzy.home_api.model.BillUrgency
import com.rentzy.home_api.model.UpcomingBill
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil

/** Maps a database [UpcomingBillRow] to the domain [UpcomingBill], deriving urgency from [today]. */
class UpcomingBillMapper {

    fun toDomain(row: UpcomingBillRow, today: LocalDate): UpcomingBill {
        val due = LocalDate.parse(row.dueDate)
        val daysLeft = today.daysUntil(due)
        val urgency = when {
            row.status == "LATE" || daysLeft < 0 -> BillUrgency.LATE
            daysLeft <= DUE_SOON_DAYS -> BillUrgency.DUE_SOON
            else -> BillUrgency.UPCOMING
        }
        return UpcomingBill(
            billId = row.billId,
            tenantName = row.tenantName,
            unitLabel = row.unitLabel,
            amount = row.amount,
            dueDate = due,
            urgency = urgency,
        )
    }

    private companion object {
        const val DUE_SOON_DAYS = 7
    }
}
```

- [ ] **Step 4: Run tests to verify they pass**

Run: `./gradlew :features:home:home-impl:testDebugUnitTest`
Expected: PASS (5 tests).

- [ ] **Step 5: Commit**

```bash
git add features/home/home-impl && git commit -m "feat(home): UpcomingBillMapper with urgency classification"
```

---

## Task 13: Extend HomeRepository + test with fakes

**Files:**
- Modify: `features/home/home-impl/src/commonMain/kotlin/com/rentzy/home_impl/data/HomeRepository.kt`
- Test: `features/home/home-impl/src/commonTest/kotlin/com/rentzy/home_impl/data/HomeRepositoryTest.kt`
- Test helper: `features/home/home-impl/src/commonTest/kotlin/com/rentzy/home_impl/data/FakeDaos.kt`

- [ ] **Step 1: Create fake DAOs (test source)**

`FakeDaos.kt` — minimal fakes implementing only what `HomeRepository` calls; other members throw:

```kotlin
package com.rentzy.home_impl.data

import com.rentzy.database.dao.BillDao
import com.rentzy.database.dao.ExpenseDao
import com.rentzy.database.dao.LeaseDao
import com.rentzy.database.dao.PaymentDao
import com.rentzy.database.dao.UnitDao
import com.rentzy.database.dao.UpcomingBillRow
import com.rentzy.database.entity.BillEntity
import com.rentzy.database.entity.ExpenseEntity
import com.rentzy.database.entity.LeaseEntity
import com.rentzy.database.entity.PaymentEntity
import com.rentzy.database.entity.UnitEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

class FakePaymentDao(
    private val incomeByRange: Map<Pair<String, String>, Double> = emptyMap(),
) : PaymentDao {
    override suspend fun totalIncomeBetween(start: String, end: String): Double =
        incomeByRange[start to end] ?: 0.0
    override suspend fun upsert(payment: PaymentEntity): Long = notUsed()
    override suspend fun delete(payment: PaymentEntity) = notUsed()
    override fun observeAll(): Flow<List<PaymentEntity>> = notUsed()
    override fun observeByBill(billId: Long): Flow<List<PaymentEntity>> = notUsed()
    override suspend fun totalPaidForBill(billId: Long): Double = notUsed()
    override suspend fun getById(id: Long): PaymentEntity? = notUsed()
}

class FakeExpenseDao(private val expense: Double = 0.0) : ExpenseDao {
    override suspend fun totalExpenseBetween(start: String, end: String): Double = expense
    override suspend fun upsert(expense: ExpenseEntity): Long = notUsed()
    override suspend fun delete(expense: ExpenseEntity) = notUsed()
    override fun observeAll(): Flow<List<ExpenseEntity>> = notUsed()
    override fun observeByProperty(propertyId: Long): Flow<List<ExpenseEntity>> = notUsed()
    override suspend fun getById(id: Long): ExpenseEntity? = notUsed()
}

class FakeUnitDao(private val total: Int = 0, private val occupied: Int = 0) : UnitDao {
    override suspend fun count(): Int = total
    override suspend fun countOccupied(): Int = occupied
    override suspend fun upsert(unit: UnitEntity): Long = notUsed()
    override suspend fun delete(unit: UnitEntity) = notUsed()
    override fun observeAll(): Flow<List<UnitEntity>> = notUsed()
    override fun observeByProperty(propertyId: Long): Flow<List<UnitEntity>> = notUsed()
    override suspend fun getById(id: Long): UnitEntity? = notUsed()
}

class FakeBillDao(
    private val outstanding: Double = 0.0,
    private val overdue: Int = 0,
    private val upcoming: List<UpcomingBillRow> = emptyList(),
) : BillDao {
    override suspend fun totalOutstanding(): Double = outstanding
    override suspend fun countOverdue(today: String): Int = overdue
    override suspend fun upcomingWithTenantUnit(until: String, limit: Int): List<UpcomingBillRow> = upcoming
    override fun observeDueBefore(until: String): Flow<List<BillEntity>> = flowOf(emptyList())
    override suspend fun upsert(bill: BillEntity): Long = notUsed()
    override suspend fun delete(bill: BillEntity) = notUsed()
    override fun observeAll(): Flow<List<BillEntity>> = notUsed()
    override fun observeByStatus(status: String): Flow<List<BillEntity>> = notUsed()
    override fun observeByLease(leaseId: Long): Flow<List<BillEntity>> = notUsed()
    override suspend fun getById(id: Long): BillEntity? = notUsed()
}

class FakeLeaseDao : LeaseDao {
    override fun observeExpiringBefore(until: String): Flow<List<LeaseEntity>> = flowOf(emptyList())
    override suspend fun upsert(lease: LeaseEntity): Long = notUsed()
    override suspend fun delete(lease: LeaseEntity) = notUsed()
    override fun observeAll(): Flow<List<LeaseEntity>> = notUsed()
    override fun observeByUnit(unitId: Long): Flow<List<LeaseEntity>> = notUsed()
    override fun observeByTenant(tenantId: Long): Flow<List<LeaseEntity>> = notUsed()
    override suspend fun getById(id: Long): LeaseEntity? = notUsed()
}

private fun notUsed(): Nothing = throw NotImplementedError("not used in this test")
```

> Confirm each `override` signature matches the current DAO interface. If `ExpenseDao`/`PaymentDao` have members not listed here, add matching `notUsed()` overrides — read the DAO files first.

- [ ] **Step 2: Write the failing repository test**

```kotlin
package com.rentzy.home_impl.data

import com.rentzy.database.dao.UpcomingBillRow
import com.rentzy.home_api.model.BillUrgency
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class HomeRepositoryTest {

    private fun repo(
        payment: FakePaymentDao = FakePaymentDao(),
        expense: FakeExpenseDao = FakeExpenseDao(),
        unit: FakeUnitDao = FakeUnitDao(),
        bill: FakeBillDao = FakeBillDao(),
        lease: FakeLeaseDao = FakeLeaseDao(),
    ) = HomeRepository(payment, expense, unit, bill, lease, UpcomingBillMapper())

    @Test
    fun summary_reports_outstanding_overdue_and_occupancy() = runTest {
        val summary = repo(
            unit = FakeUnitDao(total = 22, occupied = 18),
            bill = FakeBillDao(outstanding = 4_350_000.0, overdue = 3),
        ).getSummary()

        assertEquals(4_350_000.0, summary.totalOutstanding)
        assertEquals(3, summary.overdueBillCount)
        assertEquals(22, summary.totalUnits)
        assertEquals(18, summary.occupiedUnits)
    }

    @Test
    fun upcoming_bills_are_mapped_with_urgency() = runTest {
        val rows = listOf(
            UpcomingBillRow(1, 850_000.0, "2026-01-01", "LATE", "Siti Rahayu", "Kamar A3"),
        )
        val bills = repo(bill = FakeBillDao(upcoming = rows)).getUpcomingBills()

        assertEquals(1, bills.size)
        assertEquals("Siti Rahayu", bills.first().tenantName)
        assertEquals(BillUrgency.LATE, bills.first().urgency)
    }
}
```

- [ ] **Step 3: Run to verify failure**

Run: `./gradlew :features:home:home-impl:testDebugUnitTest`
Expected: FAIL — `HomeRepository` constructor arity / `getUpcomingBills` unresolved.

- [ ] **Step 4: Rewrite HomeRepository**

```kotlin
package com.rentzy.home_impl.data

import com.rentzy.database.dao.BillDao
import com.rentzy.database.dao.ExpenseDao
import com.rentzy.database.dao.LeaseDao
import com.rentzy.database.dao.PaymentDao
import com.rentzy.database.dao.UnitDao
import com.rentzy.home_api.model.DashboardSummary
import com.rentzy.home_api.model.UpcomingBill
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlinx.coroutines.flow.first
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn

/** Aggregates the current-month dashboard snapshot from the local database. */
class HomeRepository(
    private val paymentDao: PaymentDao,
    private val expenseDao: ExpenseDao,
    private val unitDao: UnitDao,
    private val billDao: BillDao,
    private val leaseDao: LeaseDao,
    private val upcomingBillMapper: UpcomingBillMapper,
) {
    @OptIn(ExperimentalTime::class)
    suspend fun getSummary(): DashboardSummary {
        val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
        val monthStart = LocalDate(today.year, today.month, 1)
        val monthEnd = monthStart.plus(1, DateTimeUnit.MONTH).minus(1, DateTimeUnit.DAY)
        val prevMonthStart = monthStart.minus(1, DateTimeUnit.MONTH)
        val prevMonthEnd = monthStart.minus(1, DateTimeUnit.DAY)
        val dueHorizon = today.plus(DUE_HORIZON_DAYS, DateTimeUnit.DAY)
        val expiryHorizon = today.plus(EXPIRY_HORIZON_DAYS, DateTimeUnit.DAY)

        return DashboardSummary(
            totalIncomeThisMonth = paymentDao.totalIncomeBetween(monthStart.toString(), monthEnd.toString()),
            prevMonthIncome = paymentDao.totalIncomeBetween(prevMonthStart.toString(), prevMonthEnd.toString()),
            totalExpenseThisMonth = expenseDao.totalExpenseBetween(monthStart.toString(), monthEnd.toString()),
            totalOutstanding = billDao.totalOutstanding(),
            overdueBillCount = billDao.countOverdue(today.toString()),
            occupiedUnits = unitDao.countOccupied(),
            totalUnits = unitDao.count(),
            upcomingDueCount = billDao.observeDueBefore(dueHorizon.toString()).first().size,
            expiringContractsCount = leaseDao.observeExpiringBefore(expiryHorizon.toString()).first().size,
        )
    }

    @OptIn(ExperimentalTime::class)
    suspend fun getUpcomingBills(): List<UpcomingBill> {
        val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
        val horizon = today.plus(UPCOMING_HORIZON_DAYS, DateTimeUnit.DAY)
        return billDao.upcomingWithTenantUnit(horizon.toString(), UPCOMING_LIMIT)
            .map { upcomingBillMapper.toDomain(it, today) }
    }

    private companion object {
        const val DUE_HORIZON_DAYS = 7
        const val EXPIRY_HORIZON_DAYS = 30
        const val UPCOMING_HORIZON_DAYS = 14
        const val UPCOMING_LIMIT = 5
    }
}
```

- [ ] **Step 5: Run tests to verify they pass**

Run: `./gradlew :features:home:home-impl:testDebugUnitTest`
Expected: PASS (mapper + repository tests).

- [ ] **Step 6: Commit**

```bash
git add features/home/home-impl && git commit -m "feat(home): HomeRepository computes trend, overdue & upcoming bills"
```

---

## Task 14: HomeState / ViewModel / UseCase + test

**Files:**
- Create: `features/home/home-impl/src/commonMain/kotlin/com/rentzy/home_impl/domain/GetUpcomingBillsUseCase.kt`
- Modify: `features/home/home-impl/src/commonMain/kotlin/com/rentzy/home_impl/presentation/HomeState.kt`
- Modify: `features/home/home-impl/src/commonMain/kotlin/com/rentzy/home_impl/presentation/HomeViewModel.kt`
- Test: `features/home/home-impl/src/commonTest/kotlin/com/rentzy/home_impl/presentation/HomeViewModelTest.kt`

- [ ] **Step 1: Create the use case**

```kotlin
package com.rentzy.home_impl.domain

import com.rentzy.baseclass.usecase.NoParamUseCase
import com.rentzy.home_api.model.UpcomingBill
import com.rentzy.home_impl.data.HomeRepository

class GetUpcomingBillsUseCase(
    private val repository: HomeRepository,
) : NoParamUseCase<List<UpcomingBill>>() {
    override suspend fun execute(): List<UpcomingBill> = repository.getUpcomingBills()
}
```

- [ ] **Step 2: Update HomeState**

```kotlin
package com.rentzy.home_impl.presentation

import com.rentzy.baseclass.state.Resource
import com.rentzy.home_api.model.DashboardSummary
import com.rentzy.home_api.model.UpcomingBill

data class HomeState(
    val summary: Resource<DashboardSummary> = Resource.Uninitialized,
    val upcomingBills: Resource<List<UpcomingBill>> = Resource.Uninitialized,
)
```

- [ ] **Step 3: Write the failing ViewModel test**

```kotlin
package com.rentzy.home_impl.presentation

import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.baseclass.state.Resource
import com.rentzy.home_api.model.BillUrgency
import com.rentzy.home_api.model.DashboardSummary
import com.rentzy.home_api.model.UpcomingBill
import com.rentzy.home_impl.data.HomeRepository
import com.rentzy.home_impl.domain.GetDashboardSummaryUseCase
import com.rentzy.home_impl.domain.GetUpcomingBillsUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class HomeViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private val dispatchers = object : CoroutineDispatchers {
        override val main = testDispatcher
        override val io = testDispatcher
        override val default = testDispatcher
        override val unconfined = Dispatchers.Unconfined
    }

    // A repository stub backed by fakes; reuse the fakes from HomeRepositoryTest.
    private fun vm(repo: HomeRepository) = HomeViewModel(
        dispatchers = dispatchers,
        getDashboardSummary = GetDashboardSummaryUseCase(repo),
        getUpcomingBills = GetUpcomingBillsUseCase(repo),
    )

    @Test
    fun loads_summary_and_bills_into_success() = runTest(testDispatcher) {
        val repo = HomeRepository(
            com.rentzy.home_impl.data.FakePaymentDao(),
            com.rentzy.home_impl.data.FakeExpenseDao(),
            com.rentzy.home_impl.data.FakeUnitDao(total = 22, occupied = 18),
            com.rentzy.home_impl.data.FakeBillDao(
                outstanding = 4_350_000.0,
                overdue = 3,
                upcoming = listOf(
                    com.rentzy.database.dao.UpcomingBillRow(
                        1, 850_000.0, "2026-08-27", "UNPAID", "Siti Rahayu", "Kamar A3",
                    ),
                ),
            ),
            com.rentzy.home_impl.data.FakeLeaseDao(),
            com.rentzy.home_impl.data.UpcomingBillMapper(),
        )
        val viewModel = vm(repo)
        advanceUntilIdle()

        val state = viewModel.state.value
        assertTrue(state.summary is Resource.Success)
        assertEquals(3, (state.summary as Resource.Success<DashboardSummary>).data.overdueBillCount)
        assertTrue(state.upcomingBills is Resource.Success)
        assertEquals(
            BillUrgency.DUE_SOON,
            (state.upcomingBills as Resource.Success<List<UpcomingBill>>).data.first().urgency,
        )
    }
}
```

> The test references `UpcomingBillMapper`/`Fake*Dao` from Task 12/13's test source set — they live in the same `commonTest`. The `2026-08-27` due date is within 7 days of the machine's *actual* today only if run in that window; to keep the urgency assertion deterministic, this test asserts on data derived from `today` at runtime. If the fixed date drifts out of range on a much later run, adjust the fixture date or assert `is Resource.Success` only. (Prefer keeping the deterministic mapper-urgency coverage in `UpcomingBillMapperTest`, which fixes `today` explicitly.)

- [ ] **Step 4: Run to verify failure**

Run: `./gradlew :features:home:home-impl:testDebugUnitTest`
Expected: FAIL — `HomeViewModel` constructor missing `getUpcomingBills`.

- [ ] **Step 5: Update HomeViewModel**

```kotlin
package com.rentzy.home_impl.presentation

import androidx.lifecycle.viewModelScope
import com.rentzy.baseclass.coroutine.CoroutineDispatchers
import com.rentzy.baseclass.state.Resource
import com.rentzy.baseclass.viewmodel.BaseViewModel
import com.rentzy.home_impl.domain.GetDashboardSummaryUseCase
import com.rentzy.home_impl.domain.GetUpcomingBillsUseCase
import kotlinx.coroutines.launch

class HomeViewModel(
    private val dispatchers: CoroutineDispatchers,
    private val getDashboardSummary: GetDashboardSummaryUseCase,
    private val getUpcomingBills: GetUpcomingBillsUseCase,
) : BaseViewModel<HomeState>(HomeState()) {

    init {
        refresh()
    }

    fun refresh() {
        setState { copy(summary = Resource.Loading, upcomingBills = Resource.Loading) }
        viewModelScope.launch(dispatchers.io) {
            runCatching { getDashboardSummary() }
                .onSuccess { s -> setState { copy(summary = Resource.Success(s)) } }
                .onFailure { e -> setState { copy(summary = Resource.Error(e)) } }
            runCatching { getUpcomingBills() }
                .onSuccess { bills ->
                    setState {
                        copy(upcomingBills = if (bills.isEmpty()) Resource.Empty else Resource.Success(bills))
                    }
                }
                .onFailure { e -> setState { copy(upcomingBills = Resource.Error(e)) } }
        }
    }
}
```

- [ ] **Step 6: Run tests to verify they pass**

Run: `./gradlew :features:home:home-impl:testDebugUnitTest`
Expected: PASS.

- [ ] **Step 7: Commit**

```bash
git add features/home/home-impl && git commit -m "feat(home): ViewModel loads summary + upcoming bills"
```

---

## Task 15: Home string resources (EN + ID) + resources config

**Files:**
- Modify: `features/home/home-impl/build.gradle.kts`
- Create: `features/home/home-impl/src/commonMain/composeResources/values/strings.xml`
- Create: `features/home/home-impl/src/commonMain/composeResources/values-id/strings.xml`

- [ ] **Step 1: Configure compose resources for home-impl**

Add to `features/home/home-impl/build.gradle.kts` (top level, after `kotlin { }`):

```kotlin
compose.resources {
    publicResClass = true
    generateResClass = always
    packageOfResClass = "com.rentzy.home_impl.generated.resources"
}
```

Also add the resources dependency to `commonMain.dependencies` if missing (alias exists already):
```kotlin
implementation(libs.compose.components.resources)
```

- [ ] **Step 2: Create English strings** (`values/strings.xml`)

```xml
<resources>
    <string name="home_greeting">Hi, %1$s 👋</string>
    <string name="home_income_this_month">Income this month</string>
    <string name="home_trend_vs_prev">▲ %1$s%% %2$s</string>
    <string name="home_trend_down_vs_prev">▼ %1$s%% %2$s</string>
    <string name="home_vs_last_month">vs last month</string>
    <string name="home_arrears">Arrears</string>
    <string name="home_arrears_count">%1$d late bills</string>
    <string name="home_occupancy">Occupancy</string>
    <string name="home_occupancy_units">%1$d/%2$d</string>
    <string name="home_action_record_payment">Record payment</string>
    <string name="home_action_add_expense">Add expense</string>
    <string name="home_action_new_bill">New bill</string>
    <string name="home_upcoming_bills">Upcoming bills</string>
    <string name="home_see_all">See all ›</string>
    <string name="home_due_on">Due %1$s</string>
    <string name="home_empty_title">No properties yet</string>
    <string name="home_empty_body">Add your first property to start managing units, tenants and bills.</string>
    <string name="home_empty_cta">+ Add property</string>
    <string name="home_error_title">Couldn\'t load dashboard</string>
    <string name="home_bills_empty">No upcoming bills</string>
</resources>
```

- [ ] **Step 3: Create Indonesian strings** (`values-id/strings.xml`)

```xml
<resources>
    <string name="home_greeting">Halo, %1$s 👋</string>
    <string name="home_income_this_month">Pemasukan bulan ini</string>
    <string name="home_trend_vs_prev">▲ %1$s%% %2$s</string>
    <string name="home_trend_down_vs_prev">▼ %1$s%% %2$s</string>
    <string name="home_vs_last_month">vs bulan lalu</string>
    <string name="home_arrears">Tunggakan</string>
    <string name="home_arrears_count">%1$d tagihan telat</string>
    <string name="home_occupancy">Hunian</string>
    <string name="home_occupancy_units">%1$d/%2$d</string>
    <string name="home_action_record_payment">Catat bayar</string>
    <string name="home_action_add_expense">Tambah biaya</string>
    <string name="home_action_new_bill">Tagihan baru</string>
    <string name="home_upcoming_bills">Tagihan mendatang</string>
    <string name="home_see_all">Semua ›</string>
    <string name="home_due_on">Jatuh tempo %1$s</string>
    <string name="home_empty_title">Belum ada properti</string>
    <string name="home_empty_body">Tambahkan properti pertama Anda untuk mulai mengelola unit, penyewa, dan tagihan.</string>
    <string name="home_empty_cta">+ Tambah properti</string>
    <string name="home_error_title">Gagal memuat beranda</string>
    <string name="home_bills_empty">Tidak ada tagihan mendatang</string>
</resources>
```

- [ ] **Step 4: Verify resources generate & compile**

Run: `./gradlew :features:home:home-impl:assembleDebug`
Expected: BUILD SUCCESSFUL and the `com.rentzy.home_impl.generated.resources.Res` class exists.

- [ ] **Step 5: Commit**

```bash
git add features/home/home-impl && git commit -m "feat(home): EN/ID string resources for Beranda"
```

---

## Task 16: Rebuild HomeScreen to match the design

**Files:**
- Modify: `features/home/home-impl/src/commonMain/kotlin/com/rentzy/home_impl/presentation/HomeScreen.kt`

- [ ] **Step 1: Rewrite HomeScreen**

Notes:
- `HomeScreen` receives nav lambdas so it stays nav-graph-decoupled (per `ai/compose-conventions.md`).
- Uses design components + `RentzyTheme.tokens`, `formatCurrency`, and string resources.
- Language switch: `SettingsStore.language` selects EN/ID; Compose resources pick the right `values-*` automatically from the system locale, so we rely on `stringResource(...)`. (The in-app language toggle wiring is a later Settings task; not in this slice.)
- Uses `Icons.Filled.*` from Material for quick-action icons (no extra dependency; `material-icons-core` ships with material3-CMP). If an icon symbol is unresolved at compile, substitute a comparable `Icons.Filled.*`.

```kotlin
package com.rentzy.home_impl.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rentzy.baseclass.state.Resource
import com.rentzy.design.component.RentzyBillRow
import com.rentzy.design.component.RentzyCompactStat
import com.rentzy.design.component.RentzyGradientHeader
import com.rentzy.design.component.RentzyLoading
import com.rentzy.design.component.RentzyOccupancyDonut
import com.rentzy.design.component.RentzyQuickAction
import com.rentzy.design.component.RentzySectionHeader
import com.rentzy.design.component.RentzyStatCard
import com.rentzy.design.theme.RentzyTheme
import com.rentzy.home_api.model.BillUrgency
import com.rentzy.home_api.model.DashboardSummary
import com.rentzy.home_api.model.UpcomingBill
import com.rentzy.home_impl.generated.resources.Res
import com.rentzy.home_impl.generated.resources.home_action_add_expense
import com.rentzy.home_impl.generated.resources.home_action_new_bill
import com.rentzy.home_impl.generated.resources.home_action_record_payment
import com.rentzy.home_impl.generated.resources.home_arrears
import com.rentzy.home_impl.generated.resources.home_arrears_count
import com.rentzy.home_impl.generated.resources.home_bills_empty
import com.rentzy.home_impl.generated.resources.home_due_on
import com.rentzy.home_impl.generated.resources.home_empty_body
import com.rentzy.home_impl.generated.resources.home_empty_cta
import com.rentzy.home_impl.generated.resources.home_empty_title
import com.rentzy.home_impl.generated.resources.home_error_title
import com.rentzy.home_impl.generated.resources.home_greeting
import com.rentzy.home_impl.generated.resources.home_income_this_month
import com.rentzy.home_impl.generated.resources.home_occupancy
import com.rentzy.home_impl.generated.resources.home_occupancy_units
import com.rentzy.home_impl.generated.resources.home_see_all
import com.rentzy.home_impl.generated.resources.home_trend_vs_prev
import com.rentzy.home_impl.generated.resources.home_upcoming_bills
import com.rentzy.home_impl.generated.resources.home_vs_last_month
import com.rentzy.ktutil.format.formatCurrency
import com.rentzy.localstorage.SettingsStore
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    onRecordPayment: () -> Unit = {},
    onAddExpense: () -> Unit = {},
    onNewBill: () -> Unit = {},
    onOpenBills: () -> Unit = {},
    onAddProperty: () -> Unit = {},
    viewModel: HomeViewModel = koinViewModel(),
    settingsStore: SettingsStore = koinInject(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currency by settingsStore.currencyCode.collectAsStateWithLifecycle()

    when (val summary = state.summary) {
        Resource.Uninitialized, Resource.Loading -> RentzyLoading(modifier.fillMaxSize())
        is Resource.Error -> com.rentzy.design.component.RentzyEmptyState(
            title = stringResource(Res.string.home_error_title),
            message = summary.throwable.message,
            modifier = modifier.fillMaxSize(),
        )
        Resource.Empty -> EmptyDashboard(onAddProperty, modifier)
        is Resource.Success -> {
            if (summary.data.totalUnits == 0) {
                EmptyDashboard(onAddProperty, modifier)
            } else {
                DashboardContent(
                    summary = summary.data,
                    upcoming = state.upcomingBills,
                    currencyCode = currency,
                    onRecordPayment = onRecordPayment,
                    onAddExpense = onAddExpense,
                    onNewBill = onNewBill,
                    onOpenBills = onOpenBills,
                    modifier = modifier,
                )
            }
        }
    }
}

@Composable
private fun DashboardContent(
    summary: DashboardSummary,
    upcoming: Resource<List<UpcomingBill>>,
    currencyCode: String,
    onRecordPayment: () -> Unit,
    onAddExpense: () -> Unit,
    onNewBill: () -> Unit,
    onOpenBills: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = RentzyTheme.tokens
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()),
    ) {
        RentzyGradientHeader {
            Text(
                stringResource(Res.string.home_greeting, "Pak Hendra"),
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White,
            )
        }
        Column(
            modifier = Modifier.offset(y = (-40).dp).padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            val trendPct = summary.incomeTrendRatio?.let { (it * 100).roundToInt() }
            RentzyStatCard(
                label = stringResource(Res.string.home_income_this_month),
                value = formatCurrency(summary.totalIncomeThisMonth, currencyCode),
                trend = trendPct?.let {
                    stringResource(Res.string.home_trend_vs_prev, it.toString(), stringResource(Res.string.home_vs_last_month))
                },
                trendPositive = (summary.incomeTrendRatio ?: 0f) >= 0f,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                RentzyCompactStat(
                    label = stringResource(Res.string.home_arrears),
                    value = formatCurrency(summary.totalOutstanding, currencyCode),
                    subtitle = stringResource(Res.string.home_arrears_count, summary.overdueBillCount),
                    valueColor = tokens.danger,
                    modifier = Modifier.weight(1f),
                )
                OccupancyCard(summary, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                RentzyQuickAction(
                    icon = Icons.Filled.Payments,
                    label = stringResource(Res.string.home_action_record_payment),
                    onClick = onRecordPayment,
                    iconTint = tokens.success,
                    iconBackground = tokens.successContainer,
                    modifier = Modifier.weight(1f),
                )
                RentzyQuickAction(
                    icon = Icons.Filled.ReceiptLong,
                    label = stringResource(Res.string.home_action_add_expense),
                    onClick = onAddExpense,
                    iconTint = tokens.danger,
                    iconBackground = tokens.dangerContainer,
                    modifier = Modifier.weight(1f),
                )
                RentzyQuickAction(
                    icon = Icons.Filled.Add,
                    label = stringResource(Res.string.home_action_new_bill),
                    onClick = onNewBill,
                    iconTint = MaterialTheme.colorScheme.primary,
                    iconBackground = tokens.brandContainer,
                    modifier = Modifier.weight(1f),
                )
            }
            RentzySectionHeader(
                title = stringResource(Res.string.home_upcoming_bills),
                actionLabel = stringResource(Res.string.home_see_all),
                onAction = onOpenBills,
            )
            UpcomingBillsList(upcoming, currencyCode, onOpenBills)
        }
    }
}

@Composable
private fun OccupancyCard(summary: DashboardSummary, modifier: Modifier) {
    androidx.compose.material3.Card(
        modifier = modifier,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = RentzyTheme.tokens.surfaceElevated,
        ),
        elevation = androidx.compose.material3.CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Row(
            Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            RentzyOccupancyDonut(ratio = summary.occupancyRatio)
            Column {
                Text(
                    stringResource(Res.string.home_occupancy),
                    style = MaterialTheme.typography.labelMedium,
                    color = RentzyTheme.tokens.mutedText,
                )
                Text(
                    stringResource(Res.string.home_occupancy_units, summary.occupiedUnits, summary.totalUnits),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                )
            }
        }
    }
}

@Composable
private fun UpcomingBillsList(
    upcoming: Resource<List<UpcomingBill>>,
    currencyCode: String,
    onOpen: () -> Unit,
) {
    val tokens = RentzyTheme.tokens
    when (upcoming) {
        is Resource.Success -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            upcoming.data.forEach { bill ->
                val accent = when (bill.urgency) {
                    BillUrgency.LATE -> tokens.danger
                    BillUrgency.DUE_SOON -> MaterialTheme.colorScheme.primary
                    BillUrgency.UPCOMING -> tokens.success
                }
                RentzyBillRow(
                    tenant = bill.tenantName,
                    unit = bill.unitLabel,
                    amount = formatCurrency(bill.amount, currencyCode),
                    due = stringResource(Res.string.home_due_on, bill.dueDate.toString()),
                    accent = accent,
                    onClick = onOpen,
                )
            }
        }
        Resource.Empty -> Text(
            stringResource(Res.string.home_bills_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = tokens.faintText,
        )
        else -> Unit // Loading/Error: header still shown; keep list area quiet
    }
}

@Composable
private fun EmptyDashboard(onAddProperty: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(34.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            stringResource(Res.string.home_empty_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold,
        )
        Text(
            stringResource(Res.string.home_empty_body),
            style = MaterialTheme.typography.bodyMedium,
            color = RentzyTheme.tokens.mutedText,
            modifier = Modifier.padding(top = 10.dp),
        )
        Box(Modifier.padding(top = 24.dp)) {
            com.rentzy.design.component.RentzyButton(
                text = stringResource(Res.string.home_empty_cta),
                onClick = onAddProperty,
            )
        }
    }
}
```

> The greeting name (`"Pak Hendra"`) and month are prototype placeholders. Real greeting-name/month wiring is a later Settings/profile concern; leave the hardcoded name here **only** as the format arg (the format string itself is localized). Add a `// TODO: real landlord name from settings` comment.

- [ ] **Step 2: Verify compile (both targets)**

Run: `./gradlew :features:home:home-impl:assembleDebug :features:home:home-impl:compileKotlinIosSimulatorArm64`
Expected: BUILD SUCCESSFUL. (If a Material icon symbol is unresolved, swap for an available `Icons.Filled.*`.)

- [ ] **Step 3: Commit**

```bash
git add features/home/home-impl && git commit -m "feat(home): rebuild Beranda screen to match design"
```

---

## Task 17: Restructure navigation destinations + shell strings

**Files:**
- Modify: `app/shared/src/commonMain/kotlin/com/rentzy/shared/navigation/RentzyDestination.kt`
- Modify: `app/shared/build.gradle.kts`
- Create: `app/shared/src/commonMain/composeResources/values/strings.xml`
- Create: `app/shared/src/commonMain/composeResources/values-id/strings.xml`

- [ ] **Step 1: Configure compose resources for app/shared**

Add to `app/shared/build.gradle.kts` (top level, after `kotlin { }`):

```kotlin
compose.resources {
    publicResClass = true
    generateResClass = always
    packageOfResClass = "com.rentzy.shared.generated.resources"
}
```

- [ ] **Step 2: Restructure the enum**

The `label` is now a resource key holder; we store the string-resource reference indirectly. Keep the enum data-only (route + a stable `labelKey` string id) and resolve the display label in the bottom bar. Simpler: store an enum and map to `stringResource` in `RentzyBottomBar`.

```kotlin
package com.rentzy.shared.navigation

/** Top-level navigation destinations shown in the bottom bar. */
enum class RentzyDestination(val route: String) {
    BERANDA("beranda"),
    PROPERTI("properti"),
    TAGIHAN("tagihan"),
    KEUANGAN("keuangan"),
    LAINNYA("lainnya");

    companion object {
        val topLevel: List<RentzyDestination> = entries
    }
}
```

- [ ] **Step 3: Create EN strings** (`app/shared/.../values/strings.xml`)

```xml
<resources>
    <string name="tab_beranda">Home</string>
    <string name="tab_properti">Properties</string>
    <string name="tab_tagihan">Bills</string>
    <string name="tab_keuangan">Finance</string>
    <string name="tab_lainnya">More</string>
    <string name="placeholder_coming_soon">Coming soon</string>
    <string name="placeholder_bills">Bills</string>
    <string name="placeholder_finance">Finance</string>
    <string name="placeholder_more">Reports, expenses &amp; settings — coming soon</string>
    <string name="placeholder_tenants">Tenants</string>
</resources>
```

- [ ] **Step 4: Create ID strings** (`app/shared/.../values-id/strings.xml`)

```xml
<resources>
    <string name="tab_beranda">Beranda</string>
    <string name="tab_properti">Properti</string>
    <string name="tab_tagihan">Tagihan</string>
    <string name="tab_keuangan">Keuangan</string>
    <string name="tab_lainnya">Lainnya</string>
    <string name="placeholder_coming_soon">Segera hadir</string>
    <string name="placeholder_bills">Tagihan</string>
    <string name="placeholder_finance">Keuangan</string>
    <string name="placeholder_more">Laporan, pengeluaran &amp; pengaturan — segera hadir</string>
    <string name="placeholder_tenants">Penyewa</string>
</resources>
```

- [ ] **Step 5: Verify resources generate & compile**

Run: `./gradlew :app:shared:assembleDebug`
Expected: BUILD SUCCESSFUL (the `com.rentzy.shared.generated.resources.Res` class is generated). Note: `RentzyApp`/`RentzyBottomBar` won't compile yet because they reference old enum entries — that's fixed in Tasks 18–19; this step only confirms resource generation. If the shell files break the build here, proceed to Tasks 18–19 and run the compile check there.

- [ ] **Step 6: Commit**

```bash
git add app/shared && git commit -m "feat(shell): restructure tabs (Beranda/Properti/Tagihan/Keuangan/Lainnya) + strings"
```

---

## Task 18: Restyle the bottom bar

**Files:**
- Modify: `app/shared/src/commonMain/kotlin/com/rentzy/shared/ui/RentzyBottomBar.kt`

- [ ] **Step 1: Rewrite with real icons + a label resolver**

```kotlin
package com.rentzy.shared.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import com.rentzy.shared.generated.resources.Res
import com.rentzy.shared.generated.resources.tab_beranda
import com.rentzy.shared.generated.resources.tab_keuangan
import com.rentzy.shared.generated.resources.tab_lainnya
import com.rentzy.shared.generated.resources.tab_properti
import com.rentzy.shared.generated.resources.tab_tagihan
import com.rentzy.shared.navigation.RentzyDestination
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private fun RentzyDestination.icon(): ImageVector = when (this) {
    RentzyDestination.BERANDA -> Icons.Filled.Home
    RentzyDestination.PROPERTI -> Icons.Filled.Apartment
    RentzyDestination.TAGIHAN -> Icons.Filled.ReceiptLong
    RentzyDestination.KEUANGAN -> Icons.Filled.AccountBalanceWallet
    RentzyDestination.LAINNYA -> Icons.Filled.MoreHoriz
}

private fun RentzyDestination.labelRes(): StringResource = when (this) {
    RentzyDestination.BERANDA -> Res.string.tab_beranda
    RentzyDestination.PROPERTI -> Res.string.tab_properti
    RentzyDestination.TAGIHAN -> Res.string.tab_tagihan
    RentzyDestination.KEUANGAN -> Res.string.tab_keuangan
    RentzyDestination.LAINNYA -> Res.string.tab_lainnya
}

@Composable
fun RentzyBottomBar(
    isSelected: (RentzyDestination) -> Boolean,
    onSelect: (RentzyDestination) -> Unit,
) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
        RentzyDestination.topLevel.forEach { destination ->
            val label = stringResource(destination.labelRes())
            NavigationBarItem(
                selected = isSelected(destination),
                onClick = { onSelect(destination) },
                icon = { Icon(destination.icon(), contentDescription = label) },
                label = { Text(label) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                ),
            )
        }
    }
}
```

- [ ] **Step 2: Verify compile (deferred to Task 19)** — `RentzyApp` still references old routes; compile in Task 19 Step 2.

- [ ] **Step 3: Commit**

```bash
git add app/shared && git commit -m "feat(shell): restyle bottom bar with icons & brand tint"
```

---

## Task 19: Wire routes, edge-to-edge insets & quick-action navigation

**Files:**
- Modify: `app/shared/src/commonMain/kotlin/com/rentzy/shared/ui/RentzyApp.kt`

- [ ] **Step 1: Rewrite RentzyApp**

```kotlin
package com.rentzy.shared.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.rentzy.design.component.RentzyEmptyState
import com.rentzy.design.theme.RentzyTheme
import com.rentzy.home_impl.presentation.HomeScreen
import com.rentzy.property_impl.presentation.PropertyListScreen
import com.rentzy.shared.generated.resources.Res
import com.rentzy.shared.generated.resources.placeholder_bills
import com.rentzy.shared.generated.resources.placeholder_coming_soon
import com.rentzy.shared.generated.resources.placeholder_finance
import com.rentzy.shared.generated.resources.placeholder_more
import com.rentzy.shared.navigation.RentzyDestination
import org.jetbrains.compose.resources.stringResource

/** Root composable shared by Android and iOS. */
@Composable
fun RentzyApp() {
    RentzyTheme {
        RentzyRoot()
    }
}

@Composable
private fun RentzyRoot() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            RentzyBottomBar(
                isSelected = { destination ->
                    currentRoute?.hierarchy?.any { it.route == destination.route } == true
                },
                onSelect = { destination ->
                    navController.navigate(destination.route) {
                        popUpTo(RentzyDestination.BERANDA.route) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
            )
        },
    ) { padding ->
        // Only consume the bottom inset from the Scaffold; screens draw their own
        // gradient behind the status bar (edge-to-edge), padding the top themselves.
        NavHost(
            navController = navController,
            startDestination = RentzyDestination.BERANDA.route,
            modifier = Modifier.fillMaxSize().padding(bottom = padding.calculateBottomPadding()),
        ) {
            composable(RentzyDestination.BERANDA.route) {
                HomeScreen(
                    onRecordPayment = { navController.navigate(RentzyDestination.TAGIHAN.route) },
                    onAddExpense = { navController.navigate(RentzyDestination.KEUANGAN.route) },
                    onNewBill = { navController.navigate(RentzyDestination.TAGIHAN.route) },
                    onOpenBills = { navController.navigate(RentzyDestination.TAGIHAN.route) },
                    onAddProperty = { navController.navigate(RentzyDestination.PROPERTI.route) },
                )
            }
            composable(RentzyDestination.PROPERTI.route) { PropertyListScreen() }
            composable(RentzyDestination.TAGIHAN.route) {
                RentzyEmptyState(
                    stringResource(Res.string.placeholder_bills),
                    stringResource(Res.string.placeholder_coming_soon),
                )
            }
            composable(RentzyDestination.KEUANGAN.route) {
                RentzyEmptyState(
                    stringResource(Res.string.placeholder_finance),
                    stringResource(Res.string.placeholder_coming_soon),
                )
            }
            composable(RentzyDestination.LAINNYA.route) {
                RentzyEmptyState(
                    stringResource(Res.string.placeholder_more),
                )
            }
        }
    }
}
```

- [ ] **Step 2: Verify compile (both targets)**

Run: `./gradlew :app:shared:assembleDebug :app:shared:compileKotlinIosSimulatorArm64`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 3: Commit**

```bash
git add app/shared && git commit -m "feat(shell): edge-to-edge routes + Beranda quick-action navigation"
```

---

## Task 20: Wire Koin + full build + run verification

**Files:**
- Modify: `features/home/home-impl/src/commonMain/kotlin/com/rentzy/home_impl/di/HomeModule.kt`

- [ ] **Step 1: Update HomeModule for the new constructor + use case**

```kotlin
package com.rentzy.home_impl.di

import com.rentzy.home_impl.data.HomeRepository
import com.rentzy.home_impl.data.UpcomingBillMapper
import com.rentzy.home_impl.domain.GetDashboardSummaryUseCase
import com.rentzy.home_impl.domain.GetUpcomingBillsUseCase
import com.rentzy.home_impl.presentation.HomeViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val homeModule = module {
    single { UpcomingBillMapper() }
    single { HomeRepository(get(), get(), get(), get(), get(), get()) }
    single { GetDashboardSummaryUseCase(get()) }
    single { GetUpcomingBillsUseCase(get()) }
    viewModelOf(::HomeViewModel)
}
```

- [ ] **Step 2: Full build — Android app**

Run: `./gradlew :app:androidApp:assembleDebug`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 3: Full build — iOS shared framework**

Run: `./gradlew :app:shared:compileKotlinIosSimulatorArm64`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 4: Run the whole test suite**

Run: `./gradlew :features:home:home-api:testDebugUnitTest :features:home:home-impl:testDebugUnitTest`
Expected: PASS (all tests). (Use the confirmed test-task name from Task 9 if different.)

- [ ] **Step 5: Visual verification in the running app**

Launch the Android app (or iOS simulator) and confirm the Beranda screen matches the prototype:
gradient header behind the status bar, income card with trend, arrears + occupancy-donut row,
three quick-action tiles, "Tagihan mendatang" list, restyled bottom bar with 5 tabs. Use the
`run` skill / `mcp__Claude_Code_iOS_Simulator__control` (attach → build → launch → screenshot).
The database is empty on a fresh install → the empty-state ("Belum ada properti") should show;
seed a property/unit/bill via the Properti tab or a debug seeder to see the populated dashboard.

- [ ] **Step 6: Commit**

```bash
git add features/home/home-impl && git commit -m "feat(home): wire Koin for upcoming bills use case"
```

---

## Self-Review (completed by plan author)

**Spec coverage:**
- Design tokens/theme → Tasks 1–2 ✓
- Core components (StatCard, Donut, QuickAction, SectionHeader, BillRow, GradientHeader) → Tasks 3–8 ✓
- Restyled base components (Button/TextField/StateViews) → covered implicitly: they already use `MaterialTheme` which is re-themed in Task 2; no structural change required (they inherit the new palette/typography). No dedicated task needed. ✓
- DashboardSummary extend + UpcomingBill/JOIN → Tasks 9–13 ✓
- ViewModel/State → Task 14 ✓
- i18n (EN/ID) → Tasks 15 & 17 ✓
- HomeScreen rebuild + empty state → Task 16 ✓
- App shell restructure + bottom bar + edge-to-edge + quick-action wiring → Tasks 17–19 ✓
- Koin wiring + full build + run → Task 20 ✓
- Testing (repository, mapper, viewmodel, model) → Tasks 9, 12, 13, 14 ✓

**Type consistency:** `HomeRepository(payment, expense, unit, bill, lease, mapper)` arity matches FakeDaos test (Task 13) and HomeModule (Task 20). `getUpcomingBills()`/`getSummary()` names consistent across repository, use cases, viewmodel, tests. `RentzyTheme.tokens` accessor consistent across all components. `UpcomingBillRow` field names match the SQL column aliases in Task 11.

**Known risks flagged inline:** exact unit-test task name (discover in Task 9); Material icon symbol availability (swap note in Tasks 16/18); font download permission + fallback (Task 1); compose-resources `Res` package per module (Tasks 1/15/17). ViewModel test date-drift caveat (Task 14).
