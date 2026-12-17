package fr.unica.miage.komeet.ui.discovery

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import fr.unica.miage.komeet.data.remote.dto.ProfileDto
import fr.unica.miage.komeet.ui.theme.LikeGreen
import fr.unica.miage.komeet.ui.theme.PassRed
import fr.unica.miage.komeet.ui.theme.TinderCoral
import fr.unica.miage.komeet.ui.theme.TinderFlame
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiscoveryScreen(
    viewModel: DiscoveryViewModel,
    onNavigateToFavorites: () -> Unit,
    onNavigateToPreferences: () -> Unit,
    onNavigateToDetail: (String) -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.lastActionMessage) {
        uiState.lastActionMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = null,
                            tint = TinderFlame,
                            modifier = Modifier.size(28.dp)
                        )

                        Spacer(modifier = Modifier.size(8.dp))

                        Text(
                            text = "KoMeet",
                            fontWeight = FontWeight.ExtraBold,
                            color = TinderFlame,
                            fontSize = 24.sp
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onNavigateToFavorites
                    ) {
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = "Mes Favoris",
                            tint = TinderCoral
                        )
                    }

                    IconButton(
                        onClick = onNavigateToPreferences
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Préférences",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    IconButton(
                        onClick = { viewModel.logout(onLogout) }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = "Déconnexion",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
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

                // Chargement des profils
                uiState.isLoading -> {
                    CircularProgressIndicator(
                        color = TinderFlame
                    )
                }

                // Gestion des erreurs
                uiState.errorMessage != null -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = uiState.errorMessage ?: "Erreur",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyLarge
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Button(
                            onClick = viewModel::loadProfiles
                        ) {
                            Text("Réessayer")
                        }
                    }
                }

                // Affichage du profil courant
                uiState.currentProfile != null -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {

                        // Jalon 2 : Gestion du Swipe Tinder

                        val profile = uiState.currentProfile!!

                        var offsetX by remember(profile.id) {
                            mutableFloatStateOf(0f)
                        }

                        var offsetY by remember(profile.id) {
                            mutableFloatStateOf(0f)
                        }

                        val swipeThreshold = 300f

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .pointerInput(profile.id) {
                                    detectDragGestures(
                                        onDragEnd = {

                                            val finalOffsetX = offsetX

                                            offsetX = 0f
                                            offsetY = 0f

                                            when {
                                                finalOffsetX > swipeThreshold -> {
                                                    viewModel.likeCurrentProfile()
                                                }

                                                finalOffsetX < -swipeThreshold -> {
                                                    viewModel.passCurrentProfile()
                                                }
                                            }
                                        },

                                        onDragCancel = {
                                            offsetX = 0f
                                            offsetY = 0f
                                        },

                                        onDrag = { change, dragAmount ->
                                            change.consume()

                                            offsetX += dragAmount.x
                                            offsetY += dragAmount.y
                                        }
                                    )
                                }
                        ) {
                            ProfileCard(
                                profile = profile,
                                onCardClick = {
                                    onNavigateToDetail(profile.id)
                                },
                                swipeOffset = offsetX,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        translationX = offsetX
                                        translationY = offsetY

                                        rotationZ = (offsetX / 20f)
                                            .coerceIn(-20f, 20f)
                                    }
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Boutons d'actions rapides
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    horizontal = 24.dp,
                                    vertical = 8.dp
                                ),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {

                            // Bouton Pass
                            FloatingActionButton(
                                onClick = viewModel::passCurrentProfile,
                                containerColor = MaterialTheme.colorScheme.surface,
                                contentColor = PassRed,
                                shape = CircleShape,
                                modifier = Modifier.size(64.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Pass",
                                    modifier = Modifier.size(32.dp)
                                )
                            }

                            // Bouton Recharger
                            FloatingActionButton(
                                onClick = viewModel::loadProfiles,
                                containerColor = MaterialTheme.colorScheme.surface,
                                contentColor = MaterialTheme.colorScheme
                                    .onSurface.copy(alpha = 0.6f),
                                shape = CircleShape,
                                modifier = Modifier.size(50.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Recharger",
                                    modifier = Modifier.size(24.dp)
                                )
                            }

                            // Bouton Like
                            FloatingActionButton(
                                onClick = viewModel::likeCurrentProfile,
                                containerColor = MaterialTheme.colorScheme.surface,
                                contentColor = LikeGreen,
                                shape = CircleShape,
                                modifier = Modifier.size(64.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Favorite,
                                    contentDescription = "Like",
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                    }
                }

                // Fin de la pile de profils
                else -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "🎉 Vous avez vu tous les profils !",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "Rechargez pour revoir les profils ou ajustez vos préférences.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                                .copy(alpha = 0.7f)
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Button(
                            onClick = viewModel::loadProfiles
                        ) {
                            Text("Recharger les profils")
                        }
                    }
                }
            }
        }
    }
}


