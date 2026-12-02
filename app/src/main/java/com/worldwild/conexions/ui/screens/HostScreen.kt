package com.worldwild.conexions.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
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
                snackbarHostState.showSnackbar("Handshake fallido: ${hState.reason}")
            }
            else -> {}
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Crear Chat (Anfitrión)") },
                navigationIcon = {
                    TextButton(onClick = {
                        viewModel.cancelAdvertising()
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
                if (uiState.isExpired) {
                    Text(
                        text = "El código QR ha expirado (5 min)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = { viewModel.regenerateCode() }) {
                        Text("Generar nuevo código")
                    }
                } else {
                    uiState.qrBitmap?.let { bitmap ->
                        Image(
                            bitmap = bitmap,
                            contentDescription = "Código QR de Emparejamiento",
                            modifier = Modifier.size(260.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                    Text(
                        text = "Pídele a la otra persona que escanee este código",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    val statusText = when {
                        connState is ConnectionState.Advertising -> "Esperando conexión..."
                        connState is ConnectionState.Connecting -> "Conectando con el dispositivo..."
                        connState is ConnectionState.Connected && uiState.handshakeState is HandshakeState.Pending -> "Intercambiando idiomas (Handshake)..."
                        connState is ConnectionState.Connected && uiState.handshakeState is HandshakeState.Ready -> "¡Listo para chatear!"
                        uiState.handshakeState is HandshakeState.Failed -> "Error en handshake de idiomas"
                        else -> "Iniciando..."
                    }

                    Text(
                        text = "Estado: $statusText",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )

                    if (connState is ConnectionState.Error || uiState.handshakeState is HandshakeState.Failed) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(onClick = { viewModel.regenerateCode() }) {
                            Text("Reintentar")
                        }
                    }
                }
            }
        }
    }
}
