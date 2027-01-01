
package fr.unica.miage.komeet.di

import fr.unica.miage.komeet.data.local.SessionDataStore
import fr.unica.miage.komeet.data.local.AppearanceStore
import fr.unica.miage.komeet.data.repository.DiscoveryRepository
import fr.unica.miage.komeet.data.remote.KoMeetRemoteSource
import fr.unica.miage.komeet.data.remote.createKtorClient
import fr.unica.miage.komeet.data.repository.AuthRepository
import fr.unica.miage.komeet.data.repository.AuthRepositoryImpl
import fr.unica.miage.komeet.data.repository.ProfileRepository
import fr.unica.miage.komeet.data.repository.ProfileRepositoryImpl
import fr.unica.miage.komeet.data.repository.ChatRepository
import fr.unica.miage.komeet.data.repository.ChatRepositoryImpl
import fr.unica.miage.komeet.ui.chat.ChatViewModel
import fr.unica.miage.komeet.ui.chat.ConversationsViewModel
import fr.unica.miage.komeet.ui.auth.LoginViewModel
import fr.unica.miage.komeet.ui.auth.RegisterViewModel
import fr.unica.miage.komeet.ui.discovery.DiscoveryViewModel
import fr.unica.miage.komeet.ui.favorites.FavoritesViewModel
import fr.unica.miage.komeet.ui.profile.ProfileDetailViewModel
import fr.unica.miage.komeet.ui.preferences.PreferencesViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val appModule = module {

    // Session locale & Token DataStore
    single {
        SessionDataStore(androidContext())
    }

    single { AppearanceStore(androidContext()) }

    // Client HTTP Ktor 3
    single {
        createKtorClient(get())
    }

    // Source distante
    single {
        KoMeetRemoteSource(get())
    }

    // Repositories
    single<AuthRepository> {
        AuthRepositoryImpl(get(), get())
    }

    single<ProfileRepository> {
        ProfileRepositoryImpl(get())
    }

    single { DiscoveryRepository(get()) }
    single<ChatRepository> { ChatRepositoryImpl(get()) }
    viewModel { (profileId: String) -> ChatViewModel(profileId, get(), get()) }
    viewModel { ConversationsViewModel(get()) }

    // Authentification
    viewModel {
        LoginViewModel(get())
    }

    viewModel {
        RegisterViewModel(get())
    }

    // Découverte
    viewModel {
        DiscoveryViewModel(get(), get())
    }

    // Jalon 3 : Favoris
    viewModel {
        FavoritesViewModel(get())
    }

    // Jalon 4 : Fiche détaillée
    viewModel {
        ProfileDetailViewModel(get())
    }

    // Jalon 4 : Préférences
    viewModel {
        PreferencesViewModel(get())
    }
}
