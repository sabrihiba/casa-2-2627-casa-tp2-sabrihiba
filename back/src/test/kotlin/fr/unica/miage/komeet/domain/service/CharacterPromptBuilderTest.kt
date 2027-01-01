package fr.unica.miage.komeet.domain.service

import fr.unica.miage.komeet.domain.model.Location
import fr.unica.miage.komeet.domain.model.Profile
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test
import java.time.Instant

class CharacterPromptBuilderTest {

    @Test
    fun `prompt contains character information`() {

        val profile = Profile(
            id = "test-profile-1",
            firstName = "Emma",
            lastName = "Martin",
            email = "emma@example.com",
            age = 25,
            gender = "female",
            phone = "0600000000",
            location = Location(
                city = "Paris",
                country = "France"
            ),
            thumbnailUrl = "",
            pictureUrl = "",
            source = "test",
            sourceId = null,
            createdAt = Instant.now(),
            personality = "Créative et attentionnée",
            biography = "J'aime la photographie.",
            interests = "Photographie, musique",
            occupation = "Graphisme",
            conversationStyle = "Doux et chaleureux"
        )

        val prompt = CharacterPromptBuilder.build(profile)

        assertTrue(prompt.contains("Emma"))
        assertTrue(prompt.contains("25 ans"))
        assertTrue(prompt.contains("Femme"))
        assertTrue(prompt.contains("Créative et attentionnée"))
        assertTrue(prompt.contains("Photographie"))
        assertTrue(prompt.contains("Graphisme"))
        assertTrue(prompt.contains("Doux et chaleureux"))

        assertFalse(prompt.contains("emma@example.com"))
        assertFalse(prompt.contains("0600000000"))
    }
}