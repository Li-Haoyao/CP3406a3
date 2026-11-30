package au.edu.jcu.cppsteps

import au.edu.jcu.cppsteps.data.*
import au.edu.jcu.cppsteps.model.*
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import java.util.concurrent.TimeUnit

class ChallengeSourceTest {
    private lateinit var server: MockWebServer
    private lateinit var source: ChallengeSource
    @Before fun setup() {
        server = MockWebServer()
        server.start()
        val api = Retrofit.Builder().baseUrl(server.url("/"))
            .client(OkHttpClient.Builder().readTimeout(2, TimeUnit.SECONDS).build())
            .build().create(ChallengeApi::class.java)
        source = ExercismChallengeSource(api) { 123L }
    }
    @After fun close() { server.shutdown() }
    @Test fun downloadsRealServicePathAndRetainsSourceAttribution() = runBlocking {
        server.enqueue(MockResponse().setBody("# Hello world\nWrite a greeting."))
        val result = source.fetch(Topics.all.first())
        assertEquals("# Hello world\nWrite a greeting.", result.body)
        assertEquals(123L, result.fetchedAt)
        assertTrue(result.sourceUrl.contains("exercism/cpp/blob/main"))
        assertEquals("/exercises/practice/hello-world/.docs/instructions.md", server.takeRequest().path)
    }
    private suspend fun expect(problem: Problem) {
        try { source.fetch(Topics.all.first()); fail("Expected $problem") }
        catch (e: LearningException) { assertEquals(problem, e.problem) }
    }
    @Test fun rateLimitsHaveSpecificError() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(429)); expect(Problem.RATE_LIMIT)
    }
    @Test fun missingOrUnavailableServiceIsReported() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(404)); expect(Problem.SERVICE)
        server.enqueue(MockResponse().setResponseCode(503)); expect(Problem.SERVICE)
    }
    @Test fun rejectsBlankOrHtmlResponses() = runBlocking {
        server.enqueue(MockResponse().setBody("   ")); expect(Problem.CONTENT)
        server.enqueue(MockResponse().setBody("<!DOCTYPE html><html>Sign in</html>")); expect(Problem.CONTENT)
    }
    @Test fun boundsBothKnownAndChunkedPayloads() = runBlocking {
        val oversized = "x".repeat(ExercismChallengeSource.MAX_CHARS + 1)
        server.enqueue(MockResponse().setBody(oversized)); expect(Problem.CONTENT)
        server.enqueue(MockResponse().setChunkedBody(oversized, 4096)); expect(Problem.CONTENT)
    }
}
