package fr.unica.miage.komeet.ui.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fr.unica.miage.komeet.data.remote.dto.ConversationPreviewDto
import fr.unica.miage.komeet.data.repository.ChatRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ConversationsUiState(
    val items: List<ConversationPreviewDto> = emptyList(),
    val beforeId: Long? = null,
    val loading: Boolean = false,
    val error: String? = null
)

class ConversationsViewModel(private val repository: ChatRepository) : ViewModel() {
    private val state = MutableStateFlow(ConversationsUiState())
    val uiState = state.asStateFlow()
    private var retryCursor: Long? = null

    fun refresh() = load(null)

    fun loadMore() {
        state.value.beforeId?.let(::load)
    }

    fun retry() = load(retryCursor)

    private fun load(cursor: Long?) {
        if (state.value.loading) return
        retryCursor = cursor
        state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            try {
                val page = repository.conversations(cursor)
                state.update {
                    val previous = if (cursor == null) emptyList() else it.items
                    it.copy(items = (previous + page.items).distinctBy { row -> row.profile.id }, beforeId = page.nextBeforeId)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                state.update { it.copy(error = chatError(e)) }
            } finally {
                state.update { it.copy(loading = false) }
            }
        }
    }
}
