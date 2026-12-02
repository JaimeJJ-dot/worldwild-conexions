package com.worldwild.conexions.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.worldwild.conexions.data.model.ChatMessage
import com.worldwild.conexions.data.model.MessageStatus
import com.worldwild.conexions.data.model.TranslationStatus

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    onNavigateBack: () -> Unit,
    viewModel: ChatViewModel
) {
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val isConnected by viewModel.isConnected.collectAsStateWithLifecycle()
    val systemMessage by viewModel.systemMessage.collectAsStateWithLifecycle()
    val showOriginals by viewModel.showOriginals.collectAsStateWithLifecycle()

    var textInput by remember { mutableStateOf("") }
    var showMenu by remember { mutableStateOf(false) }
    var showExitDialog by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()

    BackHandler {
        showExitDialog = true
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text("¿Salir del chat?") },
            text = { Text("Se perderá la conversación y se desconectará del par.") },
            confirmButton = {
                TextButton(onClick = {
                    showExitDialog = false
                    viewModel.disconnectAndLeave(onNavigateBack)
                }) {
                    Text("Salir")
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(remember { SnackbarHostState() }) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(viewModel.peerName)
                        Text(
                            text = "${viewModel.localLanguage.uppercase()} → ${viewModel.peerLanguage.uppercase()} • ${if (isConnected) "Conectado" else "Desconectado"}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showMenu = !showMenu },
                        modifier = Modifier
                            .size(48.dp)
                            .semantics { contentDescription = "Menú de opciones" }
                    ) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Menú")
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(if (showOriginals) "Ocultar originales siempre" else "Mostrar siempre originales") },
                            onClick = {
                                viewModel.toggleShowOriginals()
                                showMenu = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Desconectar y salir") },
                            onClick = {
                                showMenu = false
                                viewModel.disconnectAndLeave(onNavigateBack)
                            }
                        )
                    }
                }
            )
        },
        bottomBar = {
            Column(modifier = Modifier.imePadding()) {
                systemMessage?.let { sysMsg ->
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = sysMsg,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(8.dp),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                Surface(
                    tonalElevation = 3.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = textInput,
                                onValueChange = { if (it.length <= 1000) textInput = it },
                                placeholder = { Text("Escribe un mensaje...") },
                                enabled = isConnected,
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp),
                                maxLines = 4
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    if (textInput.isNotBlank()) {
                                        viewModel.sendMessage(textInput)
                                        textInput = ""
                                    }
                                },
                                enabled = isConnected && textInput.isNotBlank(),
                                modifier = Modifier
                                    .size(48.dp)
                                    .semantics { contentDescription = "Enviar mensaje" }
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Enviar")
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.End,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp, end = 4.dp)
                        ) {
                            Text(
                                text = "${textInput.length}/1000",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (textInput.length > 1000) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            color = MaterialTheme.colorScheme.background
        ) {
            val reversedMessages = remember(messages) { messages.reversed() }

            LazyColumn(
                state = listState,
                reverseLayout = true,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(reversedMessages, key = { it.id }) { message ->
                    MessageBubble(
                        message = message,
                        showOriginals = showOriginals,
                        onRetryTranslation = { viewModel.retryTranslation(message.id) }
                    )
                }
            }
        }
    }
}

@Composable
fun MessageBubble(
    message: ChatMessage,
    showOriginals: Boolean,
    onRetryTranslation: () -> Unit
) {
    var expandedOriginal by remember { mutableStateOf(false) }

    val bubbleColor = if (message.isMine) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.secondaryContainer
    }

    val alignment = if (message.isMine) Alignment.End else Alignment.Start

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = alignment
    ) {
        Surface(
            color = bubbleColor,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .widthIn(max = 300.dp)
                .clickable(enabled = !message.isMine) {
                    expandedOriginal = !expandedOriginal
                }
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                if (message.isMine) {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                } else {
                    when (message.translationStatus) {
                        TranslationStatus.Pending -> {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Traduciendo...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                        TranslationStatus.Done -> {
                            Text(
                                text = message.translatedText ?: message.text,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                        TranslationStatus.Failed -> {
                            Text(
                                text = message.text,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            TextButton(
                                onClick = onRetryTranslation,
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text("Error al traducir. Reintentar")
                            }
                        }
                        TranslationStatus.NotNeeded -> {
                            Text(
                                text = message.text,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }

                    if ((showOriginals || expandedOriginal) && message.translationStatus == TranslationStatus.Done) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Original: ${message.text}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.7f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    if (message.isMine) {
                        val icon = when (message.status) {
                            MessageStatus.Sending -> Icons.Default.Refresh
                            MessageStatus.Sent -> Icons.Default.Check
                            MessageStatus.Delivered -> Icons.Default.Done
                            MessageStatus.Failed -> Icons.Default.Warning
                        }
                        Icon(
                            imageVector = icon,
                            contentDescription = message.status.name,
                            modifier = Modifier.size(14.dp),
                            tint = if (message.status == MessageStatus.Failed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Text(
                        text = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date(message.sentAtMillis)),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (message.isMine) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f) else MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.7f)
                    )
                }
            }
        }
    }
}
