package fr.unica.miage.komeet.data.local

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class AppearanceStoreTest {
    @get:Rule
    val temporary = TemporaryFolder()

    @Test
    fun themeDefaultsToSystemAndPersistsEachSelectionWhenReopened() = runTest {
        val file = temporary.root.resolve("appearance.preferences_pb")
        suspend fun openStore(test: suspend (AppearanceStore) -> Unit) {
            val job = Job()
            val scope = CoroutineScope(coroutineContext + job)
            try {
                test(AppearanceStore(PreferenceDataStoreFactory.create(scope = scope) { file }))
            } finally {
                job.cancelAndJoin()
            }
        }

        openStore {
            assertEquals(Appearance.SYSTEM, it.appearance.first())
            it.select(Appearance.DARK)
        }
        openStore {
            assertEquals(Appearance.DARK, it.appearance.first())
            it.select(Appearance.LIGHT)
        }
        openStore {
            assertEquals(Appearance.LIGHT, it.appearance.first())
            it.select(Appearance.SYSTEM)
        }
        openStore { assertEquals(Appearance.SYSTEM, it.appearance.first()) }
    }
}
