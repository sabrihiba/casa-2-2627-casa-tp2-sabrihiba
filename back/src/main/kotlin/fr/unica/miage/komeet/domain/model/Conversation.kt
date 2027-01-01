package fr.unica.miage.komeet.domain.model

import java.time.Instant

enum class MessageRole {
    USER,
    ASSISTANT
}

data class Conversation(
    val id: String,
    val userId: String,
    val profileId: String,
    val createdAt: Instant = Instant.now()
)

data class ChatMessage(
    val id: Long,
    val conversationId: String,
    val role: MessageRole,
    val content: String,
    val createdAt: Instant = Instant.now()
)

data class ConversationPreview(
    val profileId: String,
    val lastMessage: ChatMessage
)

data class ChatExchange(
    val userMessage: ChatMessage,
    val assistantMessage: ChatMessage
)