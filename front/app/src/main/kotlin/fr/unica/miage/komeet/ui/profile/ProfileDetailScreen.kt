package fr.unica.miage.komeet.ui.profile

import android.content.Intent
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.Surface
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import fr.unica.miage.komeet.data.remote.dto.ProfileDto
import fr.unica.miage.komeet.ui.theme.LikeGreen
import fr.unica.miage.komeet.ui.theme.TinderCoral
import fr.unica.miage.komeet.ui.theme.TinderFlame

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileDetailScreen(
    profileId: String,
    viewModel: ProfileDetailViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {

    val uiState by viewModel.uiState.collectAsState()

    val context = LocalContext.current

    val snackbarHostState = remember {
        SnackbarHostState()
    }

    // Charger le profil à l'ouverture de l'écran
    LaunchedEffect(profileId) {
        viewModel.loadProfile(profileId)
    }

    // Afficher les messages de confirmation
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
                        text = "Détail du Profil",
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
                }
            )
        }

    ) { innerPadding ->

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),

            contentAlignment = Alignment.Center
        ) {

            when {

                // Chargement
                uiState.isLoading -> {

                    CircularProgressIndicator(
                        color = TinderFlame
                    )
                }

                // Gestion des erreurs
                uiState.errorMessage != null -> {

                    Column(
                        modifier = Modifier.padding(24.dp),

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
                            onClick = {
                                viewModel.loadProfile(profileId)
                            }
                        ) {
                            Text("Réessayer")
                        }
                    }
                }

                // Affichage du profil
                uiState.profile != null -> {

                    val profile = uiState.profile!!

                    ProfileDetailContent(

                        profile = profile,

                        isLiking = uiState.isLiking,

                        isLiked = uiState.isLiked,

                        onLike = viewModel::likeProfile,

                        onShare = {

                            val shareText =
                                "Découvrez ${profile.firstName} " +
                                        "${profile.lastName}, " +
                                        "${profile.age} ans, " +
                                        "de ${profile.location.city} " +
                                        "sur KoMeet, un personnage virtuel !"

                            val intent = Intent(
                                Intent.ACTION_SEND
                            ).apply {

                                type = "text/plain"

                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    shareText
                                )
                            }

                            context.startActivity(
                                Intent.createChooser(
                                    intent,
                                    "Partager le profil"
                                )
                            )
                        },

                        onBack = onBack
                    )
                }

                else -> {

                    Text("Profil introuvable")
                }
            }
        }
    }
}


