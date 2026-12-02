package com.worldwild.conexions.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.worldwild.conexions.ui.theme.WorldWildTheme

@Composable
fun AirmailStripe(
    modifier: Modifier = Modifier
) {
    val redColor = WorldWildTheme.colors.stampPostmark
    val blueColor = MaterialTheme.colorScheme.primary
    val paperColor = MaterialTheme.colorScheme.surface

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(8.dp)
    ) {
        val stripeWidth = 16.dp.toPx()
        val height = size.height
        val width = size.width

        var x = -height
        var index = 0
        while (x < width + height) {
            val color = when (index % 4) {
                0 -> redColor
                1 -> paperColor
                2 -> blueColor
                else -> paperColor
            }

            val path = androidx.compose.ui.graphics.Path().apply {
                moveTo(x, 0f)
                lineTo(x + stripeWidth, 0f)
                lineTo(x + stripeWidth - height, height)
                lineTo(x - height, height)
                close()
            }

            drawPath(path = path, color = color)
            x += stripeWidth
            index++
        }
    }
}
