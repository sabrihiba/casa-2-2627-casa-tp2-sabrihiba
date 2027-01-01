package fr.unica.miage.komeet.ui.preferences

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import fr.unica.miage.komeet.ui.components.MeetMeLogo
import fr.unica.miage.komeet.data.local.Appearance
import fr.unica.miage.komeet.data.local.AppearanceStore
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.koinInject
import kotlinx.coroutines.launch
import java.io.IOException

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PreferencesScreen(
    viewModel: PreferencesViewModel,
    onLogout: () -> Unit,
    onPreferencesSaved: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()

    val snackbarHostState = remember {
        SnackbarHostState()
    }

    LaunchedEffect(viewModel) {
        viewModel.loadPreferences()
    }

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearError()
        }
    }

    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) {
            viewModel.clearSavedState()
            onPreferencesSaved()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,

        snackbarHost = {
            SnackbarHost(snackbarHostState)
        },

        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Profil et préférences",
                        fontWeight = FontWeight.ExtraBold
                    )
                },
                actions = {
                    IconButton(
                        onClick = onLogout,
                        enabled = !uiState.isSaving
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = "Déconnexion"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) content@{
            AppearanceSection(snackbarHostState)

            if (uiState.isLoading) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
                return@content
            }

            // En-tête avec dégradé

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF452282), Color(0xFF752454))
                        )
                    )
                    .padding(24.dp),

                verticalArrangement =
                    Arrangement.spacedBy(12.dp)
            ) {

                MeetMeLogo(Modifier.size(38.dp))

                Text(
                    text = "Vos préférences",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )

                Text(
                    text = "Choisissez les personnages que vous souhaitez découvrir.",
                    color = Color.White.copy(alpha = 0.9f),
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            // Préférence de genre

            PreferenceSection(
                title = "Je souhaite rencontrer",
                subtitle = "Choisissez les profils à découvrir."
            ) {

                GenderOption(
                    title = "Tout le monde",
                    subtitle = "Découvrir tous les profils",
                    selected = uiState.gender == null,
                    enabled = !uiState.isSaving,
                    onClick = {
                        viewModel.updateGender(null)
                    }
                )

                GenderOption(
                    title = "Femmes",
                    subtitle = "Uniquement les profils féminins",
                    selected = uiState.gender == "female",
                    enabled = !uiState.isSaving,
                    onClick = {
                        viewModel.updateGender("female")
                    }
                )

                GenderOption(
                    title = "Hommes",
                    subtitle = "Uniquement les profils masculins",
                    selected = uiState.gender == "male",
                    enabled = !uiState.isSaving,
                    onClick = {
                        viewModel.updateGender("male")
                    }
                )
            }

            // Tranche d'âge

            PreferenceSection(
                title = "Tranche d'âge",
                subtitle = "Définissez votre intervalle préféré."
            ) {

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement =
                        Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    Text("Âge recherché")

                    Text(
                        text = "${uiState.minAge} - ${uiState.maxAge} ans",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }

                RangeSlider(
                    value = uiState.minAge.toFloat()..
                            uiState.maxAge.toFloat(),

                    onValueChange = { range ->
                        viewModel.updateAgeRange(
                            range.start.roundToInt(),
                            range.endInclusive.roundToInt()
                        )
                    },

                    valueRange = 18f..99f,
                    enabled = !uiState.isSaving,

                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement =
                        Arrangement.SpaceBetween
                ) {
                    Text("18 ans")
                    Text("99 ans")
                }
            }

            // Localisation

            PreferenceSection(
                title = "Localisation",
                subtitle = "Découvrez des profils selon leur pays."
            ) {

                OutlinedTextField(
                    value = uiState.country,
                    onValueChange = viewModel::updateCountry,

                    label = {
                        Text("Pays")
                    },

                    placeholder = {
                        Text("Tous les pays")
                    },

                    leadingIcon = {
                        Icon(
                            Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },

                    singleLine = true,
                    enabled = !uiState.isSaving,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Laissez ce champ vide pour afficher tous les pays.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Enregistrement

            Button(
                onClick = viewModel::savePreferences,
                enabled = !uiState.isSaving,

                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp),

                shape = RoundedCornerShape(18.dp),

                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {

                if (uiState.isSaving) {

                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = LocalContentColor.current,
                        strokeWidth = 2.dp
                    )

                } else {

                    Text(
                        text = "Enregistrer mes préférences",
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Réinitialisation

            OutlinedButton(
                onClick = viewModel::resetPreferences,
                enabled = !uiState.isSaving,

                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),

                shape = RoundedCornerShape(18.dp)
            ) {

                Icon(
                    Icons.Default.Refresh,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )

                Spacer(Modifier.width(8.dp))

                Text(
                    text = "Réinitialiser les filtres",
                    color = MaterialTheme.colorScheme.primary
                )
            }

            TextButton(
                onClick = viewModel::loadPreferences,
                enabled = !uiState.isSaving,
                modifier = Modifier.align(
                    Alignment.CenterHorizontally
                )
            ) {
                Text("Recharger les préférences")
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun AppearanceSection(snackbar: SnackbarHostState) {
    val store = koinInject<AppearanceStore>()
    val appearance by store.appearance.collectAsStateWithLifecycle(initialValue = Appearance.SYSTEM)
    val scope = rememberCoroutineScope()
    val options = listOf(
        Triple(Appearance.LIGHT, "Mode clair", Icons.Outlined.LightMode),
        Triple(Appearance.DARK, "Mode sombre", Icons.Outlined.DarkMode),
        Triple(Appearance.SYSTEM, "Suivre le système", Icons.Outlined.Smartphone)
    )

    PreferenceSection(title = "Apparence", subtitle = "Choisissez le thème de MeetMe.") {
        Column(Modifier.selectableGroup()) {
            options.forEach { (mode, label, icon) ->
                val selected = appearance == mode
                ListItem(
                    headlineContent = { Text(label) },
                    leadingContent = { Icon(icon, contentDescription = null) },
                    trailingContent = { RadioButton(selected = selected, onClick = null) },
                    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.selectable(selected = selected, role = Role.RadioButton) {
                        scope.launch {
                            try {
                                store.select(mode)
                            } catch (_: IOException) {
                                snackbar.showSnackbar("Impossible d’enregistrer votre thème.")
                            }
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun PreferenceSection(
    title: String,
    subtitle: String,
    content: @Composable ColumnScope.() -> Unit
) {

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),

        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),

        elevation = CardDefaults.cardElevation(
            defaultElevation = 2.dp
        )
    ) {

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),

            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            content()
        }
    }
}

@Composable
private fun GenderOption(
    title: String,
    subtitle: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .selectable(
                selected = selected,
                enabled = enabled,
                onClick = onClick,
                role = Role.RadioButton
            ),

        shape = RoundedCornerShape(16.dp),

        color = if (selected) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant
                .copy(alpha = 0.5f)
        }
    ) {

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),

            verticalAlignment = Alignment.CenterVertically
        ) {

            Column(
                modifier = Modifier.weight(1f)
            ) {

                Text(
                    text = title,
                    fontWeight = FontWeight.Bold,

                    color = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )

                Spacer(Modifier.height(4.dp))

                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            RadioButton(
                selected = selected,
                onClick = null,
                enabled = enabled,

                colors = RadioButtonDefaults.colors(
                    selectedColor = MaterialTheme.colorScheme.primary
                )
            )
        }
    }
}