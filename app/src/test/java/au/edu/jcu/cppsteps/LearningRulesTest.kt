package au.edu.jcu.cppsteps

import au.edu.jcu.cppsteps.data.SeedQuestions
import au.edu.jcu.cppsteps.model.*
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class LearningRulesTest {
    private val bank get() = SeedQuestions.fromJson(File("src/main/assets/questions.json").readText())
    private fun answer(id: Long, q: String, correct: Boolean, at: Long = 100) =
        Answer(id, "session", q, "basics", 0, correct, at)

    @Test fun originalBankHasBilingualValidatedQuestionsForEveryTopic() {
        val questions = bank
        assertEquals(36, questions.size)
        assertEquals(36, questions.map { it.id }.distinct().size)
        Topics.all.forEach { topic ->
            assertEquals(6, questions.count { it.topicId == topic.id })
            assertEquals(4, questions.count { it.topicId == topic.id && it.difficulty == Difficulty.FOUNDATION })
            assertEquals(2, questions.count { it.topicId == topic.id && it.difficulty == Difficulty.INTERMEDIATE })
        }
        questions.forEach { assertEquals(it, it.validate()) }
    }

    @Test fun latestAttemptResolvesMistakeEvenWhenTimestampsTieOrGoBackwards() {
        val history = listOf(answer(1, "basics-1", false, 200), answer(2, "basics-1", true, 100),
            answer(3, "basics-2", true), answer(4, "basics-2", false))
        assertEquals(setOf("basics-2"), LearningRules.latestMistakes(history))
    }

    @Test fun initialAccuracyIsUndefinedAndCompletedCountExcludesUnfinishedSessions() {
        assertNull(LearningRules.summary(emptyList(), emptyList()).accuracy)
        val sessions = SessionStatus.entries.map { StudySession(it.name, listOf("q"), 0, it, 0, null) }
        val summary = LearningRules.summary(listOf(answer(1, "a", true), answer(2, "b", false), answer(3, "c", true)), sessions)
        assertEquals(66, summary.accuracy)
        assertEquals(3, summary.answered)
        assertEquals(1, summary.completedSessions)
    }

    @Test fun topicPracticeUsesRequestedDifficultyAndNeverDuplicatesQuestions() {
        val selected = LearningRules.select(bank, emptyList(), SessionConfig("pointers", Difficulty.FOUNDATION, 10), 42)
        assertEquals(4, selected.size)
        assertTrue(selected.all { it.topicId == "pointers" && it.difficulty == Difficulty.FOUNDATION })
        assertEquals(selected.size, selected.map { it.id }.distinct().size)
    }

    @Test fun reviewFindsUnresolvedMistakesAcrossDifficultyLevels() {
        val hard = bank.first { it.difficulty == Difficulty.INTERMEDIATE }
        val easy = bank.first { it.difficulty == Difficulty.FOUNDATION }
        val history = listOf(answer(1, hard.id, false), answer(2, easy.id, false), answer(3, easy.id, true))
        val result = LearningRules.select(bank, history, SessionConfig(reviewOnly = true), 42)
        assertEquals(listOf(hard.id), result.map { it.id })
    }

    @Test fun reviewingWithoutMistakesReturnsNoQuestions() {
        assertTrue(LearningRules.select(bank, emptyList(), SessionConfig(reviewOnly = true), 42).isEmpty())
    }

    @Test fun answerValidationRejectsInvalidIndexAndChecksCorrectOption() {
        val q = bank.first()
        assertTrue(LearningRules.validateSelection(q, q.correctIndex))
        assertFalse(LearningRules.validateSelection(q, (q.correctIndex + 1) % 4))
        assertThrows(IllegalArgumentException::class.java) { LearningRules.validateSelection(q, 4) }
    }

    @Test fun invalidQuestionCannotBeSeeded() {
        assertThrows(IllegalArgumentException::class.java) { bank.first().copy(topicId = "missing").validate() }
        assertThrows(IllegalArgumentException::class.java) { bank.first().copy(optionsZh = listOf("一")).validate() }
    }
}
