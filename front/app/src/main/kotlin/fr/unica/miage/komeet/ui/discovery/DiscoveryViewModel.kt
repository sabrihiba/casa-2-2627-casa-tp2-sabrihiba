package fr.unica.miage.komeet.ui.discovery

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fr.unica.miage.komeet.data.remote.dto.ProfileDto
import fr.unica.miage.komeet.data.repository.AuthRepository
import fr.unica.miage.komeet.data.repository.DiscoveryRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DiscoveryUiState(
    val currentProfile: ProfileDto? = null,
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val lastActionMessage: String? = null
)

class DiscoveryViewModel(
    private val discoveryRepository: DiscoveryRepository,
    private val authRepository: AuthRepository
) : ViewModel() {
    private val state = MutableStateFlow(DiscoveryUiState())
    val uiState = state.asStateFlow()
    private var request: Job? = null

    fun loadProfiles() = runRequest { refresh() }

    fun likeCurrentProfile() = interact { profile ->
        discoveryRepository.favorite(profile.id)
        "${profile.firstName} ajouté aux favoris"
    }

    fun passCurrentProfile() = interact { profile ->
        discoveryRepository.pass(profile.id)
        "Profil de ${profile.firstName} passé"
    }

    fun reviewPassedProfiles() = runRequest {
        val restored = discoveryRepository.resetPasses()
        refresh(if (restored == 0) "Aucun profil passé à revoir." else null)
    }

    private fun interact(action: suspend (ProfileDto) -> String) {
        val profile = state.value.currentProfile ?: return
        runRequest {
            val message = action(profile)
            state.update { it.copy(currentProfile = null) }
            refresh(message)
        }
    }

    private suspend fun refresh(message: String? = null) {
        val profile = discoveryRepository.nextProfile()
        state.update { it.copy(currentProfile = profile, lastActionMessage = message) }
    }

    private fun runRequest(action: suspend () -> Unit) {
        if (request?.isActive == true) return
        state.update { it.copy(isLoading = true, errorMessage = null, lastActionMessage = null) }
        request = viewModelScope.launch {
            try {
                action()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                val message = error.message ?: "La découverte est momentanément indisponible."
                state.update {
                    if (it.currentProfile == null) it.copy(errorMessage = message)
                    else it.copy(lastActionMessage = message)
                }
            } finally {
                state.update { it.copy(isLoading = false) }
            }
        }
    }

    fun clearActionMessage() {
        state.update { it.copy(lastActionMessage = null) }
    }

    fun logout(onLogout: () -> Unit) {
        viewModelScope.launch {
            authRepository.logout()
                .onSuccess {
                    request?.cancel()
                    onLogout()
                }
                .onFailure { error ->
                    state.update { it.copy(lastActionMessage = error.message ?: "Erreur de déconnexion") }
                }
        }
    }
}
