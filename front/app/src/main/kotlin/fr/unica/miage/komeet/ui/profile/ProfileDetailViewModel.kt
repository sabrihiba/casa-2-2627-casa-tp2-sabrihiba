
package fr.unica.miage.komeet.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fr.unica.miage.komeet.data.remote.dto.ProfileDto
import fr.unica.miage.komeet.data.repository.ProfileRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfileDetailUiState(
    val profile: ProfileDto? = null,
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val isLiking: Boolean = false,
    val isLiked: Boolean = false,
    val lastActionMessage: String? = null
)

class ProfileDetailViewModel(
    private val profileRepository: ProfileRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        ProfileDetailUiState()
    )

    val uiState: StateFlow<ProfileDetailUiState> =
        _uiState.asStateFlow()

    private var loadJob: Job? = null
    private var likeJob: Job? = null

    // Charger les informations complètes du profil
    fun loadProfile(profileId: String) {

        loadJob?.cancel()
        likeJob?.cancel()

        _uiState.value = ProfileDetailUiState(
            isLoading = true
        )

        loadJob = viewModelScope.launch {

            val result = profileRepository.getProfile(profileId)

            result.fold(

                onSuccess = { profile ->

                    _uiState.update {
                        it.copy(
                            profile = profile,
                            isLoading = false,
                            errorMessage = null
                        )
                    }
                },

                onFailure = { error ->

                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.message
                                ?: "Impossible de charger le profil"
                        )
                    }
                }
            )
        }
    }

    // Ajouter le profil aux favoris
    fun likeProfile() {

        val profile = _uiState.value.profile ?: return

        if (_uiState.value.isLiking ||
            _uiState.value.isLiked
        ) return

        _uiState.update {
            it.copy(
                isLiking = true,
                lastActionMessage = null
            )
        }

        likeJob = viewModelScope.launch {

            val result = profileRepository.likeProfile(
                profile.id
            )

            result.fold(

                onSuccess = {

                    _uiState.update {
                        it.copy(
                            isLiking = false,
                            isLiked = true,
                            lastActionMessage =
                                "${profile.firstName} ajouté aux favoris"
                        )
                    }
                },

                onFailure = { error ->

                    _uiState.update {
                        it.copy(
                            isLiking = false,
                            lastActionMessage = error.message
                                ?: "Impossible d'ajouter le favori"
                        )
                    }
                }
            )
        }
    }

    fun clearActionMessage() {

        _uiState.update {
            it.copy(lastActionMessage = null)
        }
    }
}
