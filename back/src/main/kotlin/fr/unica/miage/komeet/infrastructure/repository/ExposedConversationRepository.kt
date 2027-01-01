package fr.unica.miage.komeet.infrastructure.repository

import fr.unica.miage.komeet.domain.error.ChatForbiddenException
import fr.unica.miage.komeet.domain.model.ChatExchange
import fr.unica.miage.komeet.domain.model.ChatMessage
import fr.unica.miage.komeet.domain.model.Conversation
import fr.unica.miage.komeet.domain.model.ConversationPreview
import fr.unica.miage.komeet.domain.model.MessageRole
import fr.unica.miage.komeet.domain.repository.ConversationRepository
import fr.unica.miage.komeet.infrastructure.database.Conversations
import fr.unica.miage.komeet.infrastructure.database.DiscoveryInteraction
import fr.unica.miage.komeet.infrastructure.database.recordDiscoveryInteraction
import fr.unica.miage.komeet.infrastructure.database.ChatMessages
import fr.unica.miage.komeet.infrastructure.database.Users
import fr.unica.miage.komeet.infrastructure.database.Favorites
import fr.unica.miage.komeet.infrastructure.database.Profiles
import org.jetbrains.exposed.sql.*
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.SqlExpressionBuilder.less
import org.jetbrains.exposed.sql.transactions.transaction
import java.time.Instant
import java.util.UUID

