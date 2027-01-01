package fr.unica.miage.komeet.infrastructure.database

import fr.unica.miage.komeet.domain.model.ProfileCharacterFactory
import org.jetbrains.exposed.sql.*
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.transactions.transaction
import java.io.File

object Users : Table("UserEntity") {

    val id = varchar("id", 64)
    val email = varchar("email", 320).uniqueIndex()
    val passwordHash = varchar("passwordHash", 100)
    val displayName = varchar("displayName", 120)
    val createdAt = varchar("createdAt", 40)
    val updatedAt = varchar("updatedAt", 40)

    override val primaryKey = PrimaryKey(id)
}

object Profiles : Table("ProfileEntity") {

    val id = varchar("id", 128)
    val firstName = varchar("firstName", 120)
    val lastName = varchar("lastName", 120)
    val email = varchar("email", 320).nullable()
    val age = integer("age")
    val gender = varchar("gender", 16).nullable()
    val phone = varchar("phone", 64).nullable()

    val streetNumber = integer("streetNumber").nullable()
    val streetName = varchar("streetName", 180).nullable()
    val city = varchar("city", 120)
    val department = varchar("department", 120).nullable()
    val postcode = varchar("postcode", 32).nullable()
    val country = varchar("country", 120)

    val thumbnailUrl = text("thumbnailUrl")
    val pictureUrl = text("pictureUrl")

    val origin = varchar("source", 120)
    val sourceId = varchar("sourceId", 128).nullable()
    val createdAt = varchar("createdAt", 40)

    val personality = text("personality").nullable()
    val biography = text("biography").nullable()
    val interests = text("interests").nullable()
    val occupation = text("occupation").nullable()
    val conversationStyle = text("conversationStyle").nullable()

    override val primaryKey = PrimaryKey(id)
}

object Favorites : Table("FavoriteEntity") {

    val userId = varchar("userId", 64).references(Users.id)
    val profileId = varchar("profileId", 128).references(Profiles.id)
    val createdAt = varchar("createdAt", 40)

    override val primaryKey = PrimaryKey(userId, profileId)
}

object Preferences : Table("UserPreferencesEntity") {

    val userId = varchar("userId", 64).references(Users.id)
    val minAge = integer("minAge").nullable()
    val maxAge = integer("maxAge").nullable()
    val country = varchar("country", 120).nullable()
    val gender = varchar("gender", 16).nullable()
    val updatedAt = varchar("updatedAt", 40)

    override val primaryKey = PrimaryKey(userId)
}

object ImportMetadata : Table("ImportMetadataEntity") {

    val id = varchar("id", 64)
    val lastImportAt = varchar("lastImportAt", 40)
    val profilesCount = integer("profilesCount")
    val origin = varchar("source", 120)

    override val primaryKey = PrimaryKey(id)
}

private val femininePersonalities = mapOf(

    "Créatif, romantique et attentionné" to
        "Créative, romantique et attentionnée",

    "Dynamique, aventurier et sociable" to
        "Dynamique, aventurière et sociable",

    "Curieux, intelligent et réfléchi" to
        "Curieuse, intelligente et réfléchie",

    "Drôle, optimiste et extraverti" to
        "Drôle, optimiste et extravertie",

    "Calme, sensible et empathique" to
        "Calme, sensible et empathique",

    "Ambitieux, indépendant et déterminé" to
        "Ambitieuse, indépendante et déterminée",

    "Gourmand, généreux et convivial" to
        "Gourmande, généreuse et conviviale",

    "Discret, observateur et mystérieux" to
        "Discrète, observatrice et mystérieuse",

    "Sportif, persévérant et positif" to
        "Sportive, persévérante et positive",

    "Passionné, artistique et rêveur" to
        "Passionnée, artistique et rêveuse"
)

private fun correctFemininePersonalities(): Int {

    val femaleProfiles = Profiles.selectAll()
        .where {
            Profiles.gender.lowerCase() eq "female"
        }
        .map {
            it[Profiles.id] to it[Profiles.personality]
        }

    var correctedCount = 0

    femaleProfiles.forEach { (profileId, currentPersonality) ->

        val correctedPersonality = currentPersonality?.let {
            femininePersonalities[it]
        }

        if (
            correctedPersonality != null &&
            correctedPersonality != currentPersonality
        ) {

            Profiles.update({ Profiles.id eq profileId }) {
                it[personality] = correctedPersonality
            }

            correctedCount++
        }
    }

    return correctedCount
}

