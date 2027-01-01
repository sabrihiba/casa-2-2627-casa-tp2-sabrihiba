package fr.unica.miage.komeet.navigation

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import fr.unica.miage.komeet.data.local.SessionDataStore
import fr.unica.miage.komeet.ui.auth.LoginScreen
import fr.unica.miage.komeet.ui.auth.RegisterScreen
import fr.unica.miage.komeet.ui.chat.ChatScreen
import fr.unica.miage.komeet.ui.chat.ChatViewModel
import fr.unica.miage.komeet.ui.chat.ConversationsScreen
import fr.unica.miage.komeet.ui.discovery.DiscoveryScreen
import fr.unica.miage.komeet.ui.discovery.DiscoveryViewModel
import fr.unica.miage.komeet.ui.favorites.FavoritesScreen
import fr.unica.miage.komeet.ui.preferences.PreferencesScreen
import fr.unica.miage.komeet.ui.profile.ProfileDetailScreen
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import org.koin.core.parameter.parametersOf

class NavigationModels : ViewModel() {
    private var token: String? = null
    private var owner = newOwner()

    fun ownerFor(sessionToken: String?): ViewModelStoreOwner {
        if (token != sessionToken) {
            owner.viewModelStore.clear()
            owner = newOwner()
            token = sessionToken
        }
        return owner
    }

    override fun onCleared() {
        owner.viewModelStore.clear()
    }

    private fun newOwner() = object : ViewModelStoreOwner {
        override val viewModelStore = ViewModelStore()
    }
}

@Composable
fun KoMeetNavHost(modifier: Modifier = Modifier) {
    val store = koinInject<SessionDataStore>()
    val session by store.session.collectAsStateWithLifecycle(initialValue = null)
    val models = viewModel<NavigationModels>()
    val ready = session
    if (ready == null) {
        Box(modifier, contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    val owner = remember(ready.token) { models.ownerFor(ready.token) }
    key(owner) {
        CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
            if (ready.token.isNullOrBlank()) {
                AuthNavigation(modifier, ready.expired)
            } else {
                MainNavigation(modifier)
            }
        }
    }
}

@Composable
private fun AuthNavigation(modifier: Modifier, expired: Boolean) {
    val stack = rememberNavBackStack(Screen.Login)
    NavDisplay(
        backStack = stack,
        modifier = modifier,
        entryProvider = entryProvider {
            entry<Screen.Login> {
                LoginScreen(
                    viewModel = koinViewModel(),
                    onNavigateToRegister = { stack.add(Screen.Register) },
                    onLoginSuccess = {},
                    sessionExpired = expired
                )
            }
            entry<Screen.Register> {
                RegisterScreen(
                    viewModel = koinViewModel(),
                    onNavigateToLogin = { if (stack.size > 1) stack.removeAt(stack.lastIndex) },
                    onRegisterSuccess = {}
                )
            }
        }
    )
}

private val tabs = listOf(
    Triple(Screen.Discovery, "Découvrir", Icons.Outlined.Explore),
    Triple(Screen.Favorites, "Favoris", Icons.Outlined.FavoriteBorder),
    Triple(Screen.Messages, "Messages", Icons.Outlined.ChatBubbleOutline),
    Triple(Screen.Preferences, "Profil", Icons.Outlined.PersonOutline)
)

@Composable
private fun MainNavigation(modifier: Modifier) {
    val stack = rememberNavBackStack(Screen.Discovery)
    val discovery: DiscoveryViewModel = koinViewModel()
    val activeTab = stack.lastOrNull()
    val showTabs = tabs.any { it.first == activeTab }
    LaunchedEffect(activeTab) {
        if (activeTab == Screen.Discovery) discovery.loadProfiles()
    }
    val goBack = { if (stack.size > 1) stack.removeAt(stack.lastIndex); Unit }
    val selectTab: (Screen) -> Unit = { screen ->
        while (stack.size > 1) stack.removeAt(stack.lastIndex)
        if (screen != Screen.Discovery) stack.add(screen)
    }
    val openChat: (String) -> Unit = { stack.add(Screen.Chat(it)) }

    Column(modifier) {
        NavDisplay(
            backStack = stack,
            modifier = Modifier.weight(1f).then(
                if (showTabs) Modifier.consumeWindowInsets(WindowInsets.navigationBars) else Modifier
            ),
            entryProvider = entryProvider {
                entry<Screen.Discovery> {
                    DiscoveryScreen(discovery, onNavigateToDetail = { stack.add(Screen.ProfileDetail(it)) })
                }
                entry<Screen.Favorites> {
                    FavoritesScreen(
                        viewModel = koinViewModel(),
                        onDiscover = { selectTab(Screen.Discovery) },
                        onChat = openChat,
                        onDetails = { stack.add(Screen.ProfileDetail(it)) }
                    )
                }
                entry<Screen.Messages> {
                    ConversationsScreen(koinViewModel(), openChat, onFavorites = { selectTab(Screen.Favorites) })
                }
                entry<Screen.Chat> { route ->
                    val chat: ChatViewModel = koinViewModel(key = route.profileId) { parametersOf(route.profileId) }
                    ChatScreen(chat, goBack)
                }
                entry<Screen.ProfileDetail> { route ->
                    ProfileDetailScreen(route.profileId, koinViewModel(key = route.profileId), goBack)
                }
                entry<Screen.Preferences> {
                    PreferencesScreen(
                        viewModel = koinViewModel(),
                        onLogout = { discovery.logout {} },
                        onPreferencesSaved = { selectTab(Screen.Discovery) }
                    )
                }
            }
        )
        if (showTabs) {
            NavigationBar {
                tabs.forEach { (screen, label, icon) ->
                    NavigationBarItem(
                        selected = activeTab == screen,
                        onClick = { if (activeTab != screen) selectTab(screen) },
                        icon = { Icon(icon, null) },
                        label = { Text(label, maxLines = 1) }
                    )
                }
            }
        }
    }
}
