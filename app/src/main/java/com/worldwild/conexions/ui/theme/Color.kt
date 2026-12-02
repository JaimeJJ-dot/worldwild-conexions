package com.worldwild.conexions.ui.theme

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color

// --- Brand Palette: "Noche de viaje" & "Arena de viaje" ---

// Dark Theme Colors
val DarkBackground = Color(0xFF0E1320)
val DarkSurface = Color(0xFF171E30)
val DarkSurfaceVariant = Color(0xFF212B43)
val DarkPrimary = Color(0xFFFF7A59) // Coral cálido
val DarkOnPrimary = Color(0xFFFFFFFF)
val DarkPrimaryContainer = Color(0xFF4A251B)
val DarkOnPrimaryContainer = Color(0xFFFFDBCF)
val DarkSecondary = Color(0xFF2DD4BF) // Teal aventurero
val DarkOnSecondary = Color(0xFF042F2A)
val DarkSecondaryContainer = Color(0xFF0F4C45)
val DarkOnSecondaryContainer = Color(0xFF99F6E8)
val DarkTertiary = Color(0xFF38BDF8)
val DarkOnTertiary = Color(0xFF032839)
val DarkOnBackground = Color(0xFFEDF1FA)
val DarkOnSurface = Color(0xFFEDF1FA)
val DarkOnSurfaceVariant = Color(0xFFC2CBDC)
val DarkOutline = Color(0xFF425070)
val DarkOutlineVariant = Color(0xFF2B3754)
val DarkError = Color(0xFFF87171)
val DarkOnError = Color(0xFF450A0A)
val DarkErrorContainer = Color(0xFF7F1D1D)
val DarkOnErrorContainer = Color(0xFFFEE2E2)

// Light Theme Colors
val LightBackground = Color(0xFFFBF7F2)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFF2ECE4)
val LightPrimary = Color(0xFFC8401F) // Coral oscuro
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFFFFDBCF)
val LightOnPrimaryContainer = Color(0xFF3D0F04)
val LightSecondary = Color(0xFF0F766E) // Teal profundo
val LightOnSecondary = Color(0xFFFFFFFF)
val LightSecondaryContainer = Color(0xFF99F6E8)
val LightOnSecondaryContainer = Color(0xFF042F2A)
val LightTertiary = Color(0xFF0284C7)
val LightOnTertiary = Color(0xFFFFFFFF)
val LightOnBackground = Color(0xFF1A1D29)
val LightOnSurface = Color(0xFF1A1D29)
val LightOnSurfaceVariant = Color(0xFF525B70)
val LightOutline = Color(0xFFC2CBDC)
val LightOutlineVariant = Color(0xFFE2E8F0)
val LightError = Color(0xFFDC2626)
val LightOnError = Color(0xFFFFFFFF)
val LightErrorContainer = Color(0xFFFEE2E2)
val LightOnErrorContainer = Color(0xFF991B1B)

// Custom Semantic Colors for Chat & Extras
data class WorldWildColors(
    val myBubble: Color,
    val peerBubble: Color,
    val success: Color,
    val warning: Color,
    val connectionIndicator: Color
)

val LocalWorldWildColors = compositionLocalOf {
    WorldWildColors(
        myBubble = Color.Unspecified,
        peerBubble = Color.Unspecified,
        success = Color.Unspecified,
        warning = Color.Unspecified,
        connectionIndicator = Color.Unspecified
    )
}

val DarkWorldWildColors = WorldWildColors(
    myBubble = Color(0xFF2B3E63),
    peerBubble = Color(0xFF1F2940),
    success = Color(0xFF34D399),
    warning = Color(0xFFFBBF24),
    connectionIndicator = Color(0xFF2DD4BF)
)

val LightWorldWildColors = WorldWildColors(
    myBubble = Color(0xFFE6DED4),
    peerBubble = Color(0xFFFFFFFF),
    success = Color(0xFF059669),
    warning = Color(0xFFD97706),
    connectionIndicator = Color(0xFF0F766E)
)
