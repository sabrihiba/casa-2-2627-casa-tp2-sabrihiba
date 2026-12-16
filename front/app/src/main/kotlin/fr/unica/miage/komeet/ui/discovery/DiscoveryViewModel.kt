package fr.unica.miage.komeet.ui.discovery

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fr.unica.miage.komeet.data.remote.dto.ProfileDto
import fr.unica.miage.komeet.data.repository.AuthRepository
import fr.unica.miage.komeet.data.repository.ProfileRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DiscoveryUiState(
    val profiles: List<ProfileDto> = emptyList(),
    val currentIndex: Int = 0,
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val lastActionMessage: String? = null,
    val gender: String? = null
) {
    val currentProfile: ProfileDto?
        get() = profiles.getOrNull(currentIndex)
}

class DiscoveryViewModel(
    private val profileRepository: ProfileRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState =
        MutableStateFlow(DiscoveryUiState())

    val uiState = _uiState.asStateFlow()

    init {
        loadProfiles()
    }

    fun loadProfiles() {
        viewModelScope.launch {

            _uiState.update {
                it.copy(
                    isLoading = true,
                    errorMessage = null,
                    lastActionMessage = null
                )
            }

            profileRepository.getPreferences()
                .onSuccess { preferences ->

                    profileRepository.getProfiles(
                        page = 1,
                        pageSize = 30,
                        gender = preferences.gender,
                        minAge = preferences.minAge,
                        maxAge = preferences.maxAge,
                        country = preferences.country
                            ?.takeIf { it.isNotBlank() }
                    )
                        .onSuccess { response ->

                            _uiState.update {
                                it.copy(
                                    profiles = response.items,
                                    currentIndex = 0,
                                    gender = preferences.gender,
                                    isLoading = false,
                                    errorMessage = null
                                )
                            }
                        }
                        .onFailure { error ->

                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    errorMessage = error.message
                                        ?: "Erreur de chargement des profils"
                                )
                            }
                        }
                }
                .onFailure { error ->

                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.message
                                ?: "Erreur de chargement des préférences"
                        )
                    }
                }
        }
    }

    fun likeCurrentProfile() {

        val profile = _uiState.value.currentProfile ?: return

        viewModelScope.launch {

            profileRepository.likeProfile(profile.id)
                .onSuccess {

                    _uiState.update {
                        it.copy(
                            currentIndex = it.currentIndex + 1,
                            lastActionMessage =
                                "${profile.firstName} ajouté aux favoris"
                        )
                    }
                }
                .onFailure { error ->

                    _uiState.update {
                        it.copy(
                            lastActionMessage = error.message
                                ?: "Impossible d'ajouter aux favoris"
                        )
                    }
                }
        }
    }

    fun passCurrentProfile() {

        val profile = _uiState.value.currentProfile ?: return

        _uiState.update {
            it.copy(
                currentIndex = it.currentIndex + 1,
                lastActionMessage =
                    "Profil de ${profile.firstName} passé"
            )
        }
    }

    fun clearActionMessage() {

        _uiState.update {
            it.copy(lastActionMessage = null)
        }
    }

    fun logout(onLogout: () -> Unit) {

        viewModelScope.launch {

            authRepository.logout()
                .onSuccess {

                    _uiState.value = DiscoveryUiState(
                        isLoading = false
                    )

                    onLogout()
                }
                .onFailure { error ->

                    _uiState.update {
                        it.copy(
                            lastActionMessage = error.message
                                ?: "Erreur de déconnexion"
                        )
                    }
                }
        }
    }
}