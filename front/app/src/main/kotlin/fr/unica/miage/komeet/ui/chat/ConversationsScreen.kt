package fr.unica.miage.komeet.ui.chat

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.unica.miage.komeet.ui.components.CharacterBadge
import fr.unica.miage.komeet.ui.components.CharacterPortrait

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConversationsScreen(viewModel: ConversationsViewModel, onChat: (String) -> Unit, onFavorites: () -> Unit) {
    val ui by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.refresh() }
    Scaffold(topBar = {
        TopAppBar(
            title = { Text("Messages") },
            actions = {
                IconButton(viewModel::refresh, enabled = !ui.loading) {
                    Icon(Icons.Default.Refresh, "Actualiser les messages")
                }
            }
        )
    }) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                Modifier.widthIn(max = 700.dp).fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (ui.loading) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
                ui.error?.let { error ->
                    item {
                        Text(error, color = MaterialTheme.colorScheme.error)
                        TextButton(viewModel::retry) { Text("Réessayer") }
                    }
                }
                if (!ui.loading && ui.error == null && ui.items.isEmpty()) {
                    item {
                        Text("Aucune conversation", style = MaterialTheme.typography.headlineSmall)
                        Text("Choisissez un personnage dans vos favoris pour commencer.", Modifier.padding(vertical = 10.dp))
                        Button(onFavorites) { Text("Ouvrir les favoris") }
                    }
                }
                items(ui.items, key = { it.profile.id }) { entry ->
                    val profile = entry.profile
                    Card(Modifier.fillMaxWidth().clickable { onChat(profile.id) }) {
                        ListItem(
                            colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            headlineContent = { Text(profile.firstName + " " + profile.lastName) },
                            supportingContent = {
                                Text(entry.lastMessage.content, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            },
                            leadingContent = { CharacterPortrait(profile, Modifier.size(52.dp).clip(CircleShape)) },
                            overlineContent = { CharacterBadge() }
                        )
                    }
                }
                if (ui.beforeId != null) {
                    item { TextButton(viewModel::loadMore, enabled = !ui.loading) { Text("Afficher la suite") } }
                }
            }
        }
    }
}
