package fr.unica.miage.komeet.ui.chat

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.unica.miage.komeet.data.remote.dto.ChatMessageDto
import fr.unica.miage.komeet.ui.components.CharacterBadge
import fr.unica.miage.komeet.ui.components.CharacterPortrait
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(viewModel: ChatViewModel, onBack: () -> Unit) {
    val ui by viewModel.uiState.collectAsStateWithLifecycle()
    val list = rememberLazyListState()
    var confirmDelete by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(ui.messages.lastOrNull()?.id, ui.active == ChatAction.Send) {
        if (ui.messages.isNotEmpty() || ui.active == ChatAction.Send) list.scrollToItem(0)
    }

    Scaffold(
        modifier = Modifier.fillMaxSize().imePadding(),
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ui.profile?.let { CharacterPortrait(it, Modifier.size(42.dp).clip(CircleShape)) }
                        Column {
                            Text(ui.profile?.firstName ?: "Conversation", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            CharacterBadge()
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Retour") }
                },
                actions = {
                    IconButton(
                        onClick = { confirmDelete = true },
                        enabled = ui.messages.isNotEmpty() && ui.active == null
                    ) {
                        Icon(Icons.Outlined.DeleteOutline, "Supprimer la conversation")
                    }
                }
            )
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding), contentAlignment = Alignment.TopCenter) {
            Column(Modifier.widthIn(max = 700.dp).fillMaxSize()) {
                if (ui.active == ChatAction.Load || ui.active == ChatAction.Delete) LinearProgressIndicator(Modifier.fillMaxWidth())

                if (ui.ready && ui.messages.isEmpty() && ui.active != ChatAction.Send) {
                    Box(Modifier.weight(1f).fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text(
                            "Dites bonjour à ${ui.profile?.firstName.orEmpty()} pour lancer la conversation.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        state = list,
                        reverseLayout = true,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (ui.active == ChatAction.Send) {
                            item("typing") {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                                    Text("${ui.profile?.firstName.orEmpty()} rédige sa réponse…", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                        items(ui.messages.asReversed(), key = { it.id }) { MessageBubble(it) }
                        if (ui.beforeId != null) {
                            item("older") {
                                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                    TextButton(viewModel::loadOlder, enabled = ui.active == null) {
                                        Text(if (ui.active == ChatAction.Older) "Chargement…" else "Messages précédents")
                                    }
                                }
                            }
                        }
                    }
                }

                ui.failure?.let { error ->
                    Surface(color = MaterialTheme.colorScheme.errorContainer, shape = MaterialTheme.shapes.medium, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                        Row(Modifier.fillMaxWidth().padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(error.message, Modifier.weight(1f), color = MaterialTheme.colorScheme.onErrorContainer)
                            TextButton(viewModel::retry) { Text("Réessayer") }
                        }
                    }
                }

                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = ui.draft,
                        onValueChange = viewModel::editDraft,
                        label = { Text("Votre message") },
                        modifier = Modifier.weight(1f),
                        enabled = ui.ready && ui.active != ChatAction.Send && ui.active != ChatAction.Delete,
                        shape = RoundedCornerShape(22.dp),
                        maxLines = 4,
                        isError = ui.draft.length > CHAT_MESSAGE_LIMIT,
                        supportingText = if (ui.draft.length > CHAT_MESSAGE_LIMIT) {
                            { Text("Limite de 2 000 caractères") }
                        } else null
                    )
                    FilledIconButton(
                        onClick = viewModel::send,
                        enabled = ui.ready && ui.active == null && ui.draft.isNotBlank() && ui.draft.length <= CHAT_MESSAGE_LIMIT,
                        modifier = Modifier.size(50.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, "Envoyer")
                    }
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Supprimer la conversation ?") },
            text = { Text("Tous les messages échangés avec ce personnage seront effacés.") },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; viewModel.delete() }) { Text("Supprimer") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Annuler") } }
        )
    }
}

private val timeFormat = DateTimeFormatter.ofPattern("HH:mm")

@Composable
private fun MessageBubble(message: ChatMessageDto) {
    val fromUser = message.role == "USER"
    val colors = MaterialTheme.colorScheme
    val time = remember(message.createdAt) {
        runCatching { Instant.parse(message.createdAt).atZone(ZoneId.systemDefault()).format(timeFormat) }.getOrNull()
    }
    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = if (fromUser) Alignment.CenterEnd else Alignment.CenterStart) {
        Surface(
            modifier = Modifier.widthIn(max = maxWidth * 0.84f),
            color = if (fromUser) colors.primaryContainer else colors.surfaceVariant,
            contentColor = if (fromUser) colors.onPrimaryContainer else colors.onSurfaceVariant,
            shape = RoundedCornerShape(20.dp, 20.dp, if (fromUser) 6.dp else 20.dp, if (fromUser) 20.dp else 6.dp)
        ) {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Text(message.content, style = MaterialTheme.typography.bodyMedium)
                time?.let {
                    Text(it, Modifier.align(Alignment.End).padding(top = 4.dp), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
