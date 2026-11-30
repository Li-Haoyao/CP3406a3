package au.edu.jcu.cppsteps

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import au.edu.jcu.cppsteps.data.*
import au.edu.jcu.cppsteps.model.*
import au.edu.jcu.cppsteps.ui.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Host-side GUI checks: real Compose semantics, ViewModels and Room; no public network. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ComposeFlowTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private lateinit var db: LearningDatabase
    private lateinit var repo: RoomLearningRepository
    private val store = ViewModelStore()
    private val preferences = object : PreferenceStore {
        val state = MutableStateFlow(LearningPreferences())
        override val preferences: Flow<LearningPreferences> = state
        override suspend fun save(value: LearningPreferences) { state.value = value }
    }
    @Before fun setup() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        db = Room.inMemoryDatabaseBuilder(context, LearningDatabase::class.java).build()
        val noNetwork = object : ChallengeSource {
            override suspend fun fetch(topic: Topic): OnlineChallenge = throw LearningException(Problem.NETWORK)
        }
        repo = RoomLearningRepository(db, noNetwork, { SeedQuestions.read(context) })
        runBlocking { repo.initialise() }
    }
    @After fun close() { store.clear(); db.close() }
    private fun launchApp() {
        val vm = ViewModelProvider(store, LearningViewModel.factory(repo, preferences))[LearningViewModel::class.java]
        compose.setContent {
            val prefs by preferences.preferences.collectAsState(initial = LearningPreferences())
            CppTheme(prefs) { CppStepsApp(vm, repo) }
        }
        compose.waitUntil(15_000) { compose.onAllNodesWithTag("home_start").fetchSemanticsNodes().isNotEmpty() }
    }
    private fun capture(name: String) {
        val file = File("build/outputs/host-screenshots/$name.png")
        file.parentFile?.mkdirs()
        compose.waitForIdle()
        compose.runOnIdle {
            val view = compose.activity.window.decorView
            val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(Canvas(bitmap))
            file.outputStream().use { stream -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream) }
            bitmap.recycle()
        }
    }

    @Test fun tabsOpenLessonsAndLanguageChangesImmediately() {
        launchApp()
        capture("home")
        compose.onNodeWithTag("nav_learn").performClick()
        compose.onNodeWithTag("topic_search").assertExists()
        capture("learn")
        compose.onNodeWithText("Values & variables").performClick()
        compose.onNodeWithTag("lesson_screen").performScrollToNode(hasTestTag("mark_read"))
        compose.onNodeWithTag("mark_read").performClick()
        compose.waitUntil(10_000) { runBlocking { repo.completedLessons.first().contains("basics") } }
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithTag("nav_settings").performClick()
        compose.onNodeWithTag("language_zh").performScrollTo().performClick()
        compose.onNodeWithText("语言").assertExists()
        capture("settings-chinese")
        compose.onNodeWithTag("nav_stats").performClick()
        compose.onNodeWithTag("statistics_screen").assertExists()
        capture("statistics-chinese")
    }

    @Test fun canSubmitSeeExplanationAndFinishIntoStatistics() {
        preferences.state.value = LearningPreferences(questionCount = 1)
        launchApp()
        compose.onNodeWithTag("home_start").performClick()
        compose.waitUntil(15_000) { compose.onAllNodesWithTag("quiz_screen").fetchSemanticsNodes().isNotEmpty() }
        capture("practice")
        compose.onNodeWithTag("quiz_screen").performScrollToNode(hasTestTag("submit_answer"))
        compose.onNodeWithTag("submit_answer").assertIsNotEnabled()
        compose.onNodeWithTag("option_0").performScrollTo().performClick()
        compose.onNodeWithTag("submit_answer").performScrollTo().performClick()
        compose.waitUntil(15_000) { runBlocking { repo.answers.first().size == 1 } }
        compose.onNodeWithTag("quiz_screen").performScrollToNode(hasTestTag("answer_feedback"))
        compose.onNodeWithTag("answer_feedback").assertIsDisplayed()
        compose.onNodeWithTag("option_0").performScrollTo().assertIsNotEnabled()
        compose.onNodeWithTag("quiz_screen").performScrollToNode(hasTestTag("next_question"))
        compose.onNodeWithTag("next_question").performClick()
        compose.waitUntil(15_000) { compose.onAllNodesWithTag("quiz_result").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("result_statistics").performScrollTo().performClick()
        compose.onNodeWithTag("completed_count").assertExists()
        assertEquals(1, runBlocking { repo.sessions.first().count { it.status == SessionStatus.COMPLETED } })
    }

    @Test fun deletingHistoryNeedsConfirmationAndClearsAnswers() {
        runBlocking {
            val id = repo.start(SessionConfig(count = 1))
            val q = repo.observeSession(id).first { it != null }!!.question!!
            repo.submit(id, q.id, q.correctIndex); repo.advance(id)
        }
        launchApp()
        compose.onNodeWithTag("nav_settings").performClick()
        compose.onNodeWithTag("settings_screen").performScrollToNode(hasTestTag("clear_progress"))
        compose.onNodeWithTag("clear_progress").performClick()
        assertEquals(1, runBlocking { repo.answers.first().size })
        compose.onNodeWithTag("confirm_clear").performClick()
        compose.waitUntil(10_000) { runBlocking { repo.answers.first().isEmpty() } }
        assertEquals(36, runBlocking { repo.questions.first().size })
    }
}
