package fr.unica.miage.komeet.infrastructure.repository

import fr.unica.miage.komeet.domain.model.ChatMessage
import fr.unica.miage.komeet.domain.model.Conversation
import fr.unica.miage.komeet.domain.model.MessageRole
import fr.unica.miage.komeet.domain.repository.ConversationRepository
import fr.unica.miage.komeet.infrastructure.database.Conversations
import fr.unica.miage.komeet.infrastructure.database.ChatMessages
import fr.unica.miage.komeet.infrastructure.database.Users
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

        val existing = findExistingConversation(
            userId,
            profileId
        )

        if (existing != null) {
            return existing
        }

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

        val conversationId = UUID.randomUUID().toString()

        Conversations.insertIgnore {

            it[Conversations.id] = conversationId
            it[Conversations.userId] = userId
            it[Conversations.profileId] = profileId
            it[Conversations.createdAt] =
                Instant.now().toString()
        }

        return findExistingConversation(
            userId,
            profileId
        ) ?: error(
            "Impossible de creer la conversation"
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

    override fun saveMessage(
        userId: String,
        profileId: String,
        role: MessageRole,
        content: String
    ): ChatMessage = transaction(db) {

        val cleanContent = content.trim()

        require(cleanContent.isNotBlank()) {
            "Le message ne peut pas etre vide"
        }

        val conversation = findOrCreate(
            userId,
            profileId
        )

        val createdAt = Instant.now()

        val insertedId = ChatMessages.insert {

            it[conversationId] = conversation.id
            it[ChatMessages.role] = role.name
            it[ChatMessages.content] = cleanContent
            it[ChatMessages.createdAt] =
                createdAt.toString()

        }[ChatMessages.id]

        ChatMessage(
            id = insertedId,
            conversationId = conversation.id,
            role = role,
            content = cleanContent,
            createdAt = createdAt
        )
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
            .limit(limit.coerceIn(1, 200))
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