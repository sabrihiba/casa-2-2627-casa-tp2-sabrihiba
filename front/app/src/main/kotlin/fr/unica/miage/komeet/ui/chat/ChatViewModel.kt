package fr.unica.miage.komeet.ui.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fr.unica.miage.komeet.data.remote.ApiException
import fr.unica.miage.komeet.data.remote.dto.ChatMessageDto
import fr.unica.miage.komeet.data.remote.dto.ProfileDto
import fr.unica.miage.komeet.data.remote.dto.SendChatMessage
import fr.unica.miage.komeet.data.repository.ChatRepository
import fr.unica.miage.komeet.data.repository.ProfileRepository
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

const val CHAT_MESSAGE_LIMIT = 2000

enum class ChatAction { Load, Older, Send, Delete }

data class ChatFailure(val action: ChatAction, val message: String)

data class ChatUiState(
    val profile: ProfileDto? = null,
    val messages: List<ChatMessageDto> = emptyList(),
    val beforeId: Long? = null,
    val draft: String = "",
    val ready: Boolean = false,
    val active: ChatAction? = null,
    val failure: ChatFailure? = null
)

class ChatViewModel(
    private val profileId: String,
    private val chat: ChatRepository,
    private val profiles: ProfileRepository
) : ViewModel() {
    private val state = MutableStateFlow(ChatUiState())
    val uiState = state.asStateFlow()
    private var pending: SendChatMessage? = null

    init {
        load()
    }

    private fun load() = run(ChatAction.Load) {
        val profile = profiles.getProfile(profileId).getOrThrow()
        state.update { it.copy(profile = profile) }
        val page = chat.history(profileId)
        state.update { it.copy(messages = page.items, beforeId = page.nextBeforeId, ready = true) }
    }

    fun loadOlder() {
        val cursor = state.value.beforeId ?: return
        run(ChatAction.Older) {
            val page = chat.history(profileId, cursor)
            state.update { current ->
                current.copy(messages = (page.items + current.messages).distinctBy { it.id }, beforeId = page.nextBeforeId)
            }
        }
    }

    fun editDraft(value: String) {
        if (state.value.active == ChatAction.Send) return
        if (pending?.content != value.trim()) pending = null
        state.update { it.copy(draft = value, failure = it.failure?.takeUnless { error -> error.action == ChatAction.Send }) }
    }

    fun send() {
        val current = state.value
        val content = current.draft.trim()
        if (!current.ready || current.active != null || content.isEmpty() || current.draft.length > CHAT_MESSAGE_LIMIT) return
        val request = pending ?: SendChatMessage(content, UUID.randomUUID().toString()).also { pending = it }
        run(ChatAction.Send) {
            val exchange = chat.send(profileId, request)
            pending = null
            state.update {
                it.copy(
                    draft = "",
                    messages = (it.messages + exchange.userMessage + exchange.assistantMessage)
                        .distinctBy { message -> message.id }.sortedBy { message -> message.id }
                )
            }
        }
    }

    fun delete() = run(ChatAction.Delete) {
        chat.delete(profileId)
        pending = null
        state.update { it.copy(messages = emptyList(), beforeId = null, draft = "") }
    }

    fun retry() {
        when (state.value.failure?.action) {
            ChatAction.Load -> load()
            ChatAction.Older -> loadOlder()
            ChatAction.Send -> send()
            ChatAction.Delete -> delete()
            null -> Unit
        }
    }

    private fun run(action: ChatAction, task: suspend () -> Unit) {
        if (state.value.active != null) return
        state.update { it.copy(active = action, failure = null) }
        viewModelScope.launch {
            try {
                task()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                state.update { it.copy(failure = ChatFailure(action, chatError(e))) }
            } finally {
                state.update { it.copy(active = null) }
            }
        }
    }
}

internal fun chatError(error: Exception): String = when (error) {
    is ApiException -> error.message
    is java.io.IOException -> "Connexion au serveur impossible. Vérifiez votre réseau."
    else -> "La messagerie est momentanément indisponible."
}
