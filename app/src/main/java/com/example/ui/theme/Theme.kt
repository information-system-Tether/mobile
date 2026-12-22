package com.example.ui.theme

import android.app.Activity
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
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.example.data.repository.AppThemePalette
import com.example.data.repository.DarkThemeMode

@Immutable
data class TetherExtraColors(
    val isDark: Boolean = false,
    val protein: Color = NutrientProtein,
    val fat: Color = NutrientFat,
    val carbs: Color = NutrientCarbs,
    val fiber: Color = NutrientFiber,
    val sugar: Color = NutrientSugar,
    val sodium: Color = NutrientSodium,
    val water: Color = NutrientWater,
    val calories: Color = NutrientCalories,
    val favorite: Color = TetherDarkOrange
)

private val LightTetherExtraColors = TetherExtraColors(
    isDark = false,
    protein = NutrientProtein,
    fat = NutrientFat,
    carbs = NutrientCarbs,
    fiber = NutrientFiber,
    sugar = TetherDarkOrange,
    sodium = NutrientSodium,
    water = NutrientWater,
    calories = NutrientCalories,
    favorite = TetherDarkOrange
)

private val DarkTetherExtraColors = TetherExtraColors(
    isDark = true,
    protein = DarkNutrientProtein,
    fat = DarkNutrientFat,
    carbs = DarkNutrientCarbs,
    fiber = DarkNutrientFiber,
    sugar = DarkNutrientSugar,
    sodium = DarkNutrientSodium,
    water = DarkNutrientWater,
    calories = DarkNutrientFat,
    favorite = TetherLightOrange
)

val LocalTetherDarkTheme = staticCompositionLocalOf { false }
val LocalTetherColors = staticCompositionLocalOf { LightTetherExtraColors }

private val M3LightGreenColorScheme = lightColorScheme(
    primary = M3LightPrimary,
    onPrimary = M3LightOnPrimary,
    primaryContainer = M3LightPrimaryContainer,
    onPrimaryContainer = M3LightOnPrimaryContainer,
    secondary = M3LightSecondary,
    onSecondary = M3LightOnSecondary,
    secondaryContainer = M3LightSecondaryContainer,
    onSecondaryContainer = M3LightOnSecondaryContainer,
    tertiary = M3LightTertiary,
    onTertiary = M3LightOnTertiary,
    tertiaryContainer = M3LightTertiaryContainer,
    onTertiaryContainer = M3LightOnTertiaryContainer,
    background = M3LightBackground,
    onBackground = M3LightOnBackground,
    surface = Color(0xFFFFFFFF),
    onSurface = M3LightOnSurface,
    surfaceVariant = Color(0xFFE0E4DB),
    onSurfaceVariant = M3LightOnSurfaceVariant,
    outline = M3LightOutline,
    outlineVariant = M3LightOutlineVariant,
    surfaceTint = Color.Transparent,
    surfaceContainer = Color(0xFFF1F5EC),
    surfaceContainerHigh = Color(0xFFE7EDE0),
    surfaceContainerHighest = Color(0xFFDFE7D6),
    surfaceContainerLow = Color(0xFFF1F5EC),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFE8EDE2),
    surfaceBright = Color(0xFFFFFFFF)
)

private val M3DarkColorScheme = darkColorScheme(
    primary = M3DarkPrimary,
    onPrimary = M3DarkOnPrimary,
    primaryContainer = M3DarkPrimaryContainer,
    onPrimaryContainer = M3DarkOnPrimaryContainer,
    secondary = M3DarkSecondary,
    onSecondary = M3DarkOnSecondary,
    secondaryContainer = M3DarkSecondaryContainer,
    onSecondaryContainer = M3DarkOnSecondaryContainer,
    tertiary = M3DarkTertiary,
    onTertiary = M3DarkOnTertiary,
    tertiaryContainer = M3DarkTertiaryContainer,
    onTertiaryContainer = M3DarkOnTertiaryContainer,
    background = M3DarkBackground,
    onBackground = M3DarkOnBackground,
    surface = M3DarkSurface,
    onSurface = M3DarkOnSurface,
    surfaceVariant = M3DarkSurfaceVariant,
    onSurfaceVariant = M3DarkOnSurfaceVariant,
    outline = M3DarkOutline,
    outlineVariant = M3DarkOutlineVariant,
    surfaceTint = Color.Transparent,
    surfaceContainer = Color(0xFF1F261D),
    surfaceContainerHigh = Color(0xFF273024),
    surfaceContainerHighest = Color(0xFF303B2C),
    surfaceContainerLow = Color(0xFF181E16),
    surfaceContainerLowest = Color(0xFF0E120D)
)

@Composable
fun MyApplicationTheme(
    darkThemeMode: DarkThemeMode = DarkThemeMode.SYSTEM,
    useMonet: Boolean = false,
    palette: AppThemePalette = AppThemePalette.EMERALD,
    content: @Composable () -> Unit
) {
    val systemInDark = isSystemInDarkTheme()
    val isDark = when (darkThemeMode) {
        DarkThemeMode.SYSTEM -> systemInDark
        DarkThemeMode.LIGHT -> false
        DarkThemeMode.DARK -> true
    }

    val context = LocalContext.current
    val colorScheme = when {
        useMonet && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        isDark -> M3DarkColorScheme
        else -> M3LightGreenColorScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !isDark
                controller.isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    val extraColors = if (isDark) DarkTetherExtraColors else LightTetherExtraColors

    CompositionLocalProvider(
        LocalTetherDarkTheme provides isDark,
        LocalTetherColors provides extraColors
    ) {
        MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
    }
}
