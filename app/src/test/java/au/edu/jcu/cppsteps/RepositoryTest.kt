package au.edu.jcu.cppsteps

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import au.edu.jcu.cppsteps.data.*
import au.edu.jcu.cppsteps.model.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class RepositoryTest {
    private lateinit var db: LearningDatabase
    private lateinit var repo: RoomLearningRepository
    private lateinit var context: Context
    private var failDownload = false
    private val source = object : ChallengeSource {
        override suspend fun fetch(topic: Topic): OnlineChallenge {
            if (failDownload) throw LearningException(Problem.NETWORK)
            return OnlineChallenge(topic.id, "Challenge", "Cached instructions", "https://example.org/lesson", 100)
        }
    }
    @Before fun setup() = runBlocking {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, LearningDatabase::class.java).build()
        repo = repository(db)
        repo.initialise()
    }
    private fun repository(database: LearningDatabase) =
        RoomLearningRepository(database, source, { SeedQuestions.read(context) }, { 100L })
    @After fun close() { db.close() }
    private suspend fun detail(id: String) = repo.observeSession(id).first { it != null }!!

    @Test fun duplicateStartAndSubmitKeepOneSessionAndFirstAnswer() = runBlocking {
        val id = repo.start(SessionConfig(count = 1))
        assertEquals(id, repo.start(SessionConfig(count = 5)))
        val q = detail(id).question!!
        val wrong = (q.correctIndex + 1) % 4
        repo.submit(id, q.id, wrong)
        repo.submit(id, q.id, q.correctIndex)
        val answers = repo.answers.first()
        assertEquals(1, answers.size)
        assertEquals(wrong, answers.single().selectedIndex)
        assertFalse(answers.single().correct)
        repo.advance(id)
        repo.advance(id)
        assertEquals(SessionStatus.COMPLETED, detail(id).session.status)
    }

    @Test fun cannotSkipUnansweredQuestion() = runBlocking {
        val id = repo.start(SessionConfig(count = 2))
        try { repo.advance(id); fail("An answer is required") } catch (_: IllegalStateException) { }
        assertEquals(0, detail(id).session.position)
        assertTrue(repo.answers.first().isEmpty())
    }

    @Test fun wrongQuestionAndInvalidOptionCannotChangeProgress() = runBlocking {
        val id = repo.start(SessionConfig(count = 2))
        val current = detail(id)
        try { repo.submit(id, current.questions[1].id, 0); fail("Must answer current question") }
        catch (_: IllegalStateException) { }
        try { repo.submit(id, current.question!!.id, -1); fail("Must select a valid option") }
        catch (_: IllegalArgumentException) { }
        assertTrue(repo.answers.first().isEmpty())
    }

    @Test fun abandonedSessionKeepsSubmittedStatisticsAndAllowsNewSession() = runBlocking {
        val id = repo.start(SessionConfig(count = 2))
        val q = detail(id).question!!
        repo.submit(id, q.id, q.correctIndex)
        repo.abandon(id)
        val summary = LearningRules.summary(repo.answers.first(), repo.sessions.first())
        assertEquals(1, summary.answered)
        assertEquals(0, summary.completedSessions)
        assertNotEquals(id, repo.start(SessionConfig()))
    }

    @Test fun failedRefreshRetainsSavedChallengeAndClearProgressRetainsCurriculum() = runBlocking {
        repo.refreshChallenge("basics")
        repo.markLesson("basics")
        val id = repo.start(SessionConfig(count = 1))
        val q = detail(id).question!!
        repo.submit(id, q.id, 0)
        failDownload = true
        try { repo.refreshChallenge("basics"); fail("Expected network error") }
        catch (e: LearningException) { assertEquals(Problem.NETWORK, e.problem) }
        assertEquals("Cached instructions", repo.challenges.first().single().body)
        repo.clearProgress()
        assertTrue(repo.answers.first().isEmpty())
        assertTrue(repo.sessions.first().isEmpty())
        assertTrue(repo.completedLessons.first().isEmpty())
        assertEquals(36, repo.questions.first().size)
        assertEquals(1, repo.challenges.first().size)
        repo.clearDownloads()
        assertTrue(repo.challenges.first().isEmpty())
    }

    @Test fun correctingMistakeRemovesItFromNextReview() = runBlocking {
        val id = repo.start(SessionConfig(count = 1))
        val q = detail(id).question!!
        repo.submit(id, q.id, (q.correctIndex + 1) % 4)
        repo.advance(id)
        val review = repo.start(SessionConfig(reviewOnly = true))
        assertEquals(listOf(q.id), detail(review).questions.map { it.id })
        repo.submit(review, q.id, q.correctIndex)
        repo.advance(review)
        assertTrue(LearningRules.latestMistakes(repo.answers.first()).isEmpty())
        try { repo.start(SessionConfig(reviewOnly = true)); fail("Nothing left to review") }
        catch (e: LearningException) { assertEquals(Problem.NO_QUESTIONS, e.problem) }
    }

    @Test fun fileDatabaseReopensWithAnswersAndCurrentPositionIntact() = runBlocking {
        val name = "reopen-test.db"
        context.deleteDatabase(name)
        var disk = Room.databaseBuilder(context, LearningDatabase::class.java, name).build()
        try {
            var r = repository(disk)
            r.initialise()
            val id = r.start(SessionConfig(count = 2))
            val first = r.observeSession(id).first { it != null }!!.question!!
            r.submit(id, first.id, first.correctIndex)
            r.advance(id)
            val second = r.observeSession(id).first { it?.session?.position == 1 }!!.question!!
            r.submit(id, second.id, (second.correctIndex + 1) % 4)
            disk.close()
            disk = Room.databaseBuilder(context, LearningDatabase::class.java, name).build()
            r = repository(disk)
            r.initialise() // Seeding again must not erase records.
            val restored = r.observeSession(id).first { it != null }!!
            assertEquals(1, restored.session.position)
            assertEquals(second.id, restored.currentAnswer!!.questionId)
            assertEquals(2, restored.answers.size)
            assertEquals(id, r.start(SessionConfig()))
        } finally { disk.close(); context.deleteDatabase(name) }
    }
}
