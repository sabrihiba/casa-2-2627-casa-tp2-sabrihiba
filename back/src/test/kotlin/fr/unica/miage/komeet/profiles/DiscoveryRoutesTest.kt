package fr.unica.miage.komeet.profiles

import fr.unica.miage.komeet.TestContext
import fr.unica.miage.komeet.api.dto.*
import fr.unica.miage.komeet.api.profiles.ResetPassesResponse
import fr.unica.miage.komeet.application.chat.ConversationService
import fr.unica.miage.komeet.domain.repository.ProfileSearchParams
import fr.unica.miage.komeet.domain.service.AiMessage
import fr.unica.miage.komeet.domain.service.ChatAiClient
import fr.unica.miage.komeet.infrastructure.repository.ExposedConversationRepository
import fr.unica.miage.komeet.sampleProfile
import fr.unica.miage.komeet.setupTestApp
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.*
import io.ktor.http.*
import io.ktor.server.testing.testApplication
import java.nio.file.Path
import java.util.UUID
import org.jetbrains.exposed.sql.transactions.transaction
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

class DiscoveryRoutesTest {
    @TempDir
    lateinit var directory: Path

    @Test
    fun `discovery filters and paginates after excluding interactions for the current account`() = testApplication {
        val context = TestContext.create()
        context.profileRepository.saveAll(listOf(
            character("a"), character("b"), character("c"), character("d"), character("e"),
            character("male", gender = "male"), character("older", age = 45),
            character("belgium", country = "Belgique")
        ))
        val client = setupTestApp(context, chat(context))
        val first = client.register("first")
        val second = client.register("second")
        assertEquals(HttpStatusCode.Unauthorized, client.get("/api/v1/discovery").status)
        assertEquals(HttpStatusCode.Unauthorized, client.put("/api/v1/discovery/passed/a").status)
        assertEquals(HttpStatusCode.Unauthorized, client.delete("/api/v1/discovery/passed").status)

        assertEquals(HttpStatusCode.Created, client.post("/api/v1/favorites/a") { bearerAuth(first.accessToken) }.status)
        assertEquals(HttpStatusCode.Created, client.post("/api/v1/favorites/b") { bearerAuth(first.accessToken) }.status)
        assertEquals(HttpStatusCode.Created, client.post("/api/v1/chat/b/messages") {
            bearerAuth(first.accessToken)
            contentType(ContentType.Application.Json)
            setBody(SendChatMessageRequest(content = "Bonjour"))
        }.status)
        assertEquals(HttpStatusCode.NoContent, client.pass(first, "c"))
        assertEquals(HttpStatusCode.NoContent, client.pass(first, "c"))
        assertEquals(HttpStatusCode.NotFound, client.pass(first, "absent"))
        assertEquals(HttpStatusCode.OK, client.get("/api/v1/profiles/d").status)

        assertEquals(HttpStatusCode.OK, client.put("/api/v1/preferences") {
            bearerAuth(first.accessToken)
            contentType(ContentType.Application.Json)
            setBody(UpdatePreferencesRequest(minAge = 20, maxAge = 35, country = "France", gender = "female"))
        }.status)
        val page = client.discover(first, page = 1, size = 1)
        assertEquals(listOf("d"), page.ids())
        assertEquals(2L, page.pagination.totalItems)
        assertEquals(2, page.pagination.totalPages)
        assertEquals(listOf("e"), client.discover(first, page = 2, size = 1).ids())
        assertEquals(setOf("a", "b", "c", "d", "e", "male", "older", "belgium"), client.discover(second).ids().toSet())

        assertEquals(HttpStatusCode.NoContent, client.pass(second, "c"))
        val reset = client.delete("/api/v1/discovery/passed") { bearerAuth(first.accessToken) }.body<ResetPassesResponse>()
        assertEquals(1, reset.resetCount)
        assertEquals(listOf("c", "d", "e"), client.discover(first).ids())
        assertFalse("c" in client.discover(second).ids())

        val favorites = client.get("/api/v1/favorites") { bearerAuth(first.accessToken) }.body<PageResponse<FavoriteDto>>()
        assertEquals(setOf("a", "b"), favorites.items.map { it.profile.id }.toSet())
        val conversation = client.get("/api/v1/chat/b/messages") { bearerAuth(first.accessToken) }.body<ChatHistoryDto>()
        assertEquals(2, conversation.items.size)
    }

