package fr.unica.miage.komeet.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class SendChatMessage(val content: String, val requestId: String)

@Serializable
data class ChatMessageDto(
    val id: Long,
    val conversationId: String,
    val role: String,
    val content: String,
    val createdAt: String
)

@Serializable
data class ChatHistoryDto(val items: List<ChatMessageDto>, val nextBeforeId: Long? = null)

@Serializable
data class ChatExchangeDto(val userMessage: ChatMessageDto, val assistantMessage: ChatMessageDto)

@Serializable
data class DeleteConversationDto(val deleted: Boolean)

@Serializable
data class ConversationPreviewDto(val profile: ProfileDto, val lastMessage: ChatMessageDto)

@Serializable
data class ConversationListDto(val items: List<ConversationPreviewDto>, val nextBeforeId: Long? = null)
