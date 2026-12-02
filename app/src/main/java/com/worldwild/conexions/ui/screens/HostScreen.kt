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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HostScreen(
    onNavigateBack: () -> Unit,
    onNavigateToChat: () -> Unit,
    viewModel: HostViewModel
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val connState by viewModel.connectionState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(connState) {
        when (connState) {
            is ConnectionState.Connected -> {
                onNavigateToChat()
            }
            is ConnectionState.Error -> {
                snackbarHostState.showSnackbar((connState as ConnectionState.Error).message)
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

                    val statusText = when (connState) {
                        is ConnectionState.Advertising -> "Esperando conexión..."
                        is ConnectionState.Connecting -> "Conectando con el dispositivo..."
                        is ConnectionState.Connected -> "¡Conectado!"
                        is ConnectionState.Error -> "Error de conexión"
                        else -> "Iniciando..."
                    }

                    Text(
                        text = "Estado: $statusText",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )

                    if (connState is ConnectionState.Error) {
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
