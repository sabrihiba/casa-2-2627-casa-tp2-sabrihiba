package fr.unica.miage.komeet.infrastructure.repository

import fr.unica.miage.komeet.domain.model.*
import fr.unica.miage.komeet.domain.repository.*
import fr.unica.miage.komeet.infrastructure.database.*
import fr.unica.miage.komeet.infrastructure.database.ImportMetadata as ImportMetadataTable
import fr.unica.miage.komeet.domain.model.ImportMetadata as ImportMetadataModel
import org.jetbrains.exposed.sql.*
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.SqlExpressionBuilder.greaterEq
import org.jetbrains.exposed.sql.SqlExpressionBuilder.lessEq
import org.jetbrains.exposed.sql.SqlExpressionBuilder.like
import org.jetbrains.exposed.sql.SqlExpressionBuilder.notInSubQuery
import org.jetbrains.exposed.sql.transactions.transaction
import java.time.Instant

private fun ResultRow.profile() = Profile(
    id = this[Profiles.id],
    firstName = this[Profiles.firstName],
    lastName = this[Profiles.lastName],
    email = this[Profiles.email],
    age = this[Profiles.age],
    gender = this[Profiles.gender],
    phone = this[Profiles.phone],
    location = Location(
        this[Profiles.streetNumber],
        this[Profiles.streetName],
        this[Profiles.city],
        this[Profiles.department],
        this[Profiles.postcode],
        this[Profiles.country]
    ),
    thumbnailUrl = this[Profiles.thumbnailUrl],
    pictureUrl = this[Profiles.pictureUrl],
    source = this[Profiles.origin],
    sourceId = this[Profiles.sourceId],
    createdAt = Instant.parse(this[Profiles.createdAt]),
    personality = this[Profiles.personality],
    biography = this[Profiles.biography],
    interests = this[Profiles.interests],
    occupation = this[Profiles.occupation],
    conversationStyle = this[Profiles.conversationStyle]
)

class ExposedUserRepository(private val db: Database) : UserRepository {
    override fun findById(id: String) = transaction(db) {
        Users.selectAll().where { Users.id eq id }.singleOrNull()?.let {
            User(
                it[Users.id],
                it[Users.email],
                it[Users.passwordHash],
                it[Users.displayName],
                Instant.parse(it[Users.createdAt]),
                Instant.parse(it[Users.updatedAt])
            )
        }
    }

    override fun findByEmail(email: String) = transaction(db) {
        Users.selectAll().where { Users.email eq email.trim().lowercase() }
            .singleOrNull()?.let {
                User(
                    it[Users.id],
                    it[Users.email],
                    it[Users.passwordHash],
                    it[Users.displayName],
                    Instant.parse(it[Users.createdAt]),
                    Instant.parse(it[Users.updatedAt])
                )
            }
    }

    override fun save(user: User) = transaction(db) {
        Users.insert {
            it[id] = user.id
            it[email] = user.email.trim().lowercase()
            it[passwordHash] = user.passwordHash
            it[displayName] = user.displayName
            it[createdAt] = user.createdAt.toString()
            it[updatedAt] = user.updatedAt.toString()
        }
        user
    }

    override fun update(user: User) = transaction(db) {
        Users.update({ Users.id eq user.id }) {
            it[displayName] = user.displayName
            it[updatedAt] = user.updatedAt.toString()
        }
        user
    }

    override fun delete(id: String) = transaction(db) {
        Favorites.deleteWhere { Favorites.userId eq id }
        Preferences.deleteWhere { Preferences.userId eq id }
        Users.deleteWhere { Users.id eq id } > 0
    }

    override fun count() = transaction(db) { Users.selectAll().count() }
}

class ExposedProfileRepository(private val db: Database) : ProfileRepository {
    override fun findById(id: String) = transaction(db) {
        Profiles.selectAll().where { Profiles.id eq id }.singleOrNull()?.profile()
    }

