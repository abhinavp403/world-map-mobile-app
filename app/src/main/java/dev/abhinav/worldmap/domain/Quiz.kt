package dev.abhinav.worldmap.domain

import kotlin.random.Random
import kotlinx.serialization.Serializable

const val QUIZ_LENGTH = 10
private const val WRONG_OPTIONS = 3

@Serializable
enum class QuizMode(val key: String) {
    CAPITAL("capital"),
    COUNTRY("country"),
    FLAG("flag");

    fun prompt(country: Country): String = when (this) {
        CAPITAL -> "What is the capital of ${country.name}?"
        COUNTRY -> "${country.capital} is the capital of which country?"
        FLAG -> "Which country does this flag belong to?"
    }

    fun picture(country: Country): String = if (this == COUNTRY) "🏛️" else country.flag

    fun optionText(country: Country): String =
        if (this == CAPITAL) country.capital else country.name
}

@Serializable
data class QuizQuestion(val country: Country, val options: List<Country>)

@Serializable
data class QuizRound(
    val mode: QuizMode,
    val questions: List<QuizQuestion>,
    val index: Int = 0,
    val score: Int = 0,
    val streak: Int = 0,
    val longestStreak: Int = 0,
    /** iso2 of the option chosen for the current question; null until it is answered. */
    val picked: String? = null,
) {
    val question: QuizQuestion get() = questions[index]
    val isAnswered: Boolean get() = picked != null
    val isCorrect: Boolean get() = picked == question.country.iso2
    val isLastQuestion: Boolean get() = index == questions.lastIndex

    /** Records an answer. Later answers to the same question are ignored. */
    fun answer(iso2: String): QuizRound {
        if (isAnswered) return this
        val newStreak = if (iso2 == question.country.iso2) streak + 1 else 0
        return copy(
            picked = iso2,
            score = if (newStreak > 0) score + 1 else score,
            streak = newStreak,
            longestStreak = maxOf(longestStreak, newStreak),
        )
    }

    fun next(): QuizRound {
        check(isAnswered && !isLastQuestion) { "No next question to move to" }
        return copy(index = index + 1, picked = null)
    }
}

class QuizGenerator(private val random: Random) {

    /** Wrong options come from the answer's own continent, which is what makes the quiz hard. */
    fun newRound(mode: QuizMode, countries: List<Country>): QuizRound = QuizRound(
        mode = mode,
        questions = countries.shuffled(random).take(QUIZ_LENGTH).map { answer ->
            val wrong = countries
                .filter { it.continent == answer.continent && it.iso2 != answer.iso2 }
                .shuffled(random)
                .take(WRONG_OPTIONS)
            QuizQuestion(answer, (wrong + answer).shuffled(random))
        },
    )
}

@Serializable
data class QuizResult(
    val mode: QuizMode,
    val score: Int,
    val longestStreak: Int,
    /** Best score for this mode before this round, or null if it was the first. */
    val previousBest: Int?,
) {
    val isNewBest: Boolean get() = previousBest == null || score > previousBest
    val tier: ResultTier get() = ResultTier.forScore(score)
}

enum class ResultTier(val minScore: Int, val emoji: String, val message: String) {
    PERFECT(10, "🏆", "Perfect score — geography master!"),
    EXCELLENT(8, "🌟", "Excellent! You really know your world."),
    GOOD(6, "👍", "Good job — solid knowledge!"),
    FAIR(4, "📚", "Not bad — a little more practice!"),
    STARTER(0, "🌱", "Every explorer starts somewhere. Try again!");

    companion object {
        fun forScore(score: Int): ResultTier = entries.first { score >= it.minScore }
    }
}
