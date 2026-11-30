package au.edu.jcu.cppsteps.data

import androidx.room.*
import au.edu.jcu.cppsteps.model.*
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "questions")
data class QuestionEntity(@PrimaryKey val id: String, val topicId: String, val difficulty: String,
    val prompt: String, val promptZh: String, val code: String, val options: List<String>,
    val optionsZh: List<String>, val correctIndex: Int, val explanation: String, val explanationZh: String) {
    fun domain() = Question(id, topicId, Difficulty.valueOf(difficulty), prompt, promptZh, code,
        options, optionsZh, correctIndex, explanation, explanationZh)
    companion object {
        fun from(q: Question) = QuestionEntity(q.id, q.topicId, q.difficulty.name, q.prompt, q.promptZh,
            q.code, q.options, q.optionsZh, q.correctIndex, q.explanation, q.explanationZh)
    }
}
@Entity(tableName = "sessions")
data class SessionEntity(@PrimaryKey val id: String, val questionIds: List<String>, val position: Int,
    val status: String, val startedAt: Long, val completedAt: Long?) {
    fun domain() = StudySession(id, questionIds, position, SessionStatus.valueOf(status), startedAt, completedAt)
}
@Entity(tableName = "answers", foreignKeys = [ForeignKey(entity = SessionEntity::class,
    parentColumns = ["id"], childColumns = ["sessionId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("sessionId"), Index(value = ["sessionId", "questionId"], unique = true), Index("questionId")])
data class AnswerEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, val sessionId: String,
    val questionId: String, val topicId: String, val selectedIndex: Int, val correct: Boolean,
    val answeredAt: Long) {
    fun domain() = Answer(id, sessionId, questionId, topicId, selectedIndex, correct, answeredAt)
}
@Entity(tableName = "lesson_progress")
data class LessonProgressEntity(@PrimaryKey val topicId: String, val completedAt: Long)
@Entity(tableName = "online_challenges")
data class ChallengeEntity(@PrimaryKey val topicId: String, val title: String, val body: String,
    val sourceUrl: String, val fetchedAt: Long) {
    fun domain() = OnlineChallenge(topicId, title, body, sourceUrl, fetchedAt)
}
class ListConverters {
    private val gson = Gson()
    @TypeConverter fun encode(values: List<String>): String = gson.toJson(values)
    @TypeConverter fun decode(value: String): List<String> = gson.fromJson(value,
        object : TypeToken<List<String>>() {}.type)
}

@Dao
interface LearningDao {
    @Query("SELECT * FROM questions ORDER BY id") fun observeQuestions(): Flow<List<QuestionEntity>>
    @Query("SELECT * FROM questions ORDER BY id") suspend fun questions(): List<QuestionEntity>
    @Query("SELECT * FROM questions WHERE id = :id") suspend fun question(id: String): QuestionEntity?
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun seed(rows: List<QuestionEntity>)
    @Query("SELECT * FROM sessions ORDER BY startedAt DESC") fun observeSessions(): Flow<List<SessionEntity>>
    @Query("SELECT * FROM sessions WHERE id = :id") fun observeSession(id: String): Flow<SessionEntity?>
    @Query("SELECT * FROM sessions WHERE id = :id") suspend fun session(id: String): SessionEntity?
    @Query("SELECT * FROM sessions WHERE status = 'ACTIVE' ORDER BY startedAt DESC LIMIT 1") suspend fun active(): SessionEntity?
    @Insert suspend fun insertSession(row: SessionEntity)
    @Update suspend fun updateSession(row: SessionEntity)
    @Query("SELECT * FROM answers ORDER BY id") fun observeAnswers(): Flow<List<AnswerEntity>>
    @Query("SELECT * FROM answers ORDER BY id") suspend fun answers(): List<AnswerEntity>
    @Query("SELECT * FROM answers WHERE sessionId = :id ORDER BY id") fun observeSessionAnswers(id: String): Flow<List<AnswerEntity>>
    @Query("SELECT * FROM answers WHERE sessionId = :id AND questionId = :questionId LIMIT 1")
    suspend fun answer(id: String, questionId: String): AnswerEntity?
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertAnswer(row: AnswerEntity): Long
    @Query("SELECT * FROM lesson_progress") fun observeLessons(): Flow<List<LessonProgressEntity>>
    @Upsert suspend fun completeLesson(row: LessonProgressEntity)
    @Query("SELECT * FROM online_challenges") fun observeChallenges(): Flow<List<ChallengeEntity>>
    @Upsert suspend fun saveChallenge(row: ChallengeEntity)
    @Query("DELETE FROM sessions") suspend fun clearSessions()
    @Query("DELETE FROM lesson_progress") suspend fun clearLessons()
    @Query("DELETE FROM online_challenges") suspend fun clearChallenges()
}

@Database(entities = [QuestionEntity::class, SessionEntity::class, AnswerEntity::class,
    LessonProgressEntity::class, ChallengeEntity::class], version = 1, exportSchema = true)
@TypeConverters(ListConverters::class)
abstract class LearningDatabase : RoomDatabase() { abstract fun dao(): LearningDao }
