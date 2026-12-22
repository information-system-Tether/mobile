package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Tether Web Material Green & Warm Amber Light Palette
val TetherDarkGreen = Color(0xFF34461F)      // --lightgreen-adarkgreen
val TetherForestGreen = Color(0xFF4B662C)    // chart & secondary accent
val TetherLightGreen = Color(0xFFCAE99E)     // --lightgreen-alightgreen (sidebar, active highlights)
val TetherSoftGreen = Color(0xFFE3F0CF)      // subtle green container
val TetherCreamBg = Color(0xFFF7FBF2)        // page background (#f7fbf2)
val TetherCardSurface = Color(0xFFF1F5EC)    // metric/card low surface (#f1f5ec)
val TetherInputSurface = Color(0xFFE0E4DB)   // filled input surface (#e0e4db)
val TetherBorder = Color(0xFFC1C9BE)         // card/divider border (#c1c9be)
val TetherTextPrimary = Color(0xFF181D18)    // primary dark text (#181d18)
val TetherTextSecondary = Color(0xFF4A5246)  // muted dark text (#4a5246)
val TetherDarkOrange = Color(0xFFD7891D)     // --lightgreen-adarkorange
val TetherLightOrange = Color(0xFFEEBA80)    // --lightgreen-alightorange

// Material 3 Light Green Palette (harmonized with Tether Web)
val M3LightPrimary = TetherDarkGreen
val M3LightOnPrimary = Color(0xFFFFFFFF)
val M3LightPrimaryContainer = TetherLightGreen
val M3LightOnPrimaryContainer = TetherTextPrimary

val M3LightSecondary = TetherForestGreen
val M3LightOnSecondary = Color(0xFFFFFFFF)
val M3LightSecondaryContainer = TetherSoftGreen
val M3LightOnSecondaryContainer = TetherTextPrimary

val M3LightTertiary = TetherDarkOrange
val M3LightOnTertiary = Color(0xFF1F1200)
val M3LightTertiaryContainer = TetherLightOrange
val M3LightOnTertiaryContainer = Color(0xFF2B1800)

val M3LightBackground = TetherCreamBg
val M3LightOnBackground = TetherTextPrimary
val M3LightSurface = Color(0xFFFFFFFF)
val M3LightOnSurface = TetherTextPrimary
val M3LightSurfaceVariant = TetherInputSurface
val M3LightOnSurfaceVariant = TetherTextSecondary
val M3LightOutline = Color(0xFF747B70)
val M3LightOutlineVariant = TetherBorder

// Material 3 Dark Palette (harmonized sage & amber)
val M3DarkPrimary = TetherLightGreen
val M3DarkOnPrimary = Color(0xFF1A280B)
val M3DarkPrimaryContainer = TetherDarkGreen
val M3DarkOnPrimaryContainer = TetherLightGreen

val M3DarkSecondary = Color(0xFFAED084)
val M3DarkOnSecondary = Color(0xFF1B2B0B)
val M3DarkSecondaryContainer = Color(0xFF2B3A1B)
val M3DarkOnSecondaryContainer = Color(0xFFDCECC4)

val M3DarkTertiary = TetherLightOrange
val M3DarkOnTertiary = Color(0xFF3A2100)
val M3DarkTertiaryContainer = Color(0xFF5D3A08)
val M3DarkOnTertiaryContainer = Color(0xFFFFE1BD)

val M3DarkBackground = Color(0xFF111510)
val M3DarkOnBackground = Color(0xFFE4EAE0)
val M3DarkSurface = Color(0xFF1A2018)
val M3DarkOnSurface = Color(0xFFE4EAE0)
val M3DarkSurfaceVariant = Color(0xFF2A3227)
val M3DarkOnSurfaceVariant = Color(0xFFC1C9BE)
val M3DarkOutline = Color(0xFF8A9287)
val M3DarkOutlineVariant = Color(0xFF3A4337)

// Brand accent and nutrients (aligned with Web charts & cards; light-mode defaults kept for legacy refs)
val PrimaryGreen = M3LightPrimary
val PrimaryGreenDark = M3DarkPrimary

val NutrientProtein = TetherDarkGreen        // #34461F
val NutrientFat = TetherDarkOrange           // #D7891D
val NutrientCarbs = TetherForestGreen        // #4B662C
val NutrientFiber = Color(0xFF7B9B52)        // Herbal olive green
val NutrientSugar = TetherLightOrange        // #EEBA80
val NutrientSodium = Color(0xFF6B7367)       // Neutral moss slate
val NutrientWater = Color(0xFF4B662C)        // Organic green (water card matches web)
val NutrientCalories = TetherDarkOrange      // #D7891D

// Dark-mode safe nutrient & semantic accents
val DarkNutrientProtein = TetherLightGreen   // #CAE99E
val DarkNutrientFat = TetherLightOrange      // #EEBA80
val DarkNutrientCarbs = Color(0xFFAED084)    // Soft sage green
val DarkNutrientFiber = Color(0xFFA7C97E)    // Herbal sage
val DarkNutrientSugar = Color(0xFFF3C996)    // Warm pale amber
val DarkNutrientSodium = Color(0xFFB3BCB0)   // Muted moss gray
val DarkNutrientWater = Color(0xFF9AC26B)    // Crisp sage
val MapRouteGreen = Color(0xFF3D7A2F)        // High-contrast route polyline on light OSM tiles
