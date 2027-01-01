package fr.unica.miage.komeet.chat

import fr.unica.miage.komeet.TestContext
import fr.unica.miage.komeet.api.dto.*
import fr.unica.miage.komeet.application.chat.ConversationService
import fr.unica.miage.komeet.domain.model.MessageRole
import fr.unica.miage.komeet.domain.service.AiMessage
import fr.unica.miage.komeet.domain.service.ChatAiClient
import fr.unica.miage.komeet.domain.service.ChatAiUnavailableException
import fr.unica.miage.komeet.infrastructure.ai.GeminiException
import fr.unica.miage.komeet.infrastructure.database.ChatMessages
import fr.unica.miage.komeet.infrastructure.database.Conversations
import fr.unica.miage.komeet.infrastructure.database.DatabaseFactory
import fr.unica.miage.komeet.infrastructure.repository.ExposedConversationRepository
import fr.unica.miage.komeet.infrastructure.security.JwtService
import fr.unica.miage.komeet.sampleProfile
import fr.unica.miage.komeet.setupTestApp
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.*
import io.ktor.client.statement.bodyAsText
import io.ktor.http.*
import io.ktor.server.testing.testApplication
import java.nio.file.Path
import java.util.UUID
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.transaction
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

class ChatRoutesTest {
    @TempDir
    lateinit var directory: Path

    private class FakeAi : ChatAiClient {
        data class Turn(val instruction: String, val messages: List<AiMessage>)
        val turns = CopyOnWriteArrayList<Turn>()
        var failure: RuntimeException? = null
        var blank = false
        var started: CompletableDeferred<Unit>? = null
        var resume: CompletableDeferred<Unit>? = null

        override suspend fun generateReply(systemInstruction: String, messages: List<AiMessage>): String {
            turns += Turn(systemInstruction, messages)
            started?.complete(Unit)
            resume?.await()
            delay(15)
            failure?.let { throw it }
            if (blank) return " "
            return if ("Dessin et peinture" in systemInstruction) "Je dessine à l’atelier 🎨"
            else "Partons en randonnée 🥾🌿"
        }
    }

    private fun context(path: String = ":memory:"): TestContext = TestContext.create(databasePath = path).apply {
        profileRepository.saveAll(listOf(
            sampleProfile("artist", "Léa").copy(
                personality = "Créative et douce",
                biography = "Peint près du port.",
                interests = "Dessin et peinture",
                occupation = "Illustration",
                conversationStyle = "Voix calme"
            ),
            sampleProfile("hiker", "Rémi").copy(
                personality = "Dynamique et positif",
                biography = "Explore les montagnes.",
                interests = "Randonnée",
                occupation = "Sport",
                conversationStyle = "Voix enthousiaste"
            )
        ))
    }

    private fun TestContext.service(ai: FakeAi) =
        ConversationService(ExposedConversationRepository(database), profileRepository, favoriteRepository, ai)

    @Test
    fun `access and validation precede generation`() = testApplication {
        val context = context()
        val ai = FakeAi()
        val client = setupTestApp(context, context.service(ai))
        val player = client.player("validation")
        val token = player.accessToken

        assertEquals(HttpStatusCode.Unauthorized, client.get("/api/v1/chat").status)
        assertEquals(HttpStatusCode.Unauthorized, client.history("artist", null).status)
        assertEquals(HttpStatusCode.Unauthorized, client.send("artist", null, "Salut").status)
        assertEquals(HttpStatusCode.Unauthorized, client.delete("/api/v1/chat/artist").status)
        val expired = JwtService(context.config.copy(jwtExpirationHours = -1))
            .generateToken(context.userRepository.findById(player.user.id)!!).first
        assertEquals(HttpStatusCode.Unauthorized, client.history("artist", expired).status)
        assertEquals(HttpStatusCode.Forbidden, client.history("artist", token).status)
        assertEquals(HttpStatusCode.Forbidden, client.send("artist", token, "Salut").status)
        assertEquals(HttpStatusCode.NotFound, client.history("absent", token).status)

        client.favorite("artist", token)
        assertEquals(HttpStatusCode.BadRequest, client.send("artist", token, "  ").status)
        assertEquals(HttpStatusCode.BadRequest, client.send("artist", token, "a".repeat(2001)).status)
        assertEquals(HttpStatusCode.BadRequest, client.send("artist", token, "Salut", "bad-id").status)
        for (query in listOf("?limit=0", "?limit=201", "?limit=invalide", "?beforeId=-1", "?beforeId=abc")) {
            assertEquals(HttpStatusCode.BadRequest, client.history("artist", token, query).status)
        }
        assertTrue(ai.turns.isEmpty())
    }