    @Test
    fun `removed favorites and deleted chats stay met after reopening SQLite`() = testApplication {
        val path = directory.resolve("history.db").toString()
        val context = TestContext.create(databasePath = path)
        context.profileRepository.saveAll(listOf("a", "b", "c", "d").map { character(it) })
        val client = setupTestApp(context, chat(context))
        val signedIn = client.register("returning")

        assertEquals(HttpStatusCode.Created, client.post("/api/v1/favorites/a") { bearerAuth(signedIn.accessToken) }.status)
        assertEquals(HttpStatusCode.OK, client.delete("/api/v1/favorites/a") { bearerAuth(signedIn.accessToken) }.status)
        assertEquals(HttpStatusCode.Created, client.post("/api/v1/favorites/b") { bearerAuth(signedIn.accessToken) }.status)
        assertEquals(HttpStatusCode.Created, client.post("/api/v1/chat/b/messages") {
            bearerAuth(signedIn.accessToken)
            contentType(ContentType.Application.Json)
            setBody(SendChatMessageRequest(content = "Salut"))
        }.status)
        assertEquals(HttpStatusCode.OK, client.delete("/api/v1/chat/b") { bearerAuth(signedIn.accessToken) }.status)
        assertEquals(HttpStatusCode.OK, client.delete("/api/v1/favorites/b") { bearerAuth(signedIn.accessToken) }.status)
        assertEquals(HttpStatusCode.NoContent, client.pass(signedIn, "c"))

        val restarted = TestContext.create(databasePath = path)
        val userId = signedIn.user.id
        val available = restarted.profileService.listProfiles(
            ProfileSearchParams(excludeInteractionsFor = userId)
        )
        assertEquals(listOf("d"), available.ids())
        assertEquals(4L, restarted.profileRepository.count())
    }

    @Test
    fun `migration recovers existing favorites and conversations even after unfavoriting`() = testApplication {
        val path = directory.resolve("legacy.db").toString()
        val context = TestContext.create(databasePath = path)
        context.profileRepository.saveAll(listOf("a", "b", "c").map { character(it) })
        val client = setupTestApp(context, chat(context))
        val first = client.register("legacy")
        assertEquals(HttpStatusCode.Created, client.post("/api/v1/favorites/a") { bearerAuth(first.accessToken) }.status)
        assertEquals(HttpStatusCode.Created, client.post("/api/v1/favorites/b") { bearerAuth(first.accessToken) }.status)
        assertEquals(HttpStatusCode.Created, client.post("/api/v1/chat/b/messages") {
            bearerAuth(first.accessToken)
            contentType(ContentType.Application.Json)
            setBody(SendChatMessageRequest(content = "Bonjour"))
        }.status)
        assertEquals(HttpStatusCode.OK, client.delete("/api/v1/favorites/b") { bearerAuth(first.accessToken) }.status)

        transaction(context.database) { exec("DROP TABLE DiscoveryInteractionEntity") }
        val restarted = TestContext.create(databasePath = path)
        val available = restarted.profileService.listProfiles(
            ProfileSearchParams(excludeInteractionsFor = first.user.id)
        )
        assertEquals(listOf("c"), available.ids())
        assertTrue(restarted.favoriteRepository.exists(first.user.id, "a"))
        val history = ExposedConversationRepository(restarted.database).getHistory(first.user.id, "b")
        assertEquals(2, history.size)
    }

    private fun character(id: String, gender: String = "female", age: Int = 28, country: String = "France") =
        sampleProfile(id = id, lastName = id, gender = gender, age = age, country = country)

    private fun PageResponse<ProfileDto>.ids() = items.map { it.id }

    private suspend fun HttpClient.register(name: String): AuthResponse =
        post("/api/v1/auth/register") {
            contentType(ContentType.Application.Json)
            setBody(RegisterRequest("$name@example.test", UUID.randomUUID().toString(), name))
        }.body()

    private suspend fun HttpClient.pass(account: AuthResponse, profileId: String): HttpStatusCode =
        put("/api/v1/discovery/passed/$profileId") { bearerAuth(account.accessToken) }.status

    private suspend fun HttpClient.discover(account: AuthResponse, page: Int = 1, size: Int = 20): PageResponse<ProfileDto> =
        get("/api/v1/discovery?page=$page&pageSize=$size") { bearerAuth(account.accessToken) }.body()

    private fun chat(context: TestContext) = ConversationService(
        ExposedConversationRepository(context.database),
        context.profileRepository,
        context.favoriteRepository,
        object : ChatAiClient {
            override suspend fun generateReply(systemInstruction: String, messages: List<AiMessage>) = "Bonjour !"
        }
    )
}