    override fun findAll(params: ProfileSearchParams): PaginatedResult<Profile> = transaction(db) {
        val safePage = params.page.coerceAtLeast(1)
        val size = params.pageSize.coerceIn(1, 100)
        var q: Op<Boolean> = Op.TRUE

        params.query?.trim()?.takeIf { it.isNotEmpty() }?.let {
            val pat = "%${it.lowercase()}%"
            q = q and (
                (Profiles.firstName.lowerCase() like pat) or
                (Profiles.lastName.lowerCase() like pat) or
                (Profiles.city.lowerCase() like pat) or
                (Profiles.department.lowerCase() like pat) or
                (Profiles.country.lowerCase() like pat)
            )
        }
        params.minAge?.let { q = q and (Profiles.age greaterEq it) }
        params.maxAge?.let { q = q and (Profiles.age lessEq it) }
        params.gender?.let { q = q and (Profiles.gender.lowerCase() eq it.lowercase()) }
        params.country?.let { q = q and (Profiles.country.lowerCase() eq it.lowercase()) }
        params.department?.let { q = q and (Profiles.department.lowerCase() eq it.lowercase()) }

        params.excludeInteractionsFor?.let { userId ->
            val seen = DiscoveryInteractions.select(DiscoveryInteractions.profileId)
                .where { DiscoveryInteractions.userId eq userId }
            q = q and (Profiles.id notInSubQuery seen)
        }

        val total = Profiles.selectAll().where { q }.count()
        val sort = when (params.sort?.lowercase()) {
            "age" -> Profiles.age
            "country" -> Profiles.country
            else -> Profiles.lastName
        }
        val ordered = if (params.order.equals("desc", true)) {
            sort to SortOrder.DESC
        } else {
            sort to SortOrder.ASC
        }
        val rows = Profiles.selectAll().where { q }
            .orderBy(ordered, Profiles.id to SortOrder.ASC)
            .limit(size)
            .offset((safePage - 1L) * size)
            .map { it.profile() }

        PaginatedResult(rows, total, safePage, size)
    }

    override fun pass(userId: String, profileId: String): Boolean = transaction(db) {
        if (Profiles.select(Profiles.id).where { Profiles.id eq profileId }.empty()) {
            return@transaction false
        }

        recordDiscoveryInteraction(userId, profileId, DiscoveryInteraction.PASSED)
        true
    }

    override fun resetPassed(userId: String): Int = transaction(db) {
        DiscoveryInteractions.deleteWhere {
            (DiscoveryInteractions.userId eq userId) and (DiscoveryInteractions.kind eq DiscoveryInteraction.PASSED)
        }
    }

    override fun saveAll(profiles: List<Profile>) = transaction(db) {
        profiles.forEach { p ->
            Profiles.upsert(Profiles.id) {
                it[id] = p.id
                it[firstName] = p.firstName
                it[lastName] = p.lastName
                it[email] = p.email
                it[age] = p.age
                it[gender] = p.gender
                it[phone] = p.phone
                it[streetNumber] = p.location.streetNumber
                it[streetName] = p.location.streetName
                it[city] = p.location.city
                it[department] = p.location.department
                it[postcode] = p.location.postcode
                it[country] = p.location.country
                it[thumbnailUrl] = p.thumbnailUrl
                it[pictureUrl] = p.pictureUrl
                it[Profiles.origin] = p.source
                it[sourceId] = p.sourceId
                it[createdAt] = p.createdAt.toString()

                // Ne pas remplacer les personnages existants par des valeurs nulles.
                p.personality?.let { value -> it[Profiles.personality] = value }
                p.biography?.let { value -> it[Profiles.biography] = value }
                p.interests?.let { value -> it[Profiles.interests] = value }
                p.occupation?.let { value -> it[Profiles.occupation] = value }
                p.conversationStyle?.let { value -> it[Profiles.conversationStyle] = value }
            }
        }
        enrichMissingProfiles()
        profiles.size
    }

    override fun count() = transaction(db) { Profiles.selectAll().count() }

    override fun deleteAll() {
        transaction(db) {
            Favorites.deleteAll()
            Profiles.deleteAll()
        }
    }
}

