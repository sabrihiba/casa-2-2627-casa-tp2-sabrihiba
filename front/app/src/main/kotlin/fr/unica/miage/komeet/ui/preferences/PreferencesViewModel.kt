package fr.unica.miage.komeet.ui.preferences

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fr.unica.miage.komeet.data.repository.ProfileRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PreferencesUiState(
    val minAge: Int = 18,
    val maxAge: Int = 99,
    val country: String = "",
    val gender: String? = null,
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
    val isSaved: Boolean = false
)

class PreferencesViewModel(
    private val profileRepository: ProfileRepository
) : ViewModel() {

    private val _uiState =
        MutableStateFlow(PreferencesUiState())

    val uiState = _uiState.asStateFlow()

    fun loadPreferences() {
        viewModelScope.launch {

            _uiState.update {
                it.copy(
                    isLoading = true,
                    errorMessage = null
                )
            }

            profileRepository.getPreferences()
                .onSuccess { preferences ->
                    _uiState.update {
                        it.copy(
                            minAge = preferences.minAge ?: 18,
                            maxAge = preferences.maxAge ?: 99,
                            country = preferences.country ?: "",
                            gender = preferences.gender,
                            isLoading = false
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.message
                                ?: "Erreur de chargement"
                        )
                    }
                }
        }
    }

    fun updateAgeRange(minAge: Int, maxAge: Int) {
        _uiState.update {
            it.copy(
                minAge = minAge,
                maxAge = maxAge
            )
        }
    }

    fun updateCountry(country: String) {
        _uiState.update {
            it.copy(country = country)
        }
    }

    fun updateGender(gender: String?) {
        _uiState.update {
            it.copy(gender = gender)
        }
    }

    fun savePreferences() {
        viewModelScope.launch {

            val state = _uiState.value

            _uiState.update {
                it.copy(
                    isSaving = true,
                    errorMessage = null,
                    isSaved = false
                )
            }

            profileRepository.updatePreferences(
                minAge = state.minAge,
                maxAge = state.maxAge,
                country = state.country.trim().ifBlank { null },
                gender = state.gender
            )
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            isSaved = true
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            errorMessage = error.message
                                ?: "Erreur de sauvegarde"
                        )
                    }
                }
        }
    }

    fun resetPreferences() {
        _uiState.update {
            it.copy(
                minAge = 18,
                maxAge = 99,
                country = "",
                gender = null,
                errorMessage = null
            )
        }
    }

    fun clearError() {
        _uiState.update {
            it.copy(errorMessage = null)
        }
    }

    fun clearSavedState() {
        _uiState.update {
            it.copy(isSaved = false)
        }
    }
}