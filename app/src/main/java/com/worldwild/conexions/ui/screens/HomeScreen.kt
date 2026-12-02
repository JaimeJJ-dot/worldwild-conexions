package com.worldwild.conexions.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.util.Locale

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
    var expanded by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "WorldWild Conexions",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(24.dp))

            // Display Name TextField
            OutlinedTextField(
                value = uiState.displayName,
                onValueChange = { viewModel.setDisplayName(it) },
                label = { Text("Display Name (max 20 chars)") },
                singleLine = true,
                isError = uiState.displayName.isNotEmpty() && !uiState.isNameValid,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(16.dp))

            // Native Language Dropdown Selector
            Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { expanded = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val langName = Locale.forLanguageTag(uiState.nativeLanguage).displayLanguage
                    Text("Native Language: $langName (${uiState.nativeLanguage})")
                }
                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false },
                    modifier = Modifier.fillMaxWidth(0.8f)
                ) {
                    uiState.availableLanguages.forEach { code ->
                        val displayLang = Locale.forLanguageTag(code).displayLanguage
                        DropdownMenuItem(
                            text = { Text("$displayLang ($code)") },
                            onClick = {
                                viewModel.setNativeLanguage(code)
                                expanded = false
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Language Model Download Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val langDisplay = Locale.forLanguageTag(uiState.nativeLanguage).displayLanguage
                    Text(
                        text = "Modelo ML Kit ($langDisplay): ${if (uiState.isModelDownloaded) "Descargado (Listo offline)" else "No descargado"}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    if (!uiState.isModelDownloaded) {
                        Button(
                            onClick = { viewModel.downloadLanguageModel() },
                            enabled = !uiState.isDownloadingModel,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (uiState.isDownloadingModel) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Descargando modelo...")
                            } else {
                                Text("Descargar paquete de idioma")
                            }
                        }
                    }
                    uiState.modelDownloadStatusMessage?.let { msg ->
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (uiState.isModelDownloaded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Manage Languages Button
            OutlinedButton(
                onClick = onNavigateToLanguages,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Gestionar más idiomas")
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Host Button
            Button(
                onClick = onNavigateToHost,
                enabled = uiState.isReadyToProceed,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Crear chat (Host)")
            }
            Spacer(modifier = Modifier.height(16.dp))

            // Join Button
            Button(
                onClick = onNavigateToJoin,
                enabled = uiState.isReadyToProceed,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Unirme (Join)")
            }
            Spacer(modifier = Modifier.height(16.dp))

            // Direct Chat Button (Test)
            OutlinedButton(
                onClick = onNavigateToChat,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Direct Chat (Test)")
            }
        }
    }
}
