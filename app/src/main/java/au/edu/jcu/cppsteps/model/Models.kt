package au.edu.jcu.cppsteps.model

enum class Language { EN, ZH;
    fun choose(english: String, chinese: String) = if (this == ZH) chinese else english
}
enum class Difficulty { FOUNDATION, INTERMEDIATE }
enum class ThemeMode { SYSTEM, LIGHT, DARK }
data class LearningPreferences(
    val language: Language = Language.EN,
    val difficulty: Difficulty = Difficulty.FOUNDATION,
    val questionCount: Int = 5,
    val theme: ThemeMode = ThemeMode.SYSTEM
)
data class Topic(val id: String, val title: String, val titleZh: String,
    val summary: String, val summaryZh: String, val exercise: String,
    val paragraphs: List<String>, val paragraphsZh: List<String>, val code: String)

data class Question(
    val id: String, val topicId: String, val difficulty: Difficulty,
    val prompt: String, val promptZh: String, val code: String,
    val options: List<String>, val optionsZh: List<String>, val correctIndex: Int,
    val explanation: String, val explanationZh: String,
    val expectedOutput: String? = null
) {
    fun validate(): Question {
        require(id.matches(Regex("[a-z0-9-]{1,60}")))
        require(Topics.all.any { it.id == topicId })
        require(prompt.isNotBlank() && promptZh.isNotBlank())
        require(options.size == 4 && optionsZh.size == 4)
        require(options.all { it.isNotBlank() } && optionsZh.all { it.isNotBlank() })
        require(correctIndex in options.indices)
        require(explanation.isNotBlank() && explanationZh.isNotBlank())
        return this
    }
}
enum class SessionStatus { ACTIVE, COMPLETED, ABANDONED }
data class StudySession(val id: String, val questionIds: List<String>, val position: Int,
    val status: SessionStatus, val startedAt: Long, val completedAt: Long?)
data class Answer(val id: Long, val sessionId: String, val questionId: String,
    val topicId: String, val selectedIndex: Int, val correct: Boolean, val answeredAt: Long)
data class SessionDetail(val session: StudySession, val questions: List<Question>, val answers: List<Answer>) {
    val question: Question? get() = questions.getOrNull(session.position)
    val currentAnswer: Answer? get() = answers.firstOrNull { it.questionId == question?.id }
    val score: Int get() = answers.count { it.correct }
}
data class SessionConfig(val topicId: String? = null, val difficulty: Difficulty = Difficulty.FOUNDATION,
    val count: Int = 5, val reviewOnly: Boolean = false)
data class OnlineChallenge(val topicId: String, val title: String, val body: String,
    val sourceUrl: String, val fetchedAt: Long)
data class ProgressSummary(val answered: Int, val correct: Int, val completedSessions: Int,
    val mistakes: Set<String>) {
    val accuracy: Int? get() = if (answered == 0) null else (correct * 100.0 / answered).toInt()
}
enum class Problem { NETWORK, RATE_LIMIT, SERVICE, CONTENT, STORAGE, NO_QUESTIONS }
class LearningException(val problem: Problem) : Exception(problem.name)