class ExposedConversationRepository(
    private val db: Database
) : ConversationRepository {

    private fun findExistingConversation(
        userId: String,
        profileId: String
    ): Conversation? {

        return Conversations.selectAll()
            .where {
                (Conversations.userId eq userId) and
                    (Conversations.profileId eq profileId)
            }
            .singleOrNull()
            ?.let { row ->
                row.toConversation()
            }
    }

    private fun findOrCreate(
        userId: String,
        profileId: String
    ): Conversation {

        require(
            Users.selectAll()
                .where { Users.id eq userId }
                .count() > 0
        ) {
            "Utilisateur introuvable"
        }

        require(
            Profiles.selectAll()
                .where { Profiles.id eq profileId }
                .count() > 0
        ) {
            "Profil introuvable"
        }

        val existing = findExistingConversation(
            userId,
            profileId
        )

        if (existing != null) {
            return existing
        }

        val newConversationId = UUID.randomUUID().toString()

        Conversations.insertIgnore {

            it[Conversations.id] = newConversationId
            it[Conversations.userId] = userId
            it[Conversations.profileId] = profileId
            it[Conversations.createdAt] =
                Instant.now().toString()
        }

        return findExistingConversation(
            userId,
            profileId
        ) ?: error(
            "Impossible de créer la conversation"
        )
    }

    override fun findConversation(
        userId: String,
        profileId: String
    ): Conversation? = transaction(db) {

        findExistingConversation(
            userId,
            profileId
        )
    }

    override fun getOrCreateConversation(
        userId: String,
        profileId: String
    ): Conversation = transaction(db) {

        findOrCreate(
            userId,
            profileId
        )
    }

    private fun insertMessage(
        conversationId: String,
        messageRole: MessageRole,
        messageContent: String,
        requestId: String? = null
    ): ChatMessage {

        val cleanContent = messageContent.trim()

        require(cleanContent.isNotBlank()) {
            "Le message ne peut pas être vide"
        }

        val createdAt = Instant.now()

        val insertedId = ChatMessages.insert {

            it[ChatMessages.conversationId] =
                conversationId

            it[ChatMessages.role] =
                messageRole.name

            it[ChatMessages.requestId] = requestId

            it[ChatMessages.content] =
                cleanContent

            it[ChatMessages.createdAt] =
                createdAt.toString()

        }[ChatMessages.id]

        return ChatMessage(
            id = insertedId,
            conversationId = conversationId,
            role = messageRole,
            content = cleanContent,
            createdAt = createdAt
        )
    }

    override fun saveMessage(
        userId: String,
        profileId: String,
        role: MessageRole,
        content: String
    ): ChatMessage = transaction(db) {

        val conversation = findOrCreate(
            userId,
            profileId
        )

        insertMessage(
            conversationId = conversation.id,
            messageRole = role,
            messageContent = content
        )
    }

    override fun saveExchange(
        userId: String,
        profileId: String,
        userContent: String,
        assistantContent: String,
        requestId: String?
    ): ChatExchange = transaction(db) {

        require(userContent.isNotBlank()) {
            "Le message utilisateur ne peut pas être vide"
        }

        require(assistantContent.isNotBlank()) {
            "La réponse IA ne peut pas être vide"
        }

        val stillFavorite = Favorites.selectAll().where {
            (Favorites.userId eq userId) and (Favorites.profileId eq profileId)
        }.limit(1).any()
        if (!stillFavorite) {
            throw ChatForbiddenException("Ajoutez ce profil à vos favoris pour discuter avec lui.")
        }

        val conversation = findOrCreate(
            userId,
            profileId
        )

        val userMessage = insertMessage(
            conversationId = conversation.id,
            messageRole = MessageRole.USER,
            messageContent = userContent,
            requestId = requestId
        )

        val assistantMessage = insertMessage(
            conversationId = conversation.id,
            messageRole = MessageRole.ASSISTANT,
            messageContent = assistantContent
        )

        recordDiscoveryInteraction(userId, profileId, DiscoveryInteraction.MET)
        ChatExchange(
            userMessage = userMessage,
            assistantMessage = assistantMessage
        )
    }

    override fun findExchange(userId: String, profileId: String, requestId: String): ChatExchange? =
        transaction(db) {
            val conversation = findExistingConversation(userId, profileId) ?: return@transaction null
            val userMessage = ChatMessages.selectAll().where {
                (ChatMessages.conversationId eq conversation.id) and (ChatMessages.requestId eq requestId)
            }.singleOrNull()?.toChatMessage() ?: return@transaction null
            val assistantMessage = ChatMessages.selectAll().where {
                (ChatMessages.conversationId eq conversation.id) and (ChatMessages.id greater userMessage.id)
            }.orderBy(ChatMessages.id to SortOrder.ASC).limit(1).single().toChatMessage()
            ChatExchange(userMessage, assistantMessage)
        }

    override fun listConversations(userId: String, limit: Int, beforeId: Long?): List<ConversationPreview> =
        transaction(db) {
            val latest = ChatMessages.id.max().alias("latest_id")
            val latestByConversation = ChatMessages.select(ChatMessages.conversationId, latest)
                .groupBy(ChatMessages.conversationId).alias("latest_messages")
            val latestId = latestByConversation[latest]
            (Conversations innerJoin ChatMessages)
                .join(latestByConversation, JoinType.INNER, ChatMessages.id, latestId)
                .join(Profiles, JoinType.INNER, Conversations.profileId, Profiles.id)
                .join(Favorites, JoinType.INNER, additionalConstraint = {
                    (Favorites.userId eq Conversations.userId) and (Favorites.profileId eq Conversations.profileId)
                })
                .selectAll().where {
                    val owned = (Conversations.userId eq userId) and (Profiles.age greaterEq 18)
                    if (beforeId == null) owned else owned and (ChatMessages.id less beforeId)
                }
                .orderBy(ChatMessages.id to SortOrder.DESC).limit(limit)
                .map { ConversationPreview(it[Conversations.profileId], it.toChatMessage()) }
        }

    override fun getHistory(
        userId: String,
        profileId: String,
        limit: Int,
        beforeId: Long?
    ): List<ChatMessage> = transaction(db) {

        val conversation = findExistingConversation(
            userId,
            profileId
        ) ?: return@transaction emptyList()

        var condition: Op<Boolean> =
            ChatMessages.conversationId eq conversation.id

        if (beforeId != null) {

            condition = condition and
                (ChatMessages.id less beforeId)
        }

        ChatMessages.selectAll()
            .where { condition }
            .orderBy(
                ChatMessages.id to SortOrder.DESC
            )
            .limit(limit)
            .map { row ->
                row.toChatMessage()
            }
            .reversed()
    }

    override fun deleteConversation(
        userId: String,
        profileId: String
    ): Boolean = transaction(db) {

        val conversation = findExistingConversation(
            userId,
            profileId
        ) ?: return@transaction false

        ChatMessages.deleteWhere {
            ChatMessages.conversationId eq conversation.id
        }

        Conversations.deleteWhere {
            Conversations.id eq conversation.id
        } > 0
    }

    private fun ResultRow.toConversation(): Conversation {

        return Conversation(
            id = this[Conversations.id],
            userId = this[Conversations.userId],
            profileId = this[Conversations.profileId],
            createdAt = Instant.parse(
                this[Conversations.createdAt]
            )
        )
    }

    private fun ResultRow.toChatMessage(): ChatMessage {

        return ChatMessage(
            id = this[ChatMessages.id],
            conversationId = this[ChatMessages.conversationId],
            role = MessageRole.valueOf(
                this[ChatMessages.role]
            ),
            content = this[ChatMessages.content],
            createdAt = Instant.parse(
                this[ChatMessages.createdAt]
            )
        )
    }
}