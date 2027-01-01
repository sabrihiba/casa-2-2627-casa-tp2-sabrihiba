package fr.unica.miage.komeet.infrastructure.randomuser

import fr.unica.miage.komeet.domain.model.Location
import fr.unica.miage.komeet.domain.model.Profile
import java.time.Instant
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

object BundledCharacterSource : RandomUserDataSource {
    private val characters by lazy {
        val data = requireNotNull(javaClass.getResource("/meetme-characters.json")).readText(Charsets.UTF_8)
        Json.decodeFromString<List<CharacterSeed>>(data)
    }

    override suspend fun fetchProfiles(count: Int, seed: String?, nationality: String?): List<Profile> =
        characters.take(count).map { character ->
            val portrait = portraitPath(character.id)
            Profile(
                id = character.id,
                firstName = character.firstName,
                lastName = character.lastName,
                email = null,
                age = character.age,
                gender = character.gender,
                phone = null,
                location = Location(city = character.city),
                thumbnailUrl = portrait,
                pictureUrl = portrait,
                source = "meetme",
                sourceId = character.id,
                createdAt = Instant.now()
            )
        }
}

@Serializable
private data class CharacterSeed(
    val id: String,
    val firstName: String,
    val lastName: String,
    val age: Int,
    val gender: String,
    val city: String
)

private val portraitId = Regex("[a-fA-F0-9-]{36}")

fun portraitPath(profileId: String): String {
    val path = "/portraits/$profileId.webp"
    return path.takeIf { portraitId.matches(profileId) && BundledCharacterSource.javaClass.getResource(path) != null }
        .orEmpty()
}
