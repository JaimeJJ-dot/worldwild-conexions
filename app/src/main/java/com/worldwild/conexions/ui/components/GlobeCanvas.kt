package com.worldwild.conexions.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun GlobeCanvas(
    modifier: Modifier = Modifier,
    primaryColor: Color = MaterialTheme.colorScheme.primary,
    secondaryColor: Color = MaterialTheme.colorScheme.secondary
) {
    val infiniteTransition = rememberInfiniteTransition(label = "globe_transition")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(2500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "globe_pulse"
    )

    val angle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(20000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "globe_orbit"
    )

    Canvas(modifier = modifier.size(100.dp)) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension / 2f * 0.85f

        // Globe outline circle
        drawCircle(
            color = primaryColor.copy(alpha = 0.2f),
            radius = radius,
            center = center,
            style = Stroke(width = 1.5f)
        )

        // Latitude line (equator)
        drawOval(
            color = secondaryColor.copy(alpha = 0.25f),
            topLeft = Offset(center.x - radius, center.y - radius * 0.3f),
            size = androidx.compose.ui.geometry.Size(radius * 2f, radius * 0.6f),
            style = Stroke(width = 1f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f)))
        )

        // Longitude line (meridian)
        drawOval(
            color = primaryColor.copy(alpha = 0.25f),
            topLeft = Offset(center.x - radius * 0.3f, center.y - radius),
            size = androidx.compose.ui.geometry.Size(radius * 0.6f, radius * 2f),
            style = Stroke(width = 1f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f)))
        )

        // Connecting arc between two nodes
        val node1X = center.x + radius * 0.6f * cos(Math.toRadians(angle.toDouble())).toFloat()
        val node1Y = center.y - radius * 0.3f * sin(Math.toRadians(angle.toDouble())).toFloat()

        val node2X = center.x - radius * 0.5f * cos(Math.toRadians((angle + 90).toDouble())).toFloat()
        val node2Y = center.y + radius * 0.4f * sin(Math.toRadians((angle + 90).toDouble())).toFloat()

        drawArc(
            color = primaryColor.copy(alpha = 0.6f),
            startAngle = 0f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(center.x - radius * 0.7f, center.y - radius * 0.7f),
            size = androidx.compose.ui.geometry.Size(radius * 1.4f, radius * 1.4f),
            style = Stroke(width = 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)))
        )

        // Node 1 (Coral)
        drawCircle(
            color = primaryColor,
            radius = 6f * pulse,
            center = Offset(node1X, node1Y)
        )
        drawCircle(
            color = primaryColor.copy(alpha = 0.4f),
            radius = 12f * pulse,
            center = Offset(node1X, node1Y),
            style = Stroke(width = 1.5f)
        )

        // Node 2 (Teal)
        drawCircle(
            color = secondaryColor,
            radius = 5f * (2f - pulse),
            center = Offset(node2X, node2Y)
        )
        drawCircle(
            color = secondaryColor.copy(alpha = 0.4f),
            radius = 10f * (2f - pulse),
            center = Offset(node2X, node2Y),
            style = Stroke(width = 1.5f)
        )
    }
}
