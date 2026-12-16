
package fr.unica.miage.komeet.ui.favorites

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import fr.unica.miage.komeet.data.remote.dto.ProfileDto
import fr.unica.miage.komeet.ui.theme.TinderCoral
import fr.unica.miage.komeet.ui.theme.TinderFlame
import fr.unica.miage.komeet.ui.theme.PassRed

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(
    viewModel: FavoritesViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {

    val uiState by viewModel.uiState.collectAsState()

    val snackbarHostState = remember {
        SnackbarHostState()
    }

    // Charger les favoris à l'ouverture de l'écran
    LaunchedEffect(viewModel) {
        viewModel.loadFavorites()
    }

    // Afficher les messages de confirmation ou d'erreur
    LaunchedEffect(uiState.lastActionMessage) {

        uiState.lastActionMessage?.let { message ->

            snackbarHostState.showSnackbar(message)

            viewModel.clearActionMessage()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),

        snackbarHost = {
            SnackbarHost(snackbarHostState)
        },

        topBar = {

            TopAppBar(

                title = {
                    Text(
                        text = "Mes Favoris ❤️",
                        fontWeight = FontWeight.Bold
                    )
                },

                navigationIcon = {

                    IconButton(onClick = onBack) {

                        Icon(
                            imageVector =
                                Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Retour"
                        )
                    }
                },

                actions = {

                    IconButton(
                        onClick = viewModel::loadFavorites,
                        enabled = !uiState.isLoading &&
                                uiState.removingIds.isEmpty()
                    ) {

                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Actualiser"
                        )
                    }
                }
            )
        }

    ) { innerPadding ->

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),

            contentAlignment = Alignment.Center
        ) {

            when {

                // Chargement des favoris
                uiState.isLoading -> {

                    CircularProgressIndicator(
                        color = TinderFlame
                    )
                }

                // Erreur de chargement
                uiState.errorMessage != null -> {

                    Column(
                        horizontalAlignment =
                            Alignment.CenterHorizontally,

                        verticalArrangement = Arrangement.Center
                    ) {

                        Text(
                            text = uiState.errorMessage ?: "Erreur",
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center
                        )

                        Spacer(
                            modifier = Modifier.height(16.dp)
                        )

                        Button(
                            onClick = viewModel::loadFavorites
                        ) {

                            Text("Réessayer")
                        }
                    }
                }

                // Aucun favori
                uiState.favorites.isEmpty() -> {

                    Column(
                        horizontalAlignment =
                            Alignment.CenterHorizontally,

                        verticalArrangement = Arrangement.Center
                    ) {

                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = null,
                            tint = TinderFlame,
                            modifier = Modifier.size(72.dp)
                        )

                        Spacer(
                            modifier = Modifier.height(16.dp)
                        )

                        Text(
                            text = "Aucun favori pour le moment",
                            style =
                                MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )

                        Spacer(
                            modifier = Modifier.height(8.dp)
                        )

                        Text(
                            text = "Likez des profils pour les retrouver ici.",
                            style =
                                MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center
                        )

                        Spacer(
                            modifier = Modifier.height(24.dp)
                        )

                        Button(onClick = onBack) {

                            Text("Découvrir des profils")
                        }
                    }
                }

                // Affichage de la grille des favoris
                else -> {

                    Column(
                        modifier = Modifier.fillMaxSize()
                    ) {

                        Text(
                            text = "${uiState.favorites.size} profil(s) favori(s)",
                            style =
                                MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TinderFlame,
                            modifier = Modifier.padding(
                                bottom = 16.dp
                            )
                        )

                        LazyVerticalGrid(

                            columns = GridCells.Fixed(2),

                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),

                            contentPadding = PaddingValues(
                                bottom = 16.dp
                            ),

                            horizontalArrangement =
                                Arrangement.spacedBy(12.dp),

                            verticalArrangement =
                                Arrangement.spacedBy(12.dp)

                        ) {

                            items(
                                items = uiState.favorites,
                                key = { profile -> profile.id }
                            ) { profile ->

                                FavoriteCard(

                                    profile = profile,

                                    isRemoving =
                                        profile.id in uiState.removingIds,

                                    onRemove = {

                                        viewModel.removeFavorite(
                                            profile.id
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}


// Carte d'un profil favori
@Composable
fun FavoriteCard(
    profile: ProfileDto,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    isRemoving: Boolean = false
) {

    Card(
        modifier = modifier.fillMaxWidth(),

        shape = RoundedCornerShape(16.dp),

        elevation = CardDefaults.cardElevation(
            defaultElevation = 4.dp
        ),

        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {

        Column {

            // Photo du profil
            AsyncImage(

                model = profile.pictureUrl,

                contentDescription =
                    "${profile.firstName} ${profile.lastName}",

                contentScale = ContentScale.Crop,

                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(
                        RoundedCornerShape(
                            topStart = 16.dp,
                            topEnd = 16.dp
                        )
                    )
            )

            Column(
                modifier = Modifier.padding(12.dp)
            ) {

                // Nom et prénom
                Text(
                    text = "${profile.firstName} ${profile.lastName}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(
                    modifier = Modifier.height(4.dp)
                )

                // Âge
                Text(
                    text = "${profile.age} ans",
                    style = MaterialTheme.typography.bodyMedium
                )

                Spacer(
                    modifier = Modifier.height(8.dp)
                )

                // Ville
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = TinderCoral,
                        modifier = Modifier.size(16.dp)
                    )

                    Spacer(
                        modifier = Modifier.size(4.dp)
                    )

                    Text(
                        text = profile.location.city,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(
                    modifier = Modifier.height(8.dp)
                )

                // Bouton de suppression
                Row(
                    modifier = Modifier.fillMaxWidth(),

                    horizontalArrangement = Arrangement.End,

                    verticalAlignment = Alignment.CenterVertically
                ) {

                    if (isRemoving) {

                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.dp,
                            color = TinderFlame
                        )

                    } else {

                        IconButton(
                            onClick = onRemove
                        ) {

                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription =
                                    "Supprimer ${profile.firstName} des favoris",
                                tint = PassRed
                            )
                        }
                    }
                }
            }
        }
    }
}
