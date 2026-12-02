package com.worldwild.conexions.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.worldwild.conexions.R
import java.util.Locale

@Composable
fun LanguageStamp(
    languageCode: String,
    isModelDownloaded: Boolean,
    isDownloadingModel: Boolean,
    onDownloadClick: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val configuration = LocalConfiguration.current
    val screenWidth = configuration.screenWidthDp.dp
    val stampWidth = (screenWidth * 0.62f).coerceIn(200.dp, 260.dp)
    val stampHeight = stampWidth * 1.25f // 4:5 ratio

    val langDisplay = Locale.forLanguageTag(languageCode).displayLanguage.replaceFirstChar { it.uppercase() }
    val localizedDisplay = Locale("es", "").let { 
        Locale.forLanguageTag(languageCode).getDisplayLanguage(it)
    }.replaceFirstChar { it.uppercase() }

    val showLocalized = localizedDisplay.lowercase() != langDisplay.lowercase()

    var appeared by remember { mutableStateOf(false) }
    val scaleAnim by animateFloatAsState(
        targetValue = if (appeared) 1f else 1.12f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow),
        label = "stamp_scale"
    )
    val rotateAnim by animateFloatAsState(
        targetValue = if (appeared) 0f else -3f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow),
        label = "stamp_rotate"
    )
    val translateYAnim by animateDpAsState(
        targetValue = if (appeared) 0.dp else (-40).dp,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow),
        label = "stamp_translate"
    )

    LaunchedEffect(Unit) {
        appeared = true
    }

    Box(
        modifier = modifier
            .width(stampWidth)
            .height(stampHeight)
            .offset(y = translateYAnim)
            .scale(scaleAnim)
            .rotate(rotateAnim)
            .clip(PerforatedShape(holeRadius = 4.5.dp, pitch = 16.dp))
            .background(Color(0xFFF5F6F8)) // Stamp is paper in BOTH themes
            .semantics { role = Role.Button }
            .clickable(onClickLabel = "Cambiar idioma", onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp)
                .border(width = 1.5.dp, color = Color(0xFF141A3C))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.Start
            ) {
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
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 64.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-2).sp
                        ),
                        color = Color(0xFF141A3C)
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.Start
                ) {
                    Text(
                        text = langDisplay,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = Color(0xFF141A3C)
                    )
                    if (showLocalized) {
                        Text(
                            text = localizedDisplay,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF525B70)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Canvas(modifier = Modifier.fillMaxWidth().height(1.dp)) {
                        drawLine(
                            color = Color(0xFFC2CBDC),
                            start = androidx.compose.ui.geometry.Offset(0f, 0f),
                            end = androidx.compose.ui.geometry.Offset(size.width, 0f),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f))
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            if (isDownloadingModel) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp,
                                    color = Color(0xFF2340C8)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Descargando…",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFF2340C8)
                                )
                            } else if (isModelDownloaded) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_check),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = Color(0xFF059669)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Listo sin internet",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFF059669)
                                )
                            } else {
                                TextButton(
                                    onClick = onDownloadClick,
                                    contentPadding = PaddingValues(0.dp),
                                    modifier = Modifier.height(24.dp)
                                ) {
                                    Text(
                                        text = "Falta descargar (~30 MB)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color(0xFFD8362B)
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = androidx.compose.foundation.shape.CircleShape,
                            color = Color(0xFF141A3C),
                            modifier = Modifier.size(32.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_chevron_right),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = Color(0xFFF5F6F8)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (isModelDownloaded || isDownloadingModel) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 24.dp, y = (-24).dp)
            ) {
                PostmarkBadge(
                    isReady = isModelDownloaded,
                    isDownloading = isDownloadingModel,
                    stampColor = Color(0xFFD8362B)
                )
            }
        }
    }
}

@Composable
fun PostmarkBadge(
    isReady: Boolean,
    isDownloading: Boolean,
    stampColor: Color
) {
    val infiniteTransition = rememberInfiniteTransition(label = "postmark_spin")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "postmark_rotation"
    )

    Canvas(
        modifier = Modifier
            .size(96.dp)
            .let { if (isDownloading) it.rotate(rotation) else it }
    ) {
        val center = androidx.compose.ui.geometry.Offset(size.width / 2f, size.height / 2f)
        val outerRadius = 38.dp.toPx()
        val innerRadius = 30.dp.toPx()

        drawCircle(
            color = stampColor.copy(alpha = 0.85f),
            radius = outerRadius,
            center = center,
            style = Stroke(
                width = 2.dp.toPx(),
                pathEffect = if (isDownloading) PathEffect.dashPathEffect(floatArrayOf(12f, 8f)) else null
            )
        )

        drawCircle(
            color = stampColor.copy(alpha = 0.85f),
            radius = innerRadius,
            center = center,
            style = Stroke(width = 1.dp.toPx())
        )

        if (isReady) {
            val startX = center.x + outerRadius
            for (i in -2..2) {
                val yOffset = i * 6.dp.toPx()
                val path = androidx.compose.ui.graphics.Path().apply {
                    moveTo(startX, center.y + yOffset)
                    quadraticBezierTo(
                        startX + 18.dp.toPx(), center.y + yOffset - 6.dp.toPx(),
                        startX + 36.dp.toPx(), center.y + yOffset
                    )
                }
                drawPath(
                    path = path,
                    color = stampColor.copy(alpha = 0.85f),
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }
    }
}