// Contenu de la fiche détaillée
@Composable
fun ProfileDetailContent(
    profile: ProfileDto,
    isLiking: Boolean,
    isLiked: Boolean,
    onLike: () -> Unit,
    onShare: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {

    val location = profile.location

    val streetAddress = listOfNotNull(
        location.streetNumber?.toString(),
        location.streetName
    ).joinToString(" ").ifBlank {
        "Non renseignée"
    }

    val gender = when (profile.gender?.lowercase()) {

        "male" -> "Homme"

        "female" -> "Femme"

        else -> profile.gender ?: "Non renseigné"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),

        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        // Grande photo du profil
        AsyncImage(

            model = profile.pictureUrl,

            contentDescription =
                "${profile.firstName} ${profile.lastName}",

            contentScale = ContentScale.Crop,

            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
                .clip(RoundedCornerShape(24.dp))
        )

        Spacer(
            modifier = Modifier.height(20.dp)
        )

        // Nom et prénom
        Text(
            text = "${profile.firstName} ${profile.lastName}",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center
        )

        Spacer(
            modifier = Modifier.height(6.dp)
        )

        // Âge
        Text(
            text = "${profile.age} ans",
            style = MaterialTheme.typography.titleLarge,
            color = TinderFlame
        )

        Spacer(
            modifier = Modifier.height(8.dp)
        )

        // Localisation
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {

            Icon(
                imageVector = Icons.Default.LocationOn,
                contentDescription = null,
                tint = TinderCoral
            )

            Spacer(
                modifier = Modifier.size(6.dp)
            )

            Text(
                text = "${location.city}, ${location.country}",
                style = MaterialTheme.typography.bodyLarge
            )
        }

        Spacer(
            modifier = Modifier.height(24.dp)
        )

        CharacterDetailsCard(profile)

        Spacer(modifier = Modifier.height(20.dp))

        // Informations personnelles
        Card(
            modifier = Modifier.fillMaxWidth(),

            shape = RoundedCornerShape(16.dp),

            elevation = CardDefaults.cardElevation(
                defaultElevation = 4.dp
            ),

            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {

            Column(
                modifier = Modifier.padding(20.dp)
            ) {

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = TinderFlame
                    )

                    Spacer(
                        modifier = Modifier.size(8.dp)
                    )

                    Text(
                        text = "Informations personnelles",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(
                    modifier = Modifier.height(16.dp)
                )

                DetailInfoRow(
                    label = "Prénom",
                    value = profile.firstName
                )

                DetailInfoRow(
                    label = "Nom",
                    value = profile.lastName
                )

                DetailInfoRow(
                    label = "Âge",
                    value = "${profile.age} ans"
                )

                DetailInfoRow(
                    label = "Genre",
                    value = gender
                )

                DetailInfoRow(
                    label = "Email",
                    value = profile.email ?: "Non renseigné"
                )

                DetailInfoRow(
                    label = "Téléphone",
                    value = profile.phone ?: "Non renseigné"
                )
            }
        }

        Spacer(
            modifier = Modifier.height(20.dp)
        )

        // Adresse postale complète
        Card(
            modifier = Modifier.fillMaxWidth(),

            shape = RoundedCornerShape(16.dp),

            elevation = CardDefaults.cardElevation(
                defaultElevation = 4.dp
            ),

            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {

            Column(
                modifier = Modifier.padding(20.dp)
            ) {

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = TinderFlame
                    )

                    Spacer(
                        modifier = Modifier.size(8.dp)
                    )

                    Text(
                        text = "Adresse postale",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(
                    modifier = Modifier.height(16.dp)
                )

                DetailInfoRow(
                    label = "Rue",
                    value = streetAddress
                )

                DetailInfoRow(
                    label = "Ville",
                    value = location.city
                )

                DetailInfoRow(
                    label = "Département",
                    value = location.department
                        ?: "Non renseigné"
                )

                DetailInfoRow(
                    label = "Code postal",
                    value = location.postcode
                        ?: "Non renseigné"
                )

                DetailInfoRow(
                    label = "Pays",
                    value = location.country
                )
            }
        }

        Spacer(
            modifier = Modifier.height(24.dp)
        )

        // Bouton Liker
        Button(

            onClick = onLike,

            enabled = !isLiking && !isLiked,

            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),

            shape = RoundedCornerShape(16.dp),

            colors = ButtonDefaults.buttonColors(
                containerColor = LikeGreen,
                contentColor = Color.White
            )
        ) {

            if (isLiking) {

                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    color = Color.White,
                    strokeWidth = 2.dp
                )

            } else {

                Icon(
                    imageVector = Icons.Default.Favorite,
                    contentDescription = null
                )

                Spacer(
                    modifier = Modifier.size(8.dp)
                )

                Text(
                    text = if (isLiked) {
                        "Ajouté aux favoris"
                    } else {
                        "Liker ce profil"
                    },
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(
            modifier = Modifier.height(12.dp)
        )

        // Bouton Partager
        OutlinedButton(

            onClick = onShare,

            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),

            shape = RoundedCornerShape(16.dp)
        ) {

            Icon(
                imageVector = Icons.Default.Share,
                contentDescription = null
            )

            Spacer(
                modifier = Modifier.size(8.dp)
            )

            Text("Partager le profil")
        }

        Spacer(
            modifier = Modifier.height(12.dp)
        )

        // Bouton Retour
        OutlinedButton(

            onClick = onBack,

            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),

            shape = RoundedCornerShape(16.dp)
        ) {

            Icon(
                imageVector =
                    Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = null
            )

            Spacer(
                modifier = Modifier.size(8.dp)
            )

            Text("Retour")
        }

        Spacer(
            modifier = Modifier.height(24.dp)
        )
    }
}


// Composant réutilisable pour afficher une information
@Composable
fun DetailInfoRow(
    label: String,
    value: String
) {

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {

        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface
                .copy(alpha = 0.6f)
        )

        Spacer(
            modifier = Modifier.height(4.dp)
        )

        Text(
            text = value.ifBlank { "Non renseigné" },
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium
        )
    }

    HorizontalDivider(
        color = MaterialTheme.colorScheme.onSurface
            .copy(alpha = 0.08f)
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CharacterDetailsCard(profile: ProfileDto) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(50)
            ) {
                Text(
                    text = "Personnage virtuel · IA",
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text(
                text = "À propos de moi",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = profile.biography?.takeIf { it.isNotBlank() }
                    ?: "Biographie non disponible.",
                style = MaterialTheme.typography.bodyLarge
            )
            HorizontalDivider()
            CharacterField("Personnalité", profile.personality)
            CharacterField("Activité", profile.occupation)
            val interests = profile.interests.orEmpty()
                .split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
            Text(
                text = "Centres d’intérêt",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            if (interests.isEmpty()) {
                Text("Non renseignés", style = MaterialTheme.typography.bodyMedium)
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    interests.forEach { interest ->
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = interest.replaceFirstChar { it.uppercase() },
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
            CharacterField("Style de conversation", profile.conversationStyle)
        }
    }
}

@Composable
private fun CharacterField(label: String, value: String?) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = value?.takeIf { it.isNotBlank() } ?: "Non renseigné",
            style = MaterialTheme.typography.bodyMedium
        )
    }
}
