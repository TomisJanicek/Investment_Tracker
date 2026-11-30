package cz.tomasjanicek.investment_tracker.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = AppColors.PeriwinkleBlue,
    onPrimary = AppColors.MidnightNavy,
    primaryContainer = AppColors.NavyLight,
    onPrimaryContainer = AppColors.NightOnSurface,
    secondary = AppColors.MutedGold,
    onSecondary = AppColors.MidnightNavy,
    secondaryContainer = Color(0xFF3D2F0B),
    onSecondaryContainer = AppColors.GoldSoft,
    tertiary = AppColors.ProfitGreenLight,
    background = AppColors.NightBackground,
    onBackground = AppColors.NightOnSurface,
    surface = AppColors.NightBackground,
    onSurface = AppColors.NightOnSurface,
    surfaceVariant = AppColors.NightSurfaceHigh,
    onSurfaceVariant = AppColors.NightOnSurfaceVariant,
    surfaceContainerLowest = AppColors.NightBackground,
    surfaceContainerLow = AppColors.NightSurface,
    surfaceContainer = AppColors.NightSurface,
    surfaceContainerHigh = AppColors.NightSurfaceHigh,
    surfaceContainerHighest = Color(0xFF1E3550),
    outline = Color(0xFF3A4F68),
    outlineVariant = Color(0xFF24384F),
    error = AppColors.LossRedLight,
    onError = AppColors.MidnightNavy
)

private val LightColorScheme = lightColorScheme(
    primary = AppColors.MidnightNavy,
    onPrimary = Color.White,
    primaryContainer = AppColors.PeriwinkleBlue,
    onPrimaryContainer = AppColors.MidnightNavy,
    secondary = AppColors.MutedGold,
    onSecondary = AppColors.MidnightNavy, // Tmavě modrý text na zlaté
    secondaryContainer = AppColors.GoldSoft,
    onSecondaryContainer = AppColors.MidnightNavy,
    tertiary = AppColors.ProfitGreen,
    background = AppColors.ParchmentSurface,
    onBackground = AppColors.MidnightNavy,
    surface = AppColors.ParchmentSurface,
    onSurface = AppColors.MidnightNavy,
    surfaceVariant = AppColors.PeriwinkleBlue,
    onSurfaceVariant = Color(0xFF3B4A5C),
    surfaceContainerLowest = Color(0xFFFBFBF5),
    surfaceContainerLow = Color(0xFFF7F6EE),
    surfaceContainer = AppColors.ParchmentContainer,
    surfaceContainerHigh = Color(0xFFE1E0CF),
    surfaceContainerHighest = Color(0xFFD9D8C6),
    outline = Color(0xFF8A93A0),
    outlineVariant = Color(0xFFD0D0C0),
    error = AppColors.LossRed
)

/**
 * Sémantické barvy, které Material 3 nemá (zisk / ztráta a brand plochy).
 */
@Immutable
data class FinanceColors(
    val profit: Color,
    val loss: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val onHero: Color,
    val heroAccent: Color,
    val card: Color
)

private val LightFinance = FinanceColors(
    profit = AppColors.ProfitGreen,
    loss = AppColors.LossRed,
    heroStart = AppColors.MidnightNavy,
    heroEnd = AppColors.NavyLight,
    onHero = Color.White,
    heroAccent = AppColors.MutedGold,
    card = Color(0xFFFBFBF5)
)

private val DarkFinance = FinanceColors(
    profit = AppColors.ProfitGreenLight,
    loss = AppColors.LossRedLight,
    heroStart = AppColors.NavyLight,
    heroEnd = AppColors.MidnightNavy,
    onHero = Color.White,
    heroAccent = AppColors.MutedGold,
    card = AppColors.NightSurface
)

val LocalFinanceColors = staticCompositionLocalOf { LightFinance }

/** Zkratka: `MaterialTheme.finance.profit` */
val MaterialTheme.finance: FinanceColors
    @Composable get() = LocalFinanceColors.current

@Composable
fun Investment_TrackerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Dynamic color je vypnuté, aby vynikla vlastní paleta
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    CompositionLocalProvider(LocalFinanceColors provides if (darkTheme) DarkFinance else LightFinance) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = AppShapes,
            content = content
        )
    }
}
