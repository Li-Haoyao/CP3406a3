package au.edu.jcu.cppsteps.model

import kotlin.random.Random

object LearningRules {
    fun latestMistakes(answers: List<Answer>): Set<String> = answers.groupBy { it.questionId }
        .mapValues { (_, history) -> history.maxBy { it.id } }
        .filterValues { !it.correct }.keys

    fun summary(answers: List<Answer>, sessions: List<StudySession>) = ProgressSummary(
        answers.size, answers.count { it.correct }, sessions.count { it.status == SessionStatus.COMPLETED },
        latestMistakes(answers))

    fun select(questions: List<Question>, answers: List<Answer>, config: SessionConfig,
        seed: Long): List<Question> {
        require(config.count in 1..10)
        val mistakes = latestMistakes(answers)
        return questions.filter {
            (config.topicId == null || it.topicId == config.topicId) &&
                (config.reviewOnly || it.difficulty == config.difficulty) &&
                (!config.reviewOnly || it.id in mistakes)
        }.shuffled(Random(seed)).take(config.count)
    }

    fun validateSelection(question: Question, index: Int): Boolean {
        require(index in question.options.indices) { "Invalid answer index" }
        return index == question.correctIndex
    }
}
