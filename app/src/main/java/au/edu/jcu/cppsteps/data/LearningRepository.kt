package au.edu.jcu.cppsteps.data

import android.content.Context
import androidx.room.withTransaction
import au.edu.jcu.cppsteps.model.*
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.*
import java.util.UUID

interface LearningRepository {
    val questions: Flow<List<Question>>
    val answers: Flow<List<Answer>>
    val sessions: Flow<List<StudySession>>
    val completedLessons: Flow<Set<String>>
    val challenges: Flow<List<OnlineChallenge>>
    suspend fun initialise()
    suspend fun start(config: SessionConfig): String
    fun observeSession(id: String): Flow<SessionDetail?>
    suspend fun submit(sessionId: String, questionId: String, index: Int)
    suspend fun advance(sessionId: String)
    suspend fun abandon(sessionId: String)
    suspend fun markLesson(topicId: String)
    suspend fun refreshChallenge(topicId: String)
    suspend fun clearProgress()
    suspend fun clearDownloads()
}

class RoomLearningRepository(private val database: LearningDatabase,
    private val source: ChallengeSource, private val seedLoader: suspend () -> List<Question>,
    private val now: () -> Long = System::currentTimeMillis) : LearningRepository {
    private val dao = database.dao()
    override val questions = dao.observeQuestions().map { it.map(QuestionEntity::domain) }
    override val answers = dao.observeAnswers().map { it.map(AnswerEntity::domain) }
    override val sessions = dao.observeSessions().map { it.map(SessionEntity::domain) }
    override val completedLessons = dao.observeLessons().map { it.map { row -> row.topicId }.toSet() }
    override val challenges = dao.observeChallenges().map { it.map(ChallengeEntity::domain) }

    override suspend fun initialise() {
        val seed = seedLoader().onEach { it.validate() }
        require(seed.isNotEmpty() && seed.map { it.id }.distinct().size == seed.size)
        database.withTransaction { dao.seed(seed.map(QuestionEntity::from)) }
    }

    /** The transaction preserves one unfinished session and makes repeated start taps idempotent. */
    override suspend fun start(config: SessionConfig): String = database.withTransaction {
        val active = dao.active()
        if (active != null) return@withTransaction active.id
        val selected = LearningRules.select(dao.questions().map(QuestionEntity::domain),
            dao.answers().map(AnswerEntity::domain), config, now())
        if (selected.isEmpty()) throw LearningException(Problem.NO_QUESTIONS)
        val id = UUID.randomUUID().toString()
        dao.insertSession(SessionEntity(id, selected.map { it.id }, 0, SessionStatus.ACTIVE.name, now(), null))
        id
    }

    override fun observeSession(id: String): Flow<SessionDetail?> = combine(
        dao.observeSession(id), dao.observeSessionAnswers(id), questions
    ) { row, records, all ->
        row?.let { session ->
            val lookup = all.associateBy { it.id }
            val ordered = session.questionIds.mapNotNull(lookup::get)
            if (ordered.size == session.questionIds.size) SessionDetail(session.domain(), ordered,
                records.map(AnswerEntity::domain)) else null
        }
    }

    override suspend fun submit(sessionId: String, questionId: String, index: Int) {
        database.withTransaction {
            val session = dao.session(sessionId) ?: throw LearningException(Problem.STORAGE)
            check(session.status == SessionStatus.ACTIVE.name)
            check(session.questionIds.getOrNull(session.position) == questionId)
            val question = dao.question(questionId)?.domain() ?: throw LearningException(Problem.STORAGE)
            val correct = LearningRules.validateSelection(question, index)
            // A saved answer cannot be replaced by repeated taps or a restarted activity.
            if (dao.answer(sessionId, questionId) == null) {
                dao.insertAnswer(AnswerEntity(sessionId = sessionId, questionId = questionId,
                    topicId = question.topicId, selectedIndex = index, correct = correct, answeredAt = now()))
            }
        }
    }

    override suspend fun advance(sessionId: String) {
        database.withTransaction {
            val row = dao.session(sessionId) ?: throw LearningException(Problem.STORAGE)
            if (row.status != SessionStatus.ACTIVE.name) return@withTransaction
            val id = row.questionIds.getOrNull(row.position) ?: throw LearningException(Problem.STORAGE)
            check(dao.answer(sessionId, id) != null) { "Answer before advancing" }
            dao.updateSession(if (row.position + 1 == row.questionIds.size)
                row.copy(status = SessionStatus.COMPLETED.name, completedAt = now())
            else row.copy(position = row.position + 1))
        }
    }
    override suspend fun abandon(sessionId: String) {
        database.withTransaction {
            dao.session(sessionId)?.takeIf { it.status == SessionStatus.ACTIVE.name }?.let {
                dao.updateSession(it.copy(status = SessionStatus.ABANDONED.name))
            }
        }
    }
    override suspend fun markLesson(topicId: String) {
        require(Topics.find(topicId) != null)
        dao.completeLesson(LessonProgressEntity(topicId, now()))
    }
    override suspend fun refreshChallenge(topicId: String) {
        val topic = Topics.find(topicId) ?: throw LearningException(Problem.CONTENT)
        val result = source.fetch(topic)
        dao.saveChallenge(ChallengeEntity(result.topicId, result.title, result.body, result.sourceUrl, result.fetchedAt))
    }
    override suspend fun clearProgress() = database.withTransaction {
        dao.clearSessions() // Room's foreign key cascades also remove answers.
        dao.clearLessons()
    }
    override suspend fun clearDownloads() { dao.clearChallenges() }
}

object SeedQuestions {
    fun fromJson(json: String): List<Question> = Gson().fromJson<List<Question>>(json,
        object : TypeToken<List<Question>>() {}.type).onEach { it.validate() }
    fun read(context: Context): List<Question> = context.assets.open("questions.json").bufferedReader()
        .use { fromJson(it.readText()) }
}
