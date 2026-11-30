package au.edu.jcu.cppsteps.data

import au.edu.jcu.cppsteps.model.*
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Streaming
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

interface ChallengeApi {
    @Streaming
    @GET("exercises/practice/{exercise}/.docs/instructions.md")
    suspend fun instructions(@Path("exercise") exercise: String): Response<ResponseBody>
}
interface ChallengeSource { suspend fun fetch(topic: Topic): OnlineChallenge }

/** Read-only content service. Remote Markdown is displayed as text and never executed. */
class ExercismChallengeSource(private val api: ChallengeApi,
    private val now: () -> Long = System::currentTimeMillis) : ChallengeSource {
    override suspend fun fetch(topic: Topic): OnlineChallenge = withContext(Dispatchers.IO) {
        val response = try { api.instructions(topic.exercise) }
        catch (e: IOException) { throw LearningException(Problem.NETWORK) }
        if (!response.isSuccessful) {
            response.errorBody()?.close()
            throw LearningException(if (response.code() == 429 || response.code() == 403)
                Problem.RATE_LIMIT else Problem.SERVICE)
        }
        val body = response.body() ?: throw LearningException(Problem.CONTENT)
        val content = body.use {
            if (it.contentLength() > MAX_CHARS) throw LearningException(Problem.CONTENT)
            it.charStream().use { reader ->
                val builder = StringBuilder()
                val buffer = CharArray(4096)
                while (true) {
                    val read = reader.read(buffer)
                    if (read < 0) break
                    builder.append(buffer, 0, read)
                    if (builder.length > MAX_CHARS) throw LearningException(Problem.CONTENT)
                }
                builder.toString().trim()
            }
        }
        if (content.startsWith("<!DOCTYPE html", ignoreCase = true) || content.startsWith("<html", ignoreCase = true) || content.isBlank() || content.contains('\u0000')) throw LearningException(Problem.CONTENT)
        OnlineChallenge(topic.id, topic.exercise.replace('-', ' '), content,
            "https://github.com/exercism/cpp/blob/main/exercises/practice/${topic.exercise}/.docs/instructions.md", now())
    }
    companion object { const val MAX_CHARS = 120_000 }
}
