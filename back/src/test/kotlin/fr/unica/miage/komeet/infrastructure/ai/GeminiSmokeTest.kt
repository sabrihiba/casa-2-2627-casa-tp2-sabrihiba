package fr.unica.miage.komeet.infrastructure.ai

import fr.unica.miage.komeet.domain.model.MessageRole
import fr.unica.miage.komeet.domain.service.AiMessage
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.Test

class GeminiSmokeTest {

    @Test
    fun `Gemini generates a personalized reply`() = runBlocking {

        assumeTrue(
            System.getenv("KOMEET_GEMINI_SMOKE") == "1"
        )

        check(
            !System.getenv("GEMINI_API_KEY").isNullOrBlank()
        ) {
            "La cle API Gemini doit etre configuree"
        }

        GeminiClient().use { geminiClient ->

            val systemInstruction = """

                Tu incarnes Emma, un personnage virtuel fictif.

                Personnalite :
                Creative, romantique et attentionnee.

                Centres d'interet :
                Photographie, musique et voyages.

                Style de conversation :
                Chaleureux, amical et bienveillant.

                Reponds en francais, naturellement,
                en deux ou trois phrases maximum.

            """.trimIndent()

            val messages = listOf(

                AiMessage(
                    role = MessageRole.USER,
                    content = "Salut Emma ! Comment vas-tu ?"
                )
            )

            val reply = geminiClient.generateReply(
                systemInstruction = systemInstruction,
                messages = messages
            )

            println("--------------------------------")
            println("Reponse Gemini :")
            println(reply)
            println("--------------------------------")

            assertTrue(
                reply.isNotBlank(),
                "Gemini doit retourner une reponse"
            )
        }
    }
}