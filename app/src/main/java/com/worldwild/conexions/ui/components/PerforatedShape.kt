package com.worldwild.conexions.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

class PerforatedShape(
    private val holeRadius: Dp = 4.5.dp,
    private val pitch: Dp = 16.dp
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val r = with(density) { holeRadius.toPx() }
        val p = with(density) { pitch.toPx() }
        val base = Path().apply { addRect(Rect(0f, 0f, size.width, size.height)) }
        val holes = Path()
        val nx = (size.width / p).toInt().coerceAtLeast(1)
        val ny = (size.height / p).toInt().coerceAtLeast(1)
        val sx = size.width / nx
        val sy = size.height / ny
        for (i in 0..nx) {
            holes.addOval(Rect(Offset(i * sx, 0f), r))
            holes.addOval(Rect(Offset(i * sx, size.height), r))
        }
        for (j in 0..ny) {
            holes.addOval(Rect(Offset(0f, j * sy), r))
            holes.addOval(Rect(Offset(size.width, j * sy), r))
        }
        return Outline.Generic(Path.combine(PathOperation.Difference, base, holes))
    }
}