// Jalon 1 : Affichage de la carte de profil
// Jalon 2 : Indicateurs visuels LIKE et NOPE

@Composable
fun ProfileCard(
    profile: ProfileDto,
    onCardClick: () -> Unit,
    modifier: Modifier = Modifier,
    swipeOffset: Float = 0f
) {
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onCardClick),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 8.dp
        )
    ) {
        Box(
            modifier = Modifier.fillMaxSize()
        ) {

            // Photo de profil
            AsyncImage(
                model = profile.pictureUrl,
                contentDescription = "${profile.firstName} ${profile.lastName}",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            // Dégradé sombre pour assurer la lisibilité du texte
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.32f),
                                Color.Black.copy(alpha = 0.92f)
                            )
                        )
                    )
            )

            // Jalon 2 : Indicateurs LIKE et NOPE

            if (abs(swipeOffset) > 30f) {

                val isLike = swipeOffset > 0f

                val indicatorColor = if (isLike) {
                    LikeGreen
                } else {
                    PassRed
                }

                val indicatorAlpha = (abs(swipeOffset) / 300f)
                    .coerceIn(0f, 0.85f)

                Box(
                    modifier = Modifier
                        .align(
                            if (isLike) Alignment.TopStart
                            else Alignment.TopEnd
                        )
                        .padding(24.dp)
                        .graphicsLayer {
                            rotationZ = if (isLike) -15f else 15f
                        }
                        .background(
                            color = indicatorColor.copy(
                                alpha = indicatorAlpha
                            ),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .padding(
                            horizontal = 20.dp,
                            vertical = 10.dp
                        )
                ) {
                    Text(
                        text = if (isLike) "LIKE" else "NOPE",
                        color = Color.White,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }

            // Informations du profil superposées en bas
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(20.dp)
            ) {

                // Nom, prénom, âge et bouton de détails
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "${profile.firstName} ${profile.lastName}",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            text = "${profile.age} ans",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                    }

                    IconButton(
                        onClick = onCardClick
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "Voir détail",
                            tint = Color.White
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Ville et département
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = TinderCoral,
                        modifier = Modifier.size(20.dp)
                    )

                    Spacer(modifier = Modifier.size(6.dp))

                    val department = profile.location.department
                        ?.let { " ($it)" } ?: ""

                    Text(
                        text = "${profile.location.city}$department",
                        color = Color.White,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Pays
                Text(
                    text = profile.location.country,
                    color = Color.White.copy(alpha = 0.85f),
                    style = MaterialTheme.typography.bodyMedium
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Personnage virtuel · IA",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .background(
                            Color.White.copy(alpha = 0.20f),
                            RoundedCornerShape(12.dp)
                        )
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                )

                profile.personality?.takeIf { it.isNotBlank() }?.let { personality ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = personality,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                profile.occupation?.takeIf { it.isNotBlank() }?.let { occupation ->
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = occupation,
                        color = Color.White.copy(alpha = 0.85f),
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                profile.biography?.takeIf { it.isNotBlank() }?.let { biography ->
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = biography,
                        color = Color.White.copy(alpha = 0.90f),
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
