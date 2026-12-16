
package fr.unica.miage.komeet.ui.favorites

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fr.unica.miage.komeet.data.remote.dto.ProfileDto
import fr.unica.miage.komeet.data.repository.ProfileRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FavoritesUiState(
    val favorites: List<ProfileDto> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val lastActionMessage: String? = null,
    val removingIds: Set<String> = emptySet()
)

class FavoritesViewModel(
    private val profileRepository: ProfileRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(FavoritesUiState())

    val uiState: StateFlow<FavoritesUiState> =
        _uiState.asStateFlow()

    // Charger les favoris de l'utilisateur
    fun loadFavorites() {

        if (_uiState.value.isLoading ||
            _uiState.value.removingIds.isNotEmpty()
        ) return

        viewModelScope.launch {

            _uiState.update {
                it.copy(
                    isLoading = true,
                    errorMessage = null
                )
            }

            val profiles = mutableListOf<ProfileDto>()

            var page = 1

            do {

                val result = profileRepository.getFavorites(
                    page = page,
                    pageSize = 20
                )

                val response = result.getOrElse { error ->

                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.message
                                ?: "Impossible de charger les favoris"
                        )
                    }

                    return@launch
                }

                profiles.addAll(
                    response.items.map { it.profile }
                )

                val totalPages = response.pagination.totalPages

                page++

            } while (page <= totalPages)

            _uiState.update {
                it.copy(
                    favorites = profiles.distinctBy { profile ->
                        profile.id
                    },
                    isLoading = false,
                    errorMessage = null
                )
            }
        }
    }

    // Supprimer un profil des favoris
    fun removeFavorite(profileId: String) {

        if (_uiState.value.isLoading ||
            profileId in _uiState.value.removingIds
        ) return

        val profile = _uiState.value.favorites.find {
            it.id == profileId
        } ?: return

        _uiState.update {
            it.copy(
                removingIds = it.removingIds + profileId
            )
        }

        viewModelScope.launch {

            val result = profileRepository.removeFavorite(profileId)

            result.fold(

                onSuccess = {

                    _uiState.update { state ->

                        state.copy(
                            favorites = state.favorites.filterNot {
                                it.id == profileId
                            },
                            removingIds = state.removingIds - profileId,
                            lastActionMessage =
                                "${profile.firstName} retiré des favoris"
                        )
                    }
                },

                onFailure = { error ->

                    _uiState.update {
                        it.copy(
                            removingIds = it.removingIds - profileId,
                            lastActionMessage = error.message
                                ?: "Impossible de supprimer le favori"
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
