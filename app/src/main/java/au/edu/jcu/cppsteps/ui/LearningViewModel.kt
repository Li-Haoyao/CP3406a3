package au.edu.jcu.cppsteps.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import au.edu.jcu.cppsteps.data.*
import au.edu.jcu.cppsteps.model.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.IOException

data class LearningState(val questions: List<Question> = emptyList(), val answers: List<Answer> = emptyList(),
    val sessions: List<StudySession> = emptyList(), val lessons: Set<String> = emptySet(),
    val challenges: List<OnlineChallenge> = emptyList()) {
    val summary get() = LearningRules.summary(answers, sessions)
    val active get() = sessions.firstOrNull { it.status == SessionStatus.ACTIVE }
}
sealed interface LearningEvent {
    data class OpenQuiz(val id: String) : LearningEvent
    data class Error(val problem: Problem) : LearningEvent
    data class Notice(val type: NoticeType) : LearningEvent
}
enum class NoticeType { LESSON_SAVED, PROGRESS_CLEARED, DOWNLOADS_CLEARED, DOWNLOAD_SAVED }

class LearningViewModel(private val repository: LearningRepository,
    private val preferencesStore: PreferenceStore) : ViewModel() {
    val preferences = preferencesStore.preferences.stateIn(viewModelScope,
        SharingStarted.WhileSubscribed(5000), LearningPreferences())
    val state = combine(repository.questions, repository.answers, repository.sessions,
        repository.completedLessons, repository.challenges) { q, a, s, l, c -> LearningState(q, a, s, l, c) }
        .catch { emit(LearningState()); eventsMutable.emit(LearningEvent.Error(Problem.STORAGE)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LearningState())
    private val eventsMutable = MutableSharedFlow<LearningEvent>(extraBufferCapacity = 4)
    val events = eventsMutable.asSharedFlow()
    val busy = MutableStateFlow(false)
    val loadingTopic = MutableStateFlow<String?>(null)
    val initialisationFailed = MutableStateFlow(false)
    private val settingsMutex = Mutex()
    init { initialise() }

    fun initialise() {
        initialisationFailed.value = false
        viewModelScope.launch {
            try { repository.initialise() }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { initialisationFailed.value = true }
        }
    }
    fun start(topicId: String? = null, reviewOnly: Boolean = false) {
        if (busy.value) return
        busy.value = true
        viewModelScope.launch {
            try {
                val p = preferencesStore.preferences.first()
                val id = repository.start(SessionConfig(topicId, p.difficulty, p.questionCount, reviewOnly))
                eventsMutable.emit(LearningEvent.OpenQuiz(id))
            } catch (e: CancellationException) { throw e
            } catch (e: Exception) { eventsMutable.emit(LearningEvent.Error(problem(e)))
            } finally { busy.value = false }
        }
    }
    fun changePreferences(change: (LearningPreferences) -> LearningPreferences) {
        viewModelScope.launch {
            try { settingsMutex.withLock { preferencesStore.save(change(preferencesStore.preferences.first())) } }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { eventsMutable.emit(LearningEvent.Error(Problem.STORAGE)) }
        }
    }
    fun markLesson(id: String) = action { repository.markLesson(id); LearningEvent.Notice(NoticeType.LESSON_SAVED) }
    fun clearProgress() = action { repository.clearProgress(); LearningEvent.Notice(NoticeType.PROGRESS_CLEARED) }
    fun clearDownloads() = action { repository.clearDownloads(); LearningEvent.Notice(NoticeType.DOWNLOADS_CLEARED) }
    private fun action(block: suspend () -> LearningEvent) {
        if (busy.value) return
        busy.value = true
        viewModelScope.launch {
            try { eventsMutable.emit(block()) }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) { eventsMutable.emit(LearningEvent.Error(problem(e))) }
            finally { busy.value = false }
        }
    }
    fun refreshChallenge(id: String) {
        if (loadingTopic.value != null) return
        loadingTopic.value = id
        viewModelScope.launch {
            try { repository.refreshChallenge(id); eventsMutable.emit(LearningEvent.Notice(NoticeType.DOWNLOAD_SAVED)) }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) { eventsMutable.emit(LearningEvent.Error(problem(e))) }
            finally { loadingTopic.value = null }
        }
    }
    companion object {
        fun factory(repository: LearningRepository, preferences: PreferenceStore) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                require(modelClass.isAssignableFrom(LearningViewModel::class.java))
                return LearningViewModel(repository, preferences) as T
            }
        }
    }
}

private fun problem(e: Exception) = when (e) {
    is LearningException -> e.problem
    is IOException -> Problem.NETWORK
    else -> Problem.STORAGE
}
data class QuizState(val loading: Boolean = true, val detail: SessionDetail? = null, val problem: Problem? = null)
class QuizViewModel(private val repository: LearningRepository, private val sessionId: String) : ViewModel() {
    val state = repository.observeSession(sessionId).map { QuizState(false, it) }
        .catch { emit(QuizState(false, problem = Problem.STORAGE)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), QuizState())
    val busy = MutableStateFlow(false)
    val error = MutableStateFlow<Problem?>(null)
    fun clearError() { error.value = null }
    fun submit(questionId: String, index: Int) = act {
        repository.submit(sessionId, questionId, index)
        repository.observeSession(sessionId).first { it?.currentAnswer != null }
    }
    fun advance() = act {
        val oldPosition = state.value.detail?.session?.position
        repository.advance(sessionId)
        repository.observeSession(sessionId).first {
            it == null || it.session.position != oldPosition || it.session.status != SessionStatus.ACTIVE
        }
    }
    fun abandon() = act { repository.abandon(sessionId) }
    private fun act(block: suspend () -> Unit) {
        if (busy.value) return
        busy.value = true
        viewModelScope.launch {
            try { block(); error.value = null }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) { error.value = problem(e) }
            finally { busy.value = false }
        }
    }
    companion object {
        fun factory(repository: LearningRepository, id: String) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                require(modelClass.isAssignableFrom(QuizViewModel::class.java))
                return QuizViewModel(repository, id) as T
            }
        }
    }
}
