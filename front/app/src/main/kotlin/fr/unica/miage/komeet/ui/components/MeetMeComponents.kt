package fr.unica.miage.komeet.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import fr.unica.miage.komeet.BuildConfig
import fr.unica.miage.komeet.R
import fr.unica.miage.komeet.data.remote.dto.ProfileDto

@Composable
fun MeetMeLogo(modifier: Modifier = Modifier.size(48.dp)) {
    Image(painterResource(R.drawable.meetme_mark), contentDescription = null, modifier = modifier)
}

@Composable
fun CharacterBadge(modifier: Modifier = Modifier) {
    Text(
        "Personnage IA",
        modifier = modifier,
        color = MaterialTheme.colorScheme.onSecondaryContainer,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold
    )
}

@Composable
fun CharacterPortrait(profile: ProfileDto, modifier: Modifier = Modifier) {
    val candidate = profile.pictureUrl
    val model = when {
        candidate.startsWith("/portraits/") -> BuildConfig.API_BASE_URL + candidate
        candidate.startsWith("https://") -> candidate
        else -> null
    }
    Box(modifier.background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
        Text(
            (profile.firstName.take(1) + profile.lastName.take(1)).uppercase(),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)
        )
        AsyncImage(
            model = model,
            contentDescription = "Portrait de ${profile.firstName}",
            modifier = Modifier.matchParentSize(),
            contentScale = ContentScale.Crop
        )
    }
}
