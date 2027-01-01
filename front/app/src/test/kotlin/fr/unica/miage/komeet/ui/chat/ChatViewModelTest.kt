package fr.unica.miage.komeet.ui.chat

import fr.unica.miage.komeet.data.remote.dto.*
import fr.unica.miage.komeet.data.repository.ChatRepository
import fr.unica.miage.komeet.data.repository.ProfileRepository
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ChatViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val repository = FakeChat()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun historyPrependsOlderMessagesAndClearsAfterDeletion() = runTest {
        val model = ChatViewModel("lea", repository, Profiles)
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(listOf(3L, 4L), model.uiState.value.messages.map { it.id })
        model.loadOlder()
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(listOf(1L, 2L, 3L, 4L), model.uiState.value.messages.map { it.id })
        assertNull(model.uiState.value.beforeId)
        model.delete()
        dispatcher.scheduler.advanceUntilIdle()
        assertTrue(model.uiState.value.messages.isEmpty())
        assertEquals("lea", repository.deletedId)
    }

    @Test
    fun oneSendIsInFlightAndRetryUsesTheSameRequest() = runTest {
        val model = ChatViewModel("lea", repository, Profiles)
        dispatcher.scheduler.advanceUntilIdle()
        model.editDraft("   ")
        model.send()
        model.editDraft("x".repeat(CHAT_MESSAGE_LIMIT + 1))
        model.send()
        assertTrue(repository.requests.isEmpty())

        model.editDraft("  Quel été ! 🥾  ")
        model.send()
        model.send()
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(1, repository.requests.size)
        assertEquals(ChatAction.Send, model.uiState.value.failure?.action)
        assertEquals("  Quel été ! 🥾  ", model.uiState.value.draft)

        model.retry()
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(repository.requests.first(), repository.requests.last())
        assertEquals("Quel été ! 🥾", model.uiState.value.messages[2].content)
        assertEquals("Bienvenue à l’atelier 🎨", model.uiState.value.messages.last().content)
        assertEquals("", model.uiState.value.draft)
        assertNull(model.uiState.value.failure)
    }

    private class FakeChat : ChatRepository {
        val requests = mutableListOf<SendChatMessage>()
        var deletedId: String? = null

        override suspend fun history(profileId: String, beforeId: Long?): ChatHistoryDto {
            assertEquals("lea", profileId)
            return if (beforeId == null) ChatHistoryDto(listOf(message(3), message(4)), 3)
            else ChatHistoryDto(listOf(message(1), message(2)))
        }

        override suspend fun send(profileId: String, message: SendChatMessage): ChatExchangeDto {
            assertEquals("lea", profileId)
            requests.add(message)
            if (requests.size == 1) throw IOException()
            return ChatExchangeDto(message(5, message.content), message(6, "Bienvenue à l’atelier 🎨"))
        }

        override suspend fun delete(profileId: String) {
            deletedId = profileId
        }

        override suspend fun conversations(beforeId: Long?): ConversationListDto = error("Unexpected request")

        private fun message(id: Long, content: String = "Message $id") =
            ChatMessageDto(id, "lea-chat", if (id % 2 == 1L) "USER" else "ASSISTANT", content, "2027-01-01T12:00:00Z")
    }

    private object Profiles : ProfileRepository {
        override suspend fun getProfile(id: String) = Result.success(
            ProfileDto(
                id = id,
                firstName = "Léa",
                lastName = "Rivière",
                age = 30,
                location = LocationDto(city = "Nice"),
                country = "France",
                city = "Nice",
                thumbnailUrl = "",
                pictureUrl = "",
                source = "test",
                createdAt = "2027-01-01T12:00:00Z"
            )
        )

        override suspend fun getProfiles(
            page: Int, pageSize: Int, gender: String?, minAge: Int?, maxAge: Int?, department: String?,
            country: String?, search: String?, sort: String?, order: String?
        ): Result<PaginatedProfilesResponse> = error("Unexpected request")

        override suspend fun getFavorites(page: Int, pageSize: Int): Result<PaginatedFavoritesResponse> = error("Unexpected request")

        override suspend fun likeProfile(profileId: String): Result<Unit> = error("Unexpected request")

        override suspend fun removeFavorite(profileId: String): Result<Unit> = error("Unexpected request")

        override suspend fun getPreferences(): Result<PreferencesDto> = error("Unexpected request")

        override suspend fun updatePreferences(minAge: Int, maxAge: Int, country: String?, gender: String?): Result<PreferencesDto> =
            error("Unexpected request")
    }
}
