package fr.unica.miage.komeet.data.local

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import fr.unica.miage.komeet.data.remote.dto.UserDto
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SessionDataStoreTest {
    @get:Rule
    val temp = TemporaryFolder()

    @Test
    fun concurrentUnauthorizedResponsesOnlyClearTheMatchingSession() = runTest {
        val store = SessionDataStore(PreferenceDataStoreFactory.create(scope = backgroundScope) {
            temp.root.resolve("test.preferences_pb")
        })
        val old = UserDto("old", "previous@example.test", "Ancienne session")
        val fresh = UserDto("new", "fresh@example.test", "Nouvelle session")

        store.saveSession("old-token", old)
        List(10) { async { store.expireIfCurrent("old-token") } }.awaitAll()
        assertEquals(LocalSession(null, true), store.session.first())
        assertNull(store.currentUserFlow.first())

        store.saveSession("new-token", fresh)
        List(10) { async { store.expireIfCurrent("old-token") } }.awaitAll()
        assertEquals(LocalSession("new-token", false), store.session.first())
        assertEquals(fresh, store.currentUserFlow.first())

        store.clearSession()
        assertEquals(LocalSession(null, false), store.session.first())
        assertNull(store.currentUserFlow.first())
    }
}
