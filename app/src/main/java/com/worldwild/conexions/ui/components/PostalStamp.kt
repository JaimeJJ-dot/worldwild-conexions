package com.worldwild.conexions.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.worldwild.conexions.ui.theme.WorldWildTheme
import java.util.Locale

@Composable
fun PostalStamp(
    languageCode: String,
    isModelDownloaded: Boolean,
    isDownloadingModel: Boolean,
    onDownloadClick: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val langDisplay = Locale.forLanguageTag(languageCode).displayLanguage.replaceFirstChar { it.uppercase() }

    var appeared by remember { mutableStateOf(false) }
    val scaleAnim by animateFloatAsState(
        targetValue = if (appeared) 1f else 1.08f,
        animationSpec = tween(450, easing = FastOutSlowInEasing),
        label = "stamp_scale"
    )
    val rotateAnim by animateFloatAsState(
        targetValue = if (appeared) 0f else -3f,
        animationSpec = tween(450, easing = FastOutSlowInEasing),
        label = "stamp_rotate"
    )

    LaunchedEffect(Unit) {
        appeared = true
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .scale(scaleAnim)
            .rotate(rotateAnim)
            .semantics { role = Role.Button }
            .clickable(
                onClickLabel = "Cambiar idioma",
                onClick = onClick
            ),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, WorldWildTheme.colors.stampBorder)
    ) {
        Box(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.size(52.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            AnimatedContent(
                                targetState = languageCode,
                                transitionSpec = {
                                    (slideInVertically { height -> height } + fadeIn())
                                        .togetherWith(slideOutVertically { height -> -height } + fadeOut())
                                },
                                label = "stamp_code_animation"
                            ) { code ->
                                Text(
                                    text = code.uppercase(),
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column {
                        Text(
                            text = "Tu idioma",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = langDisplay,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (isDownloadingModel) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Descargando…",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            } else if (isModelDownloaded) {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = WorldWildTheme.colors.success
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Listo sin internet",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = WorldWildTheme.colors.success
                                )
                            } else {
                                TextButton(
                                    onClick = onDownloadClick,
                                    contentPadding = PaddingValues(0.dp),
                                    modifier = Modifier.height(24.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Falta descargar (~30 MB)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = WorldWildTheme.colors.stampPostmark
                                    )
                                }
                            }
                        }
                    }
                }

                PostmarkBadge(
                    stampColor = WorldWildTheme.colors.stampPostmark
                )
            }
        }
    }
}

@Composable
fun PostmarkBadge(
    stampColor: Color
) {
    Canvas(modifier = Modifier.size(60.dp)) {
        val center = androidx.compose.ui.geometry.Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension / 2f * 0.85f

        drawCircle(
            color = stampColor.copy(alpha = 0.3f),
            radius = radius,
            center = center,
            style = Stroke(width = 1.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f)))
        )
        drawCircle(
            color = stampColor.copy(alpha = 0.5f),
            radius = radius * 0.7f,
            center = center,
            style = Stroke(width = 1.0f)
        )
    }
}
