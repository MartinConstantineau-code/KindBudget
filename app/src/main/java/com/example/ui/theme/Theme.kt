package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.CalmPalette

@Immutable
data class KindBudgetExtendedColors(
    val sparkGold: Color,
    val sparkGoldContainer: Color,
    val onSparkGoldContainer: Color,
    val gentleAlert: Color,
    val gentleAlertContainer: Color,
    val onGentleAlertContainer: Color,
    val shieldLavender: Color,
    val shieldLavenderContainer: Color,
    val onShieldLavenderContainer: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val onHero: Color,
    val heroButtonBg: Color,
    val heroButtonText: Color,
    val lowStimEnabled: Boolean,
    val isDark: Boolean,
    val hapticsEnabled: Boolean = true
)

val LocalKindBudgetColors = staticCompositionLocalOf {
    KindBudgetExtendedColors(
        sparkGold = HoneyDark,
        sparkGoldContainer = HoneySoft,
        onSparkGoldContainer = HoneyDark,
        gentleAlert = TerracottaDark,
        gentleAlertContainer = TerracottaSoft,
        onGentleAlertContainer = TerracottaDark,
        shieldLavender = LavenderCalm,
        shieldLavenderContainer = LavenderSoft,
        onShieldLavenderContainer = InkPrimary,
        heroStart = SageDeep,
        heroEnd = SageMedium,
        onHero = Color.White,
        heroButtonBg = Color.White,
        heroButtonText = SageDeep,
        lowStimEnabled = false,
        isDark = false,
        hapticsEnabled = true
    )
}

private val SageLightColorScheme = lightColorScheme(
    primary = SageDeep,
    onPrimary = Color.White,
    primaryContainer = SageSoft,
    onPrimaryContainer = SageDeep,
    secondary = TerracottaWarm,
    onSecondary = Color.White,
    secondaryContainer = SageSoft,
    onSecondaryContainer = SageDeep,
    tertiary = HoneyAmber,
    onTertiary = Color.White,
    tertiaryContainer = HoneySoft,
    onTertiaryContainer = HoneyDark,
    background = CreamCanvas,
    onBackground = InkPrimary,
    surface = CreamCard,
    onSurface = InkPrimary,
    surfaceVariant = CreamSurface,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = CreamCard,
    surfaceContainerLow = CreamCanvas,
    surfaceContainer = CreamSurface,
    surfaceContainerHigh = CreamSurfaceHigh,
    outline = InkOutline,
    outlineVariant = InkOutlineSubtle,
    error = TerracottaWarm,
    onError = Color.White,
    errorContainer = TerracottaSoft,
    onErrorContainer = TerracottaDark
)

private val SandLightColorScheme = lightColorScheme(
    primary = SandDeep,
    onPrimary = Color.White,
    primaryContainer = SandSoft,
    onPrimaryContainer = SandDeep,
    secondary = SageDeep,
    onSecondary = Color.White,
    secondaryContainer = SandSoft,
    onSecondaryContainer = SandDeep,
    tertiary = HoneyAmber,
    onTertiary = Color.White,
    tertiaryContainer = HoneySoft,
    onTertiaryContainer = HoneyDark,
    background = SandCanvas,
    onBackground = SandInkPrimary,
    surface = CreamCard,
    onSurface = SandInkPrimary,
    surfaceVariant = SandSurface,
    onSurfaceVariant = SandInkSecondary,
    surfaceContainerLowest = CreamCard,
    surfaceContainerLow = SandCanvas,
    surfaceContainer = SandSurface,
    surfaceContainerHigh = SandSurfaceHigh,
    outline = Color(0xFF887C70),
    outlineVariant = Color(0xFFEBE0D4),
    error = TerracottaWarm,
    onError = Color.White,
    errorContainer = TerracottaSoft,
    onErrorContainer = TerracottaDark
)