fun enrichMissingProfiles(): Int {

    val profileIds = Profiles.selectAll()
        .where {
            Profiles.personality.isNull() or
                Profiles.biography.isNull() or
                Profiles.interests.isNull() or
                Profiles.occupation.isNull() or
                Profiles.conversationStyle.isNull()
        }
        .map { it[Profiles.id] }

    profileIds.forEach { profileId ->

        val character = ProfileCharacterFactory.generate(profileId)

        Profiles.update({ Profiles.id eq profileId }) {

            it[personality] = character.personality
            it[biography] = character.biography
            it[interests] = character.interests
            it[occupation] = character.occupation
            it[conversationStyle] = character.conversationStyle
        }
    }

    val correctedCount = correctFemininePersonalities()

    println(
        "[KoMeet TD3] $correctedCount personnalites accordees."
    )

    return profileIds.size
}

object DatabaseFactory {

    fun connect(path: String): Database {

        if (path != ":memory:") {
            File(path).absoluteFile.parentFile?.mkdirs()
        }

        val actualPath = if (path == ":memory:") {

            File.createTempFile(
                "komeet-exposed-",
                ".db"
            ).also { it.deleteOnExit() }.absolutePath

        } else {
            path
        }

        val separator = if (actualPath.contains('?')) '&' else '?'
        val url = "jdbc:sqlite:$actualPath${separator}foreign_keys=on&busy_timeout=5000"

        val db = Database.connect(
            url,
            driver = "org.sqlite.JDBC"
        )

        transaction(db) {

            SchemaUtils.create(
                Users,
                Profiles,
                Favorites,
                Preferences,
                ImportMetadata,
                Conversations,
                ChatMessages,
                DiscoveryInteractions
            )

            ensureColumns(
                "UserPreferencesEntity",
                mapOf(
                    "gender" to "VARCHAR(16)"
                )
            )

            ensureColumns(
                "ProfileEntity",
                mapOf(
                    "personality" to "TEXT",
                    "biography" to "TEXT",
                    "interests" to "TEXT",
                    "occupation" to "TEXT",
                    "conversationStyle" to "TEXT"
                )
            )

            ensureColumns("ChatMessageEntity", mapOf("requestId" to "VARCHAR(36)"))
            exec(
                "CREATE UNIQUE INDEX IF NOT EXISTS chat_request_id " +
                    "ON ChatMessageEntity(conversationId, requestId)"
            )

            // Import existing interactions without changing the original favorites or messages.
            exec("""
                INSERT OR IGNORE INTO DiscoveryInteractionEntity (userId, profileId, kind)
                SELECT f.userId, f.profileId, 'MET' FROM FavoriteEntity f
                JOIN UserEntity u ON u.id = f.userId JOIN ProfileEntity p ON p.id = f.profileId
            """.trimIndent())
            exec("""
                INSERT OR IGNORE INTO DiscoveryInteractionEntity (userId, profileId, kind)
                SELECT c.userId, c.profileId, 'MET' FROM ConversationEntity c
                JOIN UserEntity u ON u.id = c.userId JOIN ProfileEntity p ON p.id = c.profileId
                WHERE EXISTS (SELECT 1 FROM ChatMessageEntity m WHERE m.conversationId = c.id)
            """.trimIndent())

            val enrichedCount = enrichMissingProfiles()

            println(
                "[KoMeet TD3] $enrichedCount profils enrichis."
            )

            println(
                "[KoMeet TD3] Tables des conversations et messages initialisees."
            )
        }

        return db
    }

    private fun Transaction.ensureColumns(
        tableName: String,
        columns: Map<String, String>
    ) {

        val existingColumns = exec(
            "SELECT name FROM pragma_table_info('$tableName')"
        ) { result ->

            val names = mutableSetOf<String>()

            while (result.next()) {
                names.add(result.getString("name"))
            }

            names

        } ?: error(
            "Impossible de lire la structure de $tableName"
        )

        columns.forEach { (columnName, columnType) ->

            if (columnName !in existingColumns) {

                exec(
                    "ALTER TABLE $tableName " +
                        "ADD COLUMN $columnName $columnType"
                )

                println(
                    "[KoMeet TD3] Colonne ajoutee : " +
                        "$tableName.$columnName"
                )
            }
        }
    }
}