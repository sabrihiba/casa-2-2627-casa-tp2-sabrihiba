package fr.unica.miage.komeet.infrastructure.database

import org.jetbrains.exposed.sql.ReferenceOption
import org.jetbrains.exposed.sql.Table

object Conversations : Table("ConversationEntity") {

    val id = varchar("id", 64)

    val userId = varchar("userId", 64)
        .references(
            Users.id,
            onDelete = ReferenceOption.CASCADE
        )

    val profileId = varchar("profileId", 128)
        .references(
            Profiles.id,
            onDelete = ReferenceOption.CASCADE
        )

    val createdAt = varchar("createdAt", 40)

    override val primaryKey = PrimaryKey(id)

    init {
        uniqueIndex(userId, profileId)
    }
}

object ChatMessages : Table("ChatMessageEntity") {

    val id = long("id").autoIncrement()

    val conversationId = varchar("conversationId", 64)
        .references(
            Conversations.id,
            onDelete = ReferenceOption.CASCADE
        )

    val role = varchar("role", 20)

    val content = text("content")

    val requestId = varchar("requestId", 36).nullable()

    val createdAt = varchar("createdAt", 40)

    override val primaryKey = PrimaryKey(id)

    init {
        index(false, conversationId, id)
    }
}