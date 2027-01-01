package fr.unica.miage.komeet.infrastructure.ai

import fr.unica.miage.komeet.domain.model.MessageRole
import fr.unica.miage.komeet.domain.service.ChatAiUnavailableException
import kotlinx.coroutines.CancellationException
import fr.unica.miage.komeet.domain.service.AiMessage
import fr.unica.miage.komeet.domain.service.ChatAiClient
import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.Closeable

class GeminiException(
    message: String
) : RuntimeException(message)

class GeminiClient(

    private val apiKey: String? =
        System.getenv("GEMINI_API_KEY"),

    private val model: String =
        System.getenv("GEMINI_MODEL")
            ?.takeIf { it.isNotBlank() }
            ?: "gemini-3.5-flash-lite"

) : ChatAiClient, Closeable {

    private val json = Json {
        ignoreUnknownKeys = true
    }

    private val client = HttpClient(CIO) {

        expectSuccess = false

        install(HttpTimeout) {
            requestTimeoutMillis = 60000
            connectTimeoutMillis = 15000
            socketTimeoutMillis = 60000
        }
    }

    override suspend fun generateReply(
        systemInstruction: String,
        messages: List<AiMessage>
    ): String {

        val key = apiKey
            ?.trim()
            ?.takeIf { it.isNotBlank() }
            ?: throw ChatAiUnavailableException()

        require(model.matches(Regex("[a-zA-Z0-9._-]+"))) {
            "Nom du modele Gemini invalide"
        }

        require(systemInstruction.isNotBlank()) {
            "Les instructions systeme sont obligatoires"
        }

        require(messages.isNotEmpty()) {
            "La conversation doit contenir un message"
        }

        require(messages.last().role == MessageRole.USER) {
            "Le dernier message doit provenir de l'utilisateur"
        }

        require(messages.all { it.content.isNotBlank() }) {
            "Les messages ne doivent pas etre vides"
        }

        val contents = messages.map { message ->

            GeminiContent(

                role = when (message.role) {

                    MessageRole.USER -> "user"

                    MessageRole.ASSISTANT -> "model"
                },

                parts = listOf(
                    GeminiPart(text = message.content)
                )
            )
        }

        val request = GeminiRequest(

            systemInstruction = GeminiContent(
                parts = listOf(
                    GeminiPart(
                        text = systemInstruction
                    )
                )
            ),

            contents = contents,

            generationConfig = GeminiGenerationConfig(
                maxOutputTokens = 2048
            )
        )

        val url =
            "https://generativelanguage.googleapis.com" +
                "/v1beta/models/$model:generateContent"

        val response = try {
            client.post(url) {
                header("x-goog-api-key", key)
                contentType(ContentType.Application.Json)
                setBody(json.encodeToString(request))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw GeminiException("Connexion à Gemini impossible.")
        }

        if (!response.status.isSuccess()) {

            val message = when (response.status.value) {

                400 -> "Requete Gemini invalide."

                401, 403 ->
                    "Cle Gemini invalide ou acces refuse."

                404 ->
                    "Modele Gemini introuvable ou inaccessible."

                429 ->
                    "Quota Gemini depasse. Reessayez plus tard."

                500, 502, 503 ->
                    "Service Gemini temporairement indisponible."

                else ->
                    "Erreur Gemini HTTP ${response.status.value}."
            }

            throw GeminiException(message)
        }

        val result = try {
            json.decodeFromString<GeminiResponse>(response.bodyAsText(Charsets.UTF_8))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw GeminiException("Réponse Gemini illisible.")
        }

        val candidate = result.candidates.firstOrNull()

        val reply = candidate
            ?.content
            ?.parts
            .orEmpty()
            .filterNot { it.thought }
            .mapNotNull { it.text }
            .joinToString("")
            .trim()

        if (reply.isBlank()) {

            throw GeminiException(
                "Gemini n'a retourne aucune reponse exploitable."
            )
        }

        return reply
    }

    override fun close() {
        client.close()
    }
}

@Serializable
private data class GeminiRequest(
    val systemInstruction: GeminiContent,
    val contents: List<GeminiContent>,
    val generationConfig: GeminiGenerationConfig
)

@Serializable
private data class GeminiContent(
    val role: String? = null,
    val parts: List<GeminiPart> = emptyList()
)

@Serializable
private data class GeminiPart(
    val text: String? = null,
    val thought: Boolean = false
)

@Serializable
private data class GeminiGenerationConfig(
    val maxOutputTokens: Int
)

@Serializable
private data class GeminiResponse(
    val candidates: List<GeminiCandidate> = emptyList()
)

@Serializable
private data class GeminiCandidate(
    val content: GeminiContent? = null,
    val finishReason: String? = null
)