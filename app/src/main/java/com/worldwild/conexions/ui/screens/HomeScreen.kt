package com.worldwild.conexions.ui.screens

import android.content.res.Configuration
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.worldwild.conexions.BuildConfig
import com.worldwild.conexions.R
import com.worldwild.conexions.ui.components.AirmailStripe
import com.worldwild.conexions.ui.components.LanguageSelectorBottomSheet
import com.worldwild.conexions.ui.components.LanguageStamp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onNavigateToHost: () -> Unit,
    onNavigateToJoin: () -> Unit,
    onNavigateToChat: () -> Unit,
    onNavigateToLanguages: () -> Unit,
    viewModel: HomeViewModel
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val scrollState = rememberScrollState()

    if (uiState.showLanguageSelector) {
        LanguageSelectorBottomSheet(
            availableLanguages = uiState.availableLanguages,
            selectedLanguage = uiState.nativeLanguage,
            onLanguageSelected = { code ->
                viewModel.setNativeLanguage(code)
            },
            onDismiss = { viewModel.setShowLanguageSelector(false) }
        )
    }

    val isDark = androidx.compose.foundation.isSystemInDarkTheme()
    val heroBg = if (isDark) Color(0xFF1B2D9C) else Color(0xFF2340C8)
    val sheetBg = if (isDark) Color(0xFF0C1030) else Color(0xFFF5F6F8)

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = sheetBg
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .imePadding()
        ) {
            // ==========================================
            // A. HERO (Mail blue, ~48% height, full bleed)
            // ==========================================
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(heroBg)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 24.dp)
                    .padding(top = 24.dp, bottom = 48.dp)
            ) {
                // Background dotted arc behind stamp
                Canvas(modifier = Modifier.matchParentSize()) {
                    val start = androidx.compose.ui.geometry.Offset(0f, size.height * 0.8f)
                    val end = androidx.compose.ui.geometry.Offset(size.width, size.height * 0.2f)
                    val control = androidx.compose.ui.geometry.Offset(size.width * 0.5f, size.height * 0.1f)
                    val path = androidx.compose.ui.graphics.Path().apply {
                        moveTo(start.x, start.y)
                        quadraticTo(control.x, control.y, end.x, end.y)
                    }
                    drawPath(
                        path = path,
                        color = Color.White.copy(alpha = 0.14f),
                        style = Stroke(width = 1.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 8f)))
                    )
                    drawCircle(Color.White.copy(alpha = 0.3f), radius = 5f, center = start)
                    drawCircle(Color.White.copy(alpha = 0.3f), radius = 5f, center = end)
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.Start
                ) {
                    Text(
                        text = "WorldWild Conexions",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontWeight = FontWeight.Bold,
                            lineBreak = LineBreak.Heading
                        ),
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(id = R.string.app_tagline),
                        style = MaterialTheme.typography.bodyLarge.copy(
                            lineBreak = LineBreak.Heading
                        ),
                        color = Color.White.copy(alpha = 0.85f)
                    )

                    Spacer(modifier = Modifier.height(32.dp))

                    // Language Stamp Hero
                    LanguageStamp(
                        languageCode = uiState.nativeLanguage,
                        isModelDownloaded = uiState.isModelDownloaded,
                        isDownloadingModel = uiState.isDownloadingModel,
                        onDownloadClick = { viewModel.downloadLanguageModel() },
                        onClick = { viewModel.setShowLanguageSelector(true) },
                        modifier = Modifier.align(Alignment.Start)
                    )
                }
            }

            // ==========================================
            // B. COSTURA (Airmail Stripe 8 dp)
            // ==========================================
            AirmailStripe()

            // ==========================================
            // C. HOJA INFERIOR (Sheet)
            // ==========================================
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(sheetBg)
                    .padding(horizontal = 20.dp)
                    .padding(top = 32.dp, bottom = 32.dp)
                    .windowInsetsPadding(WindowInsets.navigationBars),
                horizontalAlignment = Alignment.Start
            ) {
                // Name Field (Dotted underline -> continuous on focus, no box)
                var isNameFocused by remember { mutableStateOf(false) }
                val underlineColor = if (isNameFocused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                val underlineThickness = if (isNameFocused) 2.dp else 1.5.dp

                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(id = R.string.name_label),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${uiState.displayName.length}/20",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (uiState.nameError != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = uiState.displayName,
                            onValueChange = { viewModel.setDisplayName(it) },
                            placeholder = { Text("Ej. David J") },
                            isError = uiState.nameError != null,
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color.Transparent,
                                unfocusedBorderColor = Color.Transparent,
                                errorBorderColor = Color.Transparent,
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent
                            ),
                            textStyle = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Medium),
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { isNameFocused = it.isFocused }
                        )
                    }

                    // Bottom underline (dotted or continuous)
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                    ) {
                        if (isNameFocused) {
                            drawLine(
                                color = underlineColor,
                                start = androidx.compose.ui.geometry.Offset(0f, 0f),
                                end = androidx.compose.ui.geometry.Offset(size.width, 0f),
                                strokeWidth = underlineThickness.toPx()
                            )
                        } else {
                            drawLine(
                                color = underlineColor,
                                start = androidx.compose.ui.geometry.Offset(0f, 0f),
                                end = androidx.compose.ui.geometry.Offset(size.width, 0f),
                                strokeWidth = underlineThickness.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = uiState.nameError ?: stringResource(id = R.string.name_helper),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (uiState.nameError != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                // "Idiomas sin internet" setting row (No box, top divider 1 dp)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)
                Surface(
                    onClick = onNavigateToLanguages,
                    color = Color.Transparent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_download),
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = stringResource(id = R.string.languages_offline_row),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(start = 12.dp)
                        ) {
                            val downloadedCount = uiState.downloadedLanguagesCount
                            val countText = pluralStringResource(id = R.plurals.languages_downloaded_count, count = downloadedCount, downloadedCount)
                            Text(
                                text = countText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                painter = painterResource(id = R.drawable.ic_chevron_right),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 1.dp)

                Spacer(modifier = Modifier.height(32.dp))

                // Actions: Primary (64 dp) & Secondary (56 dp)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Primary Button (Crear chat - 64 dp)
                    Button(
                        onClick = onNavigateToHost,
                        enabled = uiState.isReadyToProceed,
                        shape = MaterialTheme.shapes.medium,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = androidx.compose.foundation.shape.CircleShape,
                                color = Color.White.copy(alpha = 0.16f),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_qr_code),
                                        contentDescription = null,
                                        modifier = Modifier.size(24.dp),
                                        tint = if (uiState.isReadyToProceed) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(16.dp))

                            Column(
                                horizontalAlignment = Alignment.Start,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = stringResource(id = R.string.btn_create_chat),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (uiState.isReadyToProceed) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = stringResource(id = R.string.btn_create_chat_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (uiState.isReadyToProceed) Color.White.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                )
                            }
                        }
                    }

                    // Secondary Button (Unirme - 56 dp)
                    OutlinedButton(
                        onClick = onNavigateToJoin,
                        enabled = uiState.isReadyToProceed,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(
                            width = 1.5.dp,
                            color = if (uiState.isReadyToProceed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color.Transparent,
                            disabledContainerColor = Color.Transparent
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_scan),
                                contentDescription = null,
                                modifier = Modifier.size(24.dp),
                                tint = if (uiState.isReadyToProceed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Spacer(modifier = Modifier.width(16.dp))

                            Column(
                                horizontalAlignment = Alignment.Start,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = stringResource(id = R.string.btn_join_chat),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (uiState.isReadyToProceed) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = stringResource(id = R.string.btn_join_chat_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (!uiState.isReadyToProceed) {
                        Text(
                            text = stringResource(id = R.string.disabled_reason_name),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Solo desarrollo
                if (BuildConfig.DEBUG) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        TextButton(
                            onClick = onNavigateToChat,
                            modifier = Modifier.semantics { contentDescription = "Solo desarrollo" }
                        ) {
                            Text(
                                text = stringResource(id = R.string.dev_test_button),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }
                    }
                }
            }
        }
    }
}
