package com.worldwild.conexions.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

val WorldWildShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(14.dp), // Campo de texto y botones (14 dp)
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp) // Hoja inferior (28 dp arriba)
)
