package fr.unica.miage.komeet.ui.favorites

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.unica.miage.komeet.data.remote.dto.ProfileDto
import fr.unica.miage.komeet.ui.components.CharacterBadge
import fr.unica.miage.komeet.ui.components.CharacterPortrait

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(
    viewModel: FavoritesViewModel,
    onDiscover: () -> Unit,
    onChat: (String) -> Unit,
    onDetails: (String) -> Unit
) {
    val ui by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) { viewModel.loadFavorites() }
    LaunchedEffect(ui.lastActionMessage) {
        ui.lastActionMessage?.let {
            snackbar.showSnackbar(it)
            viewModel.clearActionMessage()
        }
    }
    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Favoris") }, actions = {
                IconButton(onClick = viewModel::loadFavorites, enabled = !ui.isLoading && ui.removingIds.isEmpty()) {
                    Icon(Icons.Outlined.Refresh, "Actualiser les favoris")
                }
            })
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
            val error = ui.errorMessage
            when {
                error != null -> Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(error, color = MaterialTheme.colorScheme.error)
                    TextButton(viewModel::loadFavorites) { Text("Réessayer") }
                }
                ui.isLoading && ui.favorites.isEmpty() -> CircularProgressIndicator()
                ui.favorites.isEmpty() -> Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Aucun favori", style = MaterialTheme.typography.headlineSmall)
                    Text("Ajoutez un personnage pour pouvoir lui écrire.", Modifier.padding(vertical = 12.dp))
                    Button(onDiscover) { Text("Découvrir les personnages") }
                }
                else -> LazyVerticalGrid(
                    columns = GridCells.Adaptive(166.dp),
                    modifier = Modifier.widthIn(max = 900.dp).fillMaxSize(),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(ui.favorites, key = { it.id }) { profile ->
                        FavoriteCard(
                            profile,
                            removing = profile.id in ui.removingIds,
                            onChat = { onChat(profile.id) },
                            onDetails = { onDetails(profile.id) },
                            onRemove = { viewModel.removeFavorite(profile.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FavoriteCard(profile: ProfileDto, removing: Boolean, onChat: () -> Unit, onDetails: () -> Unit, onRemove: () -> Unit) {
    ElevatedCard(colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Box(Modifier.fillMaxWidth().clickable(onClickLabel = "Voir le profil", onClick = onDetails)) {
            CharacterPortrait(profile, Modifier.fillMaxWidth().aspectRatio(1.10f))
            Surface(
                modifier = Modifier.align(Alignment.TopStart).padding(8.dp).clip(RoundedCornerShape(50)),
                color = MaterialTheme.colorScheme.secondaryContainer
            ) { CharacterBadge(Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) }
        }
        Column(Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text("${profile.firstName} ${profile.lastName}", style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text("${profile.age} ans · ${profile.location.city}", style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onChat,
                    enabled = !removing,
                    contentPadding = PaddingValues(horizontal = 7.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.ChatBubbleOutline, null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Discuter", maxLines = 1)
                }
                IconButton(onClick = onRemove, enabled = !removing) {
                    Icon(Icons.Outlined.DeleteOutline, "Retirer ${profile.firstName} des favoris")
                }
            }
        }
    }
}
