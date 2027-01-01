package fr.unica.miage.komeet.infrastructure.database

import org.jetbrains.exposed.sql.ReferenceOption
import org.jetbrains.exposed.sql.Table
import org.jetbrains.exposed.sql.insertIgnore

enum class DiscoveryInteraction { PASSED, MET }

object DiscoveryInteractions : Table("DiscoveryInteractionEntity") {
    val userId = varchar("userId", 64).references(Users.id, onDelete = ReferenceOption.CASCADE)
    val profileId = varchar("profileId", 128).references(Profiles.id, onDelete = ReferenceOption.CASCADE)
    val kind = enumerationByName<DiscoveryInteraction>("kind", 10)

    override val primaryKey = PrimaryKey(userId, profileId, kind)
}

internal fun recordDiscoveryInteraction(userId: String, profileId: String, kind: DiscoveryInteraction) {
    DiscoveryInteractions.insertIgnore {
        it[DiscoveryInteractions.userId] = userId
        it[DiscoveryInteractions.profileId] = profileId
        it[DiscoveryInteractions.kind] = kind
    }
}
