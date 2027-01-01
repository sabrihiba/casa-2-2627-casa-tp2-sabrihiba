package fr.unica.miage.komeet.domain.repository

import fr.unica.miage.komeet.domain.model.ChatExchange
import fr.unica.miage.komeet.domain.model.ChatMessage
import fr.unica.miage.komeet.domain.model.Conversation
import fr.unica.miage.komeet.domain.model.ConversationPreview
import fr.unica.miage.komeet.domain.model.MessageRole

interface ConversationRepository {

    fun findConversation(
        userId: String,
        profileId: String
    ): Conversation?

    fun getOrCreateConversation(
        userId: String,
        profileId: String
    ): Conversation

    fun saveMessage(
        userId: String,
        profileId: String,
        role: MessageRole,
        content: String
    ): ChatMessage

    fun saveExchange(
        userId: String,
        profileId: String,
        userContent: String,
        assistantContent: String,
        requestId: String? = null
    ): ChatExchange

    fun findExchange(userId: String, profileId: String, requestId: String): ChatExchange?

    fun listConversations(userId: String, limit: Int, beforeId: Long?): List<ConversationPreview>

    fun getHistory(
        userId: String,
        profileId: String,
        limit: Int = 100,
        beforeId: Long? = null
    ): List<ChatMessage>

    fun deleteConversation(
        userId: String,
        profileId: String
    ): Boolean
}