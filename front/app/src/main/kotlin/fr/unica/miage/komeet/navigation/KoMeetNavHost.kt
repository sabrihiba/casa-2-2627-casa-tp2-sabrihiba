
package fr.unica.miage.komeet.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import fr.unica.miage.komeet.ui.auth.LoginScreen
import fr.unica.miage.komeet.ui.auth.LoginViewModel
import fr.unica.miage.komeet.ui.auth.RegisterScreen
import fr.unica.miage.komeet.ui.auth.RegisterViewModel
import fr.unica.miage.komeet.ui.discovery.DiscoveryScreen
import fr.unica.miage.komeet.ui.discovery.DiscoveryViewModel
import fr.unica.miage.komeet.ui.favorites.FavoritesScreen
import fr.unica.miage.komeet.ui.favorites.FavoritesViewModel
import fr.unica.miage.komeet.ui.preferences.PreferencesScreen
import fr.unica.miage.komeet.ui.preferences.PreferencesViewModel
import fr.unica.miage.komeet.ui.profile.ProfileDetailScreen
import fr.unica.miage.komeet.ui.profile.ProfileDetailViewModel
import org.koin.androidx.compose.koinViewModel

/**
 * Hôte de navigation principal utilisant Navigation 3.
 */

@Composable
fun KoMeetNavHost(
    initialScreen: Screen = Screen.Login,
    modifier: Modifier = Modifier
) {

    val backStack = rememberNavBackStack(initialScreen)

    NavDisplay(

        backStack = backStack,

        modifier = modifier,

        entryProvider = entryProvider {

            // Écran de connexion
            entry<Screen.Login> {

                val viewModel: LoginViewModel =
                    koinViewModel()

                LoginScreen(

                    viewModel = viewModel,

                    onNavigateToRegister = {
                        backStack.add(Screen.Register)
                    },

                    onLoginSuccess = {

                        backStack.clear()

                        backStack.add(Screen.Discovery)
                    }
                )
            }

            // Écran d'inscription
            entry<Screen.Register> {

                val viewModel: RegisterViewModel =
                    koinViewModel()

                RegisterScreen(

                    viewModel = viewModel,

                    onNavigateToLogin = {

                        if (backStack.size > 1) {

                            backStack.removeAt(
                                backStack.size - 1
                            )

                        } else {

                            backStack.add(Screen.Login)
                        }
                    },

                    onRegisterSuccess = {

                        backStack.clear()

                        backStack.add(Screen.Discovery)
                    }
                )
            }

            // Écran de découverte
            entry<Screen.Discovery> {

                val viewModel: DiscoveryViewModel =
                    koinViewModel()

                DiscoveryScreen(

                    viewModel = viewModel,

                    onNavigateToFavorites = {

                        backStack.add(Screen.Favorites)
                    },

                    onNavigateToPreferences = {

                        backStack.add(Screen.Preferences)
                    },

                    onNavigateToDetail = { profileId ->

                        backStack.add(
                            Screen.ProfileDetail(profileId)
                        )
                    },

                    onLogout = {

                        backStack.clear()

                        backStack.add(Screen.Login)
                    }
                )
            }

            // Jalon 3 : Écran des favoris
            entry<Screen.Favorites> {

                val viewModel: FavoritesViewModel =
                    koinViewModel()

                FavoritesScreen(

                    viewModel = viewModel,

                    onBack = {

                        if (backStack.size > 1) {

                            backStack.removeAt(
                                backStack.size - 1
                            )
                        }
                    }
                )
            }

            // Jalon 4 : Fiche détaillée
            entry<Screen.ProfileDetail> { key ->

                val viewModel: ProfileDetailViewModel =
                    koinViewModel(
                        key = "profile-detail-${key.profileId}"
                    )

                ProfileDetailScreen(

                    profileId = key.profileId,

                    viewModel = viewModel,

                    onBack = {

                        if (backStack.size > 1) {

                            backStack.removeAt(
                                backStack.size - 1
                            )
                        }
                    }
                )
            }

            // Jalon 4 : Préférences de recherche
            entry<Screen.Preferences> {

                val viewModel: PreferencesViewModel =
                    koinViewModel()

                val discoveryViewModel: DiscoveryViewModel =
                    koinViewModel()

                PreferencesScreen(

                    viewModel = viewModel,

                    onBack = {

                        if (backStack.size > 1) {

                            backStack.removeAt(
                                backStack.size - 1
                            )
                        }
                    },

                    onPreferencesSaved = {

                        // Recharger les profils avec les nouveaux filtres
                        discoveryViewModel.loadProfiles()

                        // Revenir à l'écran de découverte
                        if (backStack.size > 1) {

                            backStack.removeAt(
                                backStack.size - 1
                            )

                        } else {

                            backStack.clear()

                            backStack.add(Screen.Discovery)
                        }
                    }
                )
            }
        }
    )
}
