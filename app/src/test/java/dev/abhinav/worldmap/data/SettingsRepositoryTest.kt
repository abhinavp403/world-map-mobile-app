package dev.abhinav.worldmap.data

import dev.abhinav.worldmap.domain.QuizMode
import dev.abhinav.worldmap.testSettings
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SettingsRepositoryTest {

    @get:Rule val folder = TemporaryFolder()
    private lateinit var file: File

    @Before
    fun setUp() {
        file = File(folder.root, "settings.preferences_pb")
    }

    @Test
    fun `nothing saved gives the defaults`() = runTest {
        assertEquals(
            Settings(ThemeMode.SYSTEM, emptySet(), emptyMap()),
            testSettings(file, backgroundScope).settings.first(),
        )
    }

    @Test
    fun `everything survives a restart`() = runTest {
        val firstRun = Job()
        with(testSettings(file, CoroutineScope(backgroundScope.coroutineContext + firstRun))) {
            setThemeMode(ThemeMode.DARK)
            toggleLearned("FR")
            toggleLearned("KE")
            toggleLearned("FR")
            recordScore(QuizMode.FLAG, 7)
        }
        firstRun.cancelAndJoin()

        assertEquals(
            Settings(ThemeMode.DARK, setOf("KE"), mapOf(QuizMode.FLAG to 7)),
            testSettings(file, backgroundScope).settings.first(),
        )
    }

    @Test
    fun `best score is replaced only by a higher one`() = runTest {
        val settings = testSettings(file, backgroundScope)

        assertNull(settings.recordScore(QuizMode.CAPITAL, 0))
        assertEquals(0, settings.recordScore(QuizMode.CAPITAL, 6))
        assertEquals(6, settings.recordScore(QuizMode.CAPITAL, 4))

        assertEquals(mapOf(QuizMode.CAPITAL to 6), settings.settings.first().bestScores)
    }
}
