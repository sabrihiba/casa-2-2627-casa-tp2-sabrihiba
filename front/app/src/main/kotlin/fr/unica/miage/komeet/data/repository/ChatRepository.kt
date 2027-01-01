package fr.unica.miage.komeet.data.repository

import fr.unica.miage.komeet.data.remote.KoMeetRemoteSource
import fr.unica.miage.komeet.data.remote.dto.ChatExchangeDto
import fr.unica.miage.komeet.data.remote.dto.ChatHistoryDto
import fr.unica.miage.komeet.data.remote.dto.ConversationListDto
import fr.unica.miage.komeet.data.remote.dto.SendChatMessage

interface ChatRepository {
    suspend fun history(profileId: String, beforeId: Long? = null): ChatHistoryDto
    suspend fun send(profileId: String, message: SendChatMessage): ChatExchangeDto
    suspend fun delete(profileId: String)
    suspend fun conversations(beforeId: Long? = null): ConversationListDto
}

class ChatRepositoryImpl(private val remote: KoMeetRemoteSource) : ChatRepository {
    override suspend fun history(profileId: String, beforeId: Long?) = remote.getMessages(profileId, beforeId)
    override suspend fun send(profileId: String, message: SendChatMessage) = remote.sendMessage(profileId, message)
    override suspend fun delete(profileId: String) {
        remote.deleteConversation(profileId)
    }
    override suspend fun conversations(beforeId: Long?) = remote.getConversations(beforeId)
}
