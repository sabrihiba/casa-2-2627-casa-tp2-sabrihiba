package fr.unica.miage.komeet.api.dto

import fr.unica.miage.komeet.domain.model.ChatMessage
import fr.unica.miage.komeet.domain.model.ChatExchange
import kotlinx.serialization.Serializable

@Serializable
data class SendChatMessageRequest(
    val content: String,
    val requestId: String? = null
)

@Serializable
data class ChatMessageDto(
    val id: Long,
    val conversationId: String,
    val role: String,
    val content: String,
    val createdAt: String
)

@Serializable
data class ChatExchangeDto(
    val userMessage: ChatMessageDto,
    val assistantMessage: ChatMessageDto
)

@Serializable
data class ChatHistoryDto(
    val items: List<ChatMessageDto>,
    val nextBeforeId: Long? = null
)

@Serializable
data class ConversationPreviewDto(
    val profile: ProfileDto,
    val lastMessage: ChatMessageDto
)

@Serializable
data class ConversationListDto(
    val items: List<ConversationPreviewDto>,
    val nextBeforeId: Long? = null
)

@Serializable
data class DeleteConversationResponse(
    val deleted: Boolean
)

fun ChatMessage.toDto(): ChatMessageDto =
    ChatMessageDto(
        id = id,
        conversationId = conversationId,
        role = role.name,
        content = content,
        createdAt = createdAt.toString()
    )

fun ChatExchange.toDto(): ChatExchangeDto =
    ChatExchangeDto(
        userMessage = userMessage.toDto(),
        assistantMessage = assistantMessage.toDto()
    )