    @Test
    fun `history is private, ordered, persisted and included in the character prompt`() = testApplication {
        val path = directory.resolve("persistent.db").toString()
        val context = context(path)
        val ai = FakeAi()
        val client = setupTestApp(context, context.service(ai))
        val first = client.player("premier")
        val second = client.player("second")
        client.favorite("artist", first.accessToken)
        client.favorite("hiker", first.accessToken)
        client.favorite("artist", second.accessToken)

        val opening = "J’aime la pêche et les étés à Nice 🎨🌿"
        val exchange = client.send("artist", first.accessToken, opening).body<ChatExchangeDto>()
        val next = client.send("artist", first.accessToken, "Tu te souviens ?").body<ChatExchangeDto>()
        val hiker = client.send("hiker", first.accessToken, "Salut !").body<ChatExchangeDto>()

        assertEquals(opening, exchange.userMessage.content)
        assertNotEquals(exchange.assistantMessage.content, hiker.assistantMessage.content)
        assertEquals(exchange.userMessage.conversationId, next.userMessage.conversationId)
        assertNotEquals(exchange.userMessage.conversationId, hiker.userMessage.conversationId)
        assertEquals(listOf(opening, exchange.assistantMessage.content, "Tu te souviens ?"), ai.turns[1].messages.map { it.content })
        assertEquals(listOf(MessageRole.USER, MessageRole.ASSISTANT, MessageRole.USER), ai.turns[1].messages.map { it.role })
        listOf("Léa", "Créative et douce", "Peint près du port.", "Dessin et peinture", "Illustration", "Voix calme")
            .forEach { assertTrue(it in ai.turns.first().instruction) }
        assertEquals(1, ai.turns[2].messages.size)

        val page = client.history("artist", first.accessToken, "?limit=2").body<ChatHistoryDto>()
        assertEquals(listOf(next.userMessage, next.assistantMessage), page.items)
        val earlier = client.history("artist", first.accessToken, "?limit=2&beforeId=${page.nextBeforeId}").body<ChatHistoryDto>()
        assertEquals(listOf(exchange.userMessage, exchange.assistantMessage), earlier.items)
        assertNull(earlier.nextBeforeId)

        assertTrue(client.history("artist", second.accessToken).body<ChatHistoryDto>().items.isEmpty())
        assertTrue(client.inbox(second.accessToken).items.isEmpty())
        val inbox = client.inbox(first.accessToken, "?limit=1")
        assertEquals("hiker", inbox.items.single().profile.id)
        assertEquals("artist", client.inbox(first.accessToken, "?limit=1&beforeId=${inbox.nextBeforeId}").items.single().profile.id)
        val reopened = ExposedConversationRepository(DatabaseFactory.connect(path))
        assertEquals(4, reopened.getHistory(first.user.id, "artist").size)
        assertEquals(opening, reopened.getHistory(first.user.id, "artist").first().content)
    }

    @Test
    fun `unavailable failed and empty AI replies are atomic`() = testApplication {
        val context = context()
        val ai = FakeAi()
        val client = setupTestApp(context, context.service(ai))
        val token = client.player("atomic").accessToken
        client.favorite("artist", token)

        ai.failure = ChatAiUnavailableException()
        val unavailable = client.send("artist", token, "Bonjour")
        assertEquals(HttpStatusCode.ServiceUnavailable, unavailable.status)
        assertTrue("AI_NOT_CONFIGURED" in unavailable.bodyAsText())
        ai.failure = GeminiException("Service de test indisponible")
        assertEquals(HttpStatusCode.BadGateway, client.send("artist", token, "Bonjour").status)
        ai.failure = null
        ai.blank = true
        assertEquals(HttpStatusCode.BadGateway, client.send("artist", token, "Bonjour").status)
        transaction(context.database) {
            assertEquals(0L, Conversations.selectAll().count())
            assertEquals(0L, ChatMessages.selectAll().count())
        }

        ai.blank = false
        val exchange = client.send("artist", token, "Bonjour")
        assertEquals(HttpStatusCode.Created, exchange.status)
        ai.failure = GeminiException("Nouvel échec")
        assertEquals(HttpStatusCode.BadGateway, client.send("artist", token, "Encore").status)
        assertEquals(2, client.history("artist", token).body<ChatHistoryDto>().items.size)
    }