class ExposedPreferencesRepository(private val db: Database) : PreferencesRepository {
    override fun findByUserId(userId: String) = transaction(db) {
        Preferences.selectAll().where { Preferences.userId eq userId }.singleOrNull()?.let {
            UserPreferences(
                userId = it[Preferences.userId],
                minAge = it[Preferences.minAge],
                maxAge = it[Preferences.maxAge],
                country = it[Preferences.country],
                gender = it[Preferences.gender],
                updatedAt = Instant.parse(it[Preferences.updatedAt])
            )
        }
    }

    override fun save(preferences: UserPreferences) = transaction(db) {
        Preferences.upsert(Preferences.userId) {
            it[userId] = preferences.userId
            it[minAge] = preferences.minAge
            it[maxAge] = preferences.maxAge
            it[country] = preferences.country
            it[gender] = preferences.gender
            it[updatedAt] = preferences.updatedAt.toString()
        }
        preferences
    }

    override fun deleteByUserId(userId: String) = transaction(db) {
        Preferences.deleteWhere { Preferences.userId eq userId } > 0
    }
}

class ExposedImportMetadataRepository(private val db: Database) : ImportMetadataRepository {
    override fun findById(id: String) = transaction(db) {
        ImportMetadataTable.selectAll()
            .where { ImportMetadataTable.id eq id }
            .singleOrNull()?.let {
                ImportMetadataModel(
                    it[ImportMetadataTable.id],
                    Instant.parse(it[ImportMetadataTable.lastImportAt]),
                    it[ImportMetadataTable.profilesCount],
                    it[ImportMetadataTable.origin]
                )
            }
    }

    override fun save(metadata: ImportMetadataModel) = transaction(db) {
        ImportMetadataTable.upsert(ImportMetadataTable.id) {
            it[ImportMetadataTable.id] = metadata.id
            it[ImportMetadataTable.lastImportAt] = metadata.lastImportAt.toString()
            it[ImportMetadataTable.profilesCount] = metadata.profilesCount
            it[ImportMetadataTable.origin] = metadata.source
        }
        metadata
    }
}

class ExposedFavoriteRepository(private val db: Database, private val profiles: ProfileRepository) :
    FavoriteRepository {
    override fun exists(userId: String, profileId: String) = transaction(db) {
        Favorites.selectAll().where {
            (Favorites.userId eq userId) and (Favorites.profileId eq profileId)
        }.count() > 0
    }

    override fun add(userId: String, profileId: String) = transaction(db) {
        val added = Favorites.insertIgnore {
            it[Favorites.userId] = userId
            it[Favorites.profileId] = profileId
            it[createdAt] = Instant.now().toString()
        }.insertedCount > 0
        recordDiscoveryInteraction(userId, profileId, DiscoveryInteraction.MET)
        added
    }

    override fun remove(userId: String, profileId: String) = transaction(db) {
        Favorites.deleteWhere {
            (Favorites.userId eq userId) and (Favorites.profileId eq profileId)
        } > 0
    }

    override fun removeAllByUserId(userId: String) = transaction(db) {
        Favorites.deleteWhere { Favorites.userId eq userId }
    }

    override fun findByUserId(userId: String, page: Int, pageSize: Int): PaginatedResult<Favorite> {
        val p = page.coerceAtLeast(1)
        val s = pageSize.coerceIn(1, 100)
        val pairs = transaction(db) {
            Favorites.selectAll().where { Favorites.userId eq userId }
                .orderBy(Favorites.createdAt to SortOrder.DESC)
                .limit(s)
                .offset(((p - 1) * s).toLong())
                .map { it[Favorites.profileId] to Instant.parse(it[Favorites.createdAt]) }
        }
        val total = transaction(db) {
            Favorites.selectAll().where { Favorites.userId eq userId }.count()
        }
        val items = pairs.mapNotNull { (id, date) ->
            profiles.findById(id)?.let { Favorite(userId, it, date) }
        }
        return PaginatedResult(items, total, p, s)
    }
}
