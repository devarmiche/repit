// SPDX-License-Identifier: GPL-3.0-or-later

package fr.armand.repit

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class SettingsRepositoryTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private suspend fun <T> TestScope.withRepository(block: suspend (SettingsRepository) -> T): T {
        val job = Job()
        val dataStore =
            PreferenceDataStoreFactory.create(scope = CoroutineScope(StandardTestDispatcher(testScheduler) + job)) {
                File(temporaryFolder.root, "settings.preferences_pb")
            }
        return block(SettingsRepository(dataStore)).also { job.cancelAndJoin() }
    }

    @Test
    fun `the first launch loads the default settings`() =
        runTest {
            val settings = withRepository { it.load() }

            assertEquals(WorkoutSettings(), settings)
        }

    @Test
    fun `the last settings are read again after a restart`() =
        runTest {
            val lastSettings = WorkoutSettings(workSeconds = 95, restSeconds = 0, rounds = 12)
            withRepository { it.save(lastSettings) }

            val settingsAfterRestart = withRepository { it.load() }

            assertEquals(lastSettings, settingsAfterRestart)
        }
}