    @Test
    fun `duplicate concurrent requests are idempotent and distinct requests remain ordered`() = testApplication {
        val context = context()
        val ai = FakeAi()
        val client = setupTestApp(context, context.service(ai))
        val token = client.player("concurrent").accessToken
        client.favorite("artist", token)
        val requestId = UUID.randomUUID().toString()

        val results = coroutineScope {
            List(5) { async { client.send("artist", token, "Salut", requestId).body<ChatExchangeDto>() } }.awaitAll()
        }
        assertEquals(1, results.distinct().size)
        assertEquals(1, ai.turns.size)
        assertEquals(HttpStatusCode.BadRequest, client.send("artist", token, "Autre contenu", requestId).status)

        coroutineScope {
            List(3) { i -> async { assertEquals(HttpStatusCode.Created, client.send("artist", token, "Message $i").status) } }.awaitAll()
        }
        val history = client.history("artist", token).body<ChatHistoryDto>().items
        assertEquals(8, history.size)
        assertEquals(1, history.map { it.conversationId }.distinct().size)
        assertEquals(List(4) { listOf("USER", "ASSISTANT") }.flatten(), history.map { it.role })
        assertEquals(listOf(1, 3, 5, 7), ai.turns.map { it.messages.size })
    }

    @Test
    fun `removing a favorite during generation prevents the exchange from being stored`() = testApplication {
        val context = context()
        val started = CompletableDeferred<Unit>()
        val resume = CompletableDeferred<Unit>()
        val ai = FakeAi().apply {
            this.started = started
            this.resume = resume
        }
        val client = setupTestApp(context, context.service(ai))
        val token = client.player("revoked").accessToken
        client.favorite("artist", token)
        coroutineScope {
            val pending = async { client.send("artist", token, "Bonjour") }
            started.await()
            try {
                assertEquals(HttpStatusCode.OK, client.delete("/api/v1/favorites/artist") { bearerAuth(token) }.status)
            } finally {
                resume.complete(Unit)
            }
            assertEquals(HttpStatusCode.Forbidden, pending.await().status)
        }
        transaction(context.database) {
            assertEquals(0L, Conversations.selectAll().count())
            assertEquals(0L, ChatMessages.selectAll().count())
        }
    }

    @Test
    fun `explicit deletion and foreign keys remove conversations without affecting other accounts`() = testApplication {
        val context = context()
        val client = setupTestApp(context, context.service(FakeAi()))
        val first = client.player("delete-first")
        val second = client.player("delete-second")
        for (user in listOf(first, second)) {
            client.favorite("artist", user.accessToken)
            client.favorite("hiker", user.accessToken)
            for (profile in listOf("artist", "hiker")) {
                assertEquals(HttpStatusCode.Created, client.send(profile, user.accessToken, "Salut").status)
            }
        }

        client.delete("/api/v1/favorites/artist") { bearerAuth(first.accessToken) }
        assertEquals(listOf("hiker"), client.inbox(first.accessToken).items.map { it.profile.id })
        val removed = client.delete("/api/v1/chat/artist") { bearerAuth(first.accessToken) }.body<DeleteConversationResponse>()
        assertTrue(removed.deleted)
        assertFalse(client.delete("/api/v1/chat/artist") { bearerAuth(first.accessToken) }.body<DeleteConversationResponse>().deleted)
        assertEquals(2, client.history("artist", second.accessToken).body<ChatHistoryDto>().items.size)

        assertEquals(HttpStatusCode.OK, client.delete("/api/v1/users/me") { bearerAuth(first.accessToken) }.status)
        assertEquals(HttpStatusCode.Unauthorized, client.history("hiker", first.accessToken).status)
        transaction(context.database) {
            assertEquals(2L, Conversations.selectAll().count())
            assertEquals(4L, ChatMessages.selectAll().count())
        }
        context.profileRepository.deleteAll()
        transaction(context.database) {
            assertEquals(0L, Conversations.selectAll().count())
            assertEquals(0L, ChatMessages.selectAll().count())
        }
    }

    private suspend fun HttpClient.player(name: String): AuthResponse =
        post("/api/v1/auth/register") {
            contentType(ContentType.Application.Json)
            setBody(RegisterRequest("$name@example.test", "A*Password2027", name))
        }.body()

    private suspend fun HttpClient.favorite(profile: String, token: String) {
        assertEquals(HttpStatusCode.Created, post("/api/v1/favorites/$profile") { bearerAuth(token) }.status)
    }

    private suspend fun HttpClient.history(profile: String, token: String?, query: String = "") =
        get("/api/v1/chat/$profile/messages$query") { token?.let { bearerAuth(it) } }

    private suspend fun HttpClient.inbox(token: String, query: String = "") =
        get("/api/v1/chat$query") { bearerAuth(token) }.body<ConversationListDto>()

    private suspend fun HttpClient.send(profile: String, token: String?, text: String, requestId: String? = null) =
        post("/api/v1/chat/$profile/messages") {
            token?.let { bearerAuth(it) }
            contentType(ContentType.Application.Json)
            setBody(SendChatMessageRequest(text, requestId))
        }
}
