package fr.unica.miage.komeet.domain.service

import fr.unica.miage.komeet.domain.model.MessageRole

class ChatAiUnavailableException : RuntimeException()

class ChatAiException : RuntimeException()

data class AiMessage(
    val role: MessageRole,
    val content: String
)

interface ChatAiClient {

    suspend fun generateReply(
        systemInstruction: String,
        messages: List<AiMessage>
    ): String
}