private val MistLightColorScheme = lightColorScheme(
    primary = MistDeep,
    onPrimary = Color.White,
    primaryContainer = MistSoft,
    onPrimaryContainer = MistDeep,
    secondary = LavenderCalm,
    onSecondary = Color.White,
    secondaryContainer = MistSoft,
    onSecondaryContainer = MistDeep,
    tertiary = HoneyAmber,
    onTertiary = Color.White,
    tertiaryContainer = HoneySoft,
    onTertiaryContainer = HoneyDark,
    background = MistCanvas,
    onBackground = MistInkPrimary,
    surface = CreamCard,
    onSurface = MistInkPrimary,
    surfaceVariant = MistSurface,
    onSurfaceVariant = MistInkSecondary,
    surfaceContainerLowest = CreamCard,
    surfaceContainerLow = MistCanvas,
    surfaceContainer = MistSurface,
    surfaceContainerHigh = MistSurfaceHigh,
    outline = Color(0xFF73858B),
    outlineVariant = Color(0xFFDCE7EB),
    error = TerracottaWarm,
    onError = Color.White,
    errorContainer = TerracottaSoft,
    onErrorContainer = TerracottaDark
)

private val LowStimLightColorScheme = lightColorScheme(
    primary = LowStimPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE3E8E5),
    onPrimaryContainer = InkPrimary,
    secondary = LowStimAccent,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE3E8E5),
    onSecondaryContainer = InkPrimary,
    tertiary = LowStimPrimary,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE8E6E0),
    onTertiaryContainer = InkPrimary,
    background = LowStimCanvas,
    onBackground = InkPrimary,
    surface = Color(0xFFFAF9F7),
    onSurface = InkPrimary,
    surfaceVariant = LowStimSurface,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = Color(0xFFFAF9F7),
    surfaceContainerLow = LowStimCanvas,
    surfaceContainer = LowStimSurface,
    surfaceContainerHigh = Color(0xFFE3E0DA),
    outline = Color(0xFF827E76),
    outlineVariant = Color(0xFFE4E0D9),
    error = Color(0xFF805047),
    onError = Color.White,
    errorContainer = Color(0xFFEFE4E1),
    onErrorContainer = InkPrimary
)

private val SageDarkColorScheme = darkColorScheme(
    primary = NightSagePrimary,
    onPrimary = Color(0xFF0E291F),
    primaryContainer = SageContainerDark,
    onPrimaryContainer = SageSoft,
    secondary = NightTerracotta,
    onSecondary = Color(0xFF3E180B),
    secondaryContainer = Color(0xFF213D33),
    onSecondaryContainer = SageSoft,
    tertiary = NightAmber,
    onTertiary = Color(0xFF362200),
    tertiaryContainer = Color(0xFF47330F),
    onTertiaryContainer = HoneySoft,
    background = NightCanvas,
    onBackground = NightTextPrimary,
    surface = NightSurface,
    onSurface = NightTextPrimary,
    surfaceVariant = NightSurfaceHigh,
    onSurfaceVariant = NightTextSecondary,
    surfaceContainerLowest = NightCanvas,
    surfaceContainerLow = NightSurface,
    surfaceContainer = NightSurfaceHigh,
    surfaceContainerHigh = Color(0xFF2D3A35),
    outline = NightOutline,
    outlineVariant = Color(0xFF2A3631),
    error = NightTerracotta,
    onError = Color(0xFF3E180B),
    errorContainer = Color(0xFF4A2519),
    onErrorContainer = TerracottaSoft
)

private val SandDarkColorScheme = darkColorScheme(
    primary = SandNightPrimary,
    onPrimary = Color(0xFF2E1B10),
    primaryContainer = SandNightContainer,
    onPrimaryContainer = SandSoft,
    secondary = NightSagePrimary,
    onSecondary = Color(0xFF0E291F),
    secondaryContainer = SandNightContainer,
    onSecondaryContainer = SandSoft,
    tertiary = NightAmber,
    onTertiary = Color(0xFF362200),
    tertiaryContainer = Color(0xFF47330F),
    onTertiaryContainer = HoneySoft,
    background = SandNightCanvas,
    onBackground = NightTextPrimary,
    surface = SandNightSurface,
    onSurface = NightTextPrimary,
    surfaceVariant = SandNightSurfaceHigh,
    onSurfaceVariant = Color(0xFFBEB2A8),
    surfaceContainerLowest = SandNightCanvas,
    surfaceContainerLow = SandNightSurface,
    surfaceContainer = SandNightSurfaceHigh,
    surfaceContainerHigh = Color(0xFF3A312B),
    outline = Color(0xFF918174),
    outlineVariant = Color(0xFF362D27),
    error = NightTerracotta,
    onError = Color(0xFF3E180B),
    errorContainer = Color(0xFF4A2519),
    onErrorContainer = TerracottaSoft
)

private val MistDarkColorScheme = darkColorScheme(
    primary = MistNightPrimary,
    onPrimary = Color(0xFF0E252D),
    primaryContainer = MistNightContainer,
    onPrimaryContainer = MistSoft,
    secondary = Color(0xFFB5B0DC),
    onSecondary = Color(0xFF221E3A),
    secondaryContainer = MistNightContainer,
    onSecondaryContainer = MistSoft,
    tertiary = NightAmber,
    onTertiary = Color(0xFF362200),
    tertiaryContainer = Color(0xFF47330F),
    onTertiaryContainer = HoneySoft,
    background = MistNightCanvas,
    onBackground = NightTextPrimary,
    surface = MistNightSurface,
    onSurface = NightTextPrimary,
    surfaceVariant = MistNightSurfaceHigh,
    onSurfaceVariant = Color(0xFFA9BCC2),
    surfaceContainerLowest = MistNightCanvas,
    surfaceContainerLow = MistNightSurface,
    surfaceContainer = MistNightSurfaceHigh,
    surfaceContainerHigh = Color(0xFF2C3A41),
    outline = Color(0xFF73858C),
    outlineVariant = Color(0xFF28363D),
    error = NightTerracotta,
    onError = Color(0xFF3E180B),
    errorContainer = Color(0xFF4A2519),
    onErrorContainer = TerracottaSoft
)

private val LowStimDarkColorScheme = darkColorScheme(
    primary = Color(0xFFB5C3BA), onPrimary = Color(0xFF17241B),
    primaryContainer = Color(0xFF35443C), onPrimaryContainer = Color(0xFFE5EDE7),
    secondary = Color(0xFFBEC0B6), onSecondary = Color(0xFF22251F),
    secondaryContainer = Color(0xFF384039), onSecondaryContainer = Color(0xFFE5EDE7),
    tertiary = Color(0xFFBEC0B6), onTertiary = Color(0xFF22251F),
    tertiaryContainer = Color(0xFF384039), onTertiaryContainer = Color(0xFFE5EDE7),
    background = Color(0xFF171B19), onBackground = Color(0xFFEBEEE9),
    surface = Color(0xFF202523), onSurface = Color(0xFFEBEEE9),
    surfaceVariant = Color(0xFF2C332F), onSurfaceVariant = Color(0xFFBEC7BF),
    surfaceContainerLowest = Color(0xFF171B19), surfaceContainerLow = Color(0xFF202523),
    surfaceContainer = Color(0xFF2C332F), surfaceContainerHigh = Color(0xFF353C37),
    outline = Color(0xFF8B958E), outlineVariant = Color(0xFF404A44),
    error = Color(0xFFDCC0B7), onError = Color(0xFF40251F),
    errorContainer = Color(0xFF47352F), onErrorContainer = Color(0xFFEDE0DC)
)

val KindBudgetShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun KindBudgetTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    lowStimMode: Boolean = false,
    calmPalette: CalmPalette = CalmPalette.SAGE,
    dyslexiaSpacing: Boolean = false,
    textScale: Float = 1.0f,
    hapticsEnabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme: ColorScheme = when {
        darkTheme && lowStimMode -> LowStimDarkColorScheme
        darkTheme -> when (calmPalette) {
            CalmPalette.SAGE -> SageDarkColorScheme
            CalmPalette.SAND -> SandDarkColorScheme
            CalmPalette.MIST -> MistDarkColorScheme
        }
        lowStimMode -> LowStimLightColorScheme
        else -> when (calmPalette) {
            CalmPalette.SAGE -> SageLightColorScheme
            CalmPalette.SAND -> SandLightColorScheme
            CalmPalette.MIST -> MistLightColorScheme
        }
    }

    val extendedColors = when {
        lowStimMode && darkTheme -> KindBudgetExtendedColors(
            sparkGold = Color(0xFFBEC0B6), sparkGoldContainer = Color(0xFF384039),
            onSparkGoldContainer = Color(0xFFE5EDE7),
            gentleAlert = Color(0xFFDCC0B7), gentleAlertContainer = Color(0xFF47352F),
            onGentleAlertContainer = Color(0xFFEDE0DC),
            shieldLavender = Color(0xFFBEC7BF), shieldLavenderContainer = Color(0xFF35443C),
            onShieldLavenderContainer = Color(0xFFE5EDE7),
            heroStart = Color(0xFF35443C), heroEnd = Color(0xFF35443C),
            onHero = Color(0xFFEBEEE9), heroButtonBg = Color(0xFFB5C3BA),
            heroButtonText = Color(0xFF17241B), lowStimEnabled = true, isDark = true,
            hapticsEnabled = hapticsEnabled
        )
        lowStimMode && !darkTheme -> KindBudgetExtendedColors(
            sparkGold = LowStimAccent,
            sparkGoldContainer = Color(0xFFEAE8E2),
            onSparkGoldContainer = InkPrimary,
            gentleAlert = Color(0xFF795249),
            gentleAlertContainer = Color(0xFFEFE7E4),
            onGentleAlertContainer = InkPrimary,
            shieldLavender = Color(0xFF6B6E75),
            shieldLavenderContainer = Color(0xFFE7E8EB),
            onShieldLavenderContainer = InkPrimary,
            heroStart = LowStimPrimary,
            heroEnd = Color(0xFF4F665E),
            onHero = Color.White,
            heroButtonBg = Color(0xFFF7F5F0),
            heroButtonText = LowStimPrimary,
            lowStimEnabled = true,
            isDark = false,
            hapticsEnabled = hapticsEnabled
        )
        darkTheme -> {
            val (hStart, hEnd, hBtnBg, hBtnTxt) = when (calmPalette) {
                CalmPalette.SAGE -> Quad(Color(0xFF214A3B), Color(0xFF17352A), NightSagePrimary, Color(0xFF0E291F))
                CalmPalette.SAND -> Quad(Color(0xFF4D3222), Color(0xFF382317), SandNightPrimary, Color(0xFF2E1B10))
                CalmPalette.MIST -> Quad(Color(0xFF1E4350), Color(0xFF15313B), MistNightPrimary, Color(0xFF0E252D))
            }
            KindBudgetExtendedColors(
                sparkGold = NightAmber,
                sparkGoldContainer = Color(0xFF3A2E17),
                onSparkGoldContainer = HoneySoft,
                gentleAlert = NightTerracotta,
                gentleAlertContainer = Color(0xFF422921),
                onGentleAlertContainer = TerracottaSoft,
                shieldLavender = Color(0xFFB5B0DC),
                shieldLavenderContainer = Color(0xFF28263B),
                onShieldLavenderContainer = LavenderSoft,
                heroStart = hStart,
                heroEnd = hEnd,
                onHero = Color(0xFFF2F5F2),
                heroButtonBg = hBtnBg,
                heroButtonText = hBtnTxt,
                lowStimEnabled = lowStimMode,
                isDark = true,
                hapticsEnabled = hapticsEnabled
            )
        }
        else -> {
            val (hStart, hEnd, hBtnTxt) = when (calmPalette) {
                CalmPalette.SAGE -> Triple(SageDeep, SageMedium, SageDeep)
                CalmPalette.SAND -> Triple(SandDeep, SandMedium, SandDeep)
                CalmPalette.MIST -> Triple(MistDeep, MistMedium, MistDeep)
            }
            KindBudgetExtendedColors(
                sparkGold = HoneyDark,
                sparkGoldContainer = HoneySoft,
                onSparkGoldContainer = HoneyDark,
                gentleAlert = TerracottaDark,
                gentleAlertContainer = TerracottaSoft,
                onGentleAlertContainer = TerracottaDark,
                shieldLavender = LavenderCalm,
                shieldLavenderContainer = LavenderSoft,
                onShieldLavenderContainer = InkPrimary,
                heroStart = hStart,
                heroEnd = hEnd,
                onHero = Color.White,
                heroButtonBg = Color.White,
                heroButtonText = hBtnTxt,
                lowStimEnabled = false,
                isDark = false,
                hapticsEnabled = hapticsEnabled
            )
        }
    }

    val typography = remember(dyslexiaSpacing, textScale) {
        buildKindBudgetTypography(dyslexiaSpacing = dyslexiaSpacing, textScale = textScale)
    }

    CompositionLocalProvider(LocalKindBudgetColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = KindBudgetShapes,
            content = content
        )
    }
}

private data class Quad(val a: Color, val b: Color, val c: Color, val d: Color)
