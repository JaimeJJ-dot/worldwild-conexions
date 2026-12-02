package com.worldwild.conexions.ui.theme

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color

// --- Brand Palette: "Correo internacional" ---

// Light Theme ("Papel y Tinta")
val LightPaper = Color(0xFFF5F6F8)
val LightSurface = Color(0xFFFFFFFF)
val LightMist = Color(0xFFDDE1EC)
val LightPrimary = Color(0xFF2340C8) // Azul correo
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFFDCE2FF)
val LightOnPrimaryContainer = Color(0xFF001763)
val LightSecondary = Color(0xFF0F766E) // Teal
val LightOnSecondary = Color(0xFFFFFFFF)
val LightSecondaryContainer = Color(0xFF99F6E8)
val LightOnSecondaryContainer = Color(0xFF042F2A)
val LightText = Color(0xFF141A3C)
val LightTextSecondary = Color(0xFF525B70)
val LightOutline = Color(0xFFC2CBDC)
val LightStampRed = Color(0xFFD8362B) // Rojo sello
val LightOnError = Color(0xFFFFFFFF)
val LightErrorContainer = Color(0xFFFEE2E2)
val LightOnErrorContainer = Color(0xFF991B1B)

// Dark Theme ("Noche Postal")
val DarkNight = Color(0xFF0C1030)
val DarkEnvelope = Color(0xFF161C42)
val DarkMist = Color(0xFF2A3163)
val DarkPrimary = Color(0xFF8EA0FF) // Azul claro correo
val DarkOnPrimary = Color(0xFF0C1030)
val DarkPrimaryContainer = Color(0xFF2340C8)
val DarkOnPrimaryContainer = Color(0xFFEEF0FA)
val DarkSecondary = Color(0xFF2DD4BF) // Teal
val DarkOnSecondary = Color(0xFF042F2A)
val DarkSecondaryContainer = Color(0xFF0F4C45)
val DarkOnSecondaryContainer = Color(0xFF99F6E8)
val DarkText = Color(0xFFEEF0FA)
val DarkTextSecondary = Color(0xFFB0BACB)
val DarkOutline = Color(0xFF3B4678)
val DarkStampRed = Color(0xFFFF6B5E) // Rojo claro sello
val DarkOnError = Color(0xFF450A0A)
val DarkErrorContainer = Color(0xFF7F1D1D)
val DarkOnErrorContainer = Color(0xFFFEE2E2)

// Custom Semantic Colors
data class WorldWildColors(
    val myBubble: Color,
    val peerBubble: Color,
    val success: Color,
    val warning: Color,
    val connectionIndicator: Color,
    val stampBorder: Color,
    val stampPostmark: Color
)

val LocalWorldWildColors = compositionLocalOf {
    WorldWildColors(
        myBubble = Color.Unspecified,
        peerBubble = Color.Unspecified,
        success = Color.Unspecified,
        warning = Color.Unspecified,
        connectionIndicator = Color.Unspecified,
        stampBorder = Color.Unspecified,
        stampPostmark = Color.Unspecified
    )
}

val DarkWorldWildColors = WorldWildColors(
    myBubble = Color(0xFF233264),
    peerBubble = Color(0xFF161C42),
    success = Color(0xFF34D399),
    warning = Color(0xFFFBBF24),
    connectionIndicator = Color(0xFF2DD4BF),
    stampBorder = Color(0xFF3B4678),
    stampPostmark = Color(0xFFFF6B5E)
)

val LightWorldWildColors = WorldWildColors(
    myBubble = Color(0xFFDCE2FF),
    peerBubble = Color(0xFFFFFFFF),
    success = Color(0xFF059669),
    warning = Color(0xFFD97706),
    connectionIndicator = Color(0xFF0F766E),
    stampBorder = Color(0xFFC2CBDC),
    stampPostmark = Color(0xFFD8362B)
)
