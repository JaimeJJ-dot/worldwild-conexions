package com.worldwild.conexions.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.worldwild.conexions.data.model.ConnectionState
import com.worldwild.conexions.data.repository.HandshakeState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HostScreen(
    onNavigateBack: () -> Unit,
    onNavigateToChat: (String, String, String) -> Unit,
    viewModel: HostViewModel
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val connState by viewModel.connectionState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.handshakeState) {
        when (val hState = uiState.handshakeState) {
            is HandshakeState.Ready -> {
                onNavigateToChat(hState.peerName, uiState.localLanguage, hState.peerLanguage)
            }
            is HandshakeState.Failed -> {
                snackbarHostState.showSnackbar("No se pudo conectar: ${hState.reason}")
            }
            else -> {}
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Crear chat") },
                navigationIcon = {
                    IconButton(onClick = {
                        viewModel.cancelAdvertising()
                        onNavigateBack()
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                }
            )
        }
    ) { innerPadding ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (uiState.isExpired) {
                    Text(
                        text = "El código QR ha expirado",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = { viewModel.regenerateCode() }) {
                        Text("Generar nuevo código")
                    }
                } else {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(4.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Box(
                            modifier = Modifier.padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            uiState.qrBitmap?.let { bitmap ->
                                Image(
                                    bitmap = bitmap,
                                    contentDescription = "Código QR de Emparejamiento",
                                    modifier = Modifier.size(240.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                    Text(
                        text = "Muestra este código a la otra persona",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "La conexión se realiza directamente sin internet",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(32.dp))

                    val statusText = when {
                        connState is ConnectionState.Advertising -> "Esperando escaneo…"
                        connState is ConnectionState.Connecting -> "Conectando dispositivo…"
                        connState is ConnectionState.Connected && uiState.handshakeState is HandshakeState.Pending -> "Sincronizando idiomas…"
                        connState is ConnectionState.Connected && uiState.handshakeState is HandshakeState.Ready -> "¡Conectado con éxito!"
                        uiState.handshakeState is HandshakeState.Failed -> "Error de sincronización"
                        else -> "Preparando antena P2P…"
                    }

                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    if (connState is ConnectionState.Error || uiState.handshakeState is HandshakeState.Failed) {
                        Spacer(modifier = Modifier.height(24.dp))
                        Button(onClick = { viewModel.regenerateCode() }) {
                            Text("Reintentar conexión")
                        }
                    }
                }
            }
        }
    }
}
