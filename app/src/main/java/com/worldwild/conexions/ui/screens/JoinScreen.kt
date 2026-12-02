package com.worldwild.conexions.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.worldwild.conexions.data.repository.HandshakeState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JoinScreen(
    onNavigateBack: () -> Unit,
    onNavigateToChat: (String, String, String) -> Unit,
    viewModel: JoinViewModel
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.handshakeState) {
        when (val hState = uiState.handshakeState) {
            is HandshakeState.Ready -> {
                onNavigateToChat(hState.peerName, uiState.localLanguage, hState.peerLanguage)
            }
            is HandshakeState.Failed -> {
                snackbarHostState.showSnackbar("Handshake fallido: ${hState.reason}")
            }
            else -> {}
        }
    }

    LaunchedEffect(Unit) {
        if (uiState.scanState is JoinScanState.Idle) {
            viewModel.startScan(context)
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Unirse a Chat (Invitado)") },
                navigationIcon = {
                    TextButton(onClick = {
                        viewModel.cancelDiscovery()
                        onNavigateBack()
                    }) {
                        Text("Cancelar")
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
                when (uiState.scanState) {
                    is JoinScanState.Scanning -> {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Escaneando código QR...")
                    }
                    is JoinScanState.InvalidQr -> {
                        Text(
                            text = "Este QR no es de esta app",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                        Button(onClick = { viewModel.startScan(context) }) {
                            Text("Escanear de nuevo")
                        }
                    }
                    is JoinScanState.Discovering -> {
                        val host = uiState.hostName ?: "anfitrión"
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Buscando a $host…")
                    }
                    is JoinScanState.Connecting -> {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Conectando con el anfitrión…")
                    }
                    is JoinScanState.Connected -> {
                        val statusText = if (uiState.handshakeState is HandshakeState.Ready) "¡Listo para chatear!" else "Intercambiando idiomas (Handshake)..."
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    is JoinScanState.Error -> {
                        Text(
                            text = uiState.errorMessage ?: "Error desconocido",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Button(onClick = { viewModel.retryConnection() }) {
                                Text("Reintentar")
                            }
                            OutlinedButton(onClick = { viewModel.startScan(context) }) {
                                Text("Escanear de nuevo")
                            }
                        }
                    }
                    else -> {
                        Button(onClick = { viewModel.startScan(context) }) {
                            Text("Escanear código QR")
                        }
                    }
                }
            }
        }
    }
}
