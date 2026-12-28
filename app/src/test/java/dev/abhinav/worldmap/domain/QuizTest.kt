package dev.abhinav.worldmap.domain

import dev.abhinav.worldmap.TestWorld
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuizTest {

    private fun newRound(seed: Int = 1, mode: QuizMode = QuizMode.CAPITAL) =
        QuizGenerator(Random(seed)).newRound(mode, TestWorld.countries)

    private fun QuizRound.answerRight() = answer(question.country.iso2)
    private fun QuizRound.answerWrong() =
        answer(question.options.first { it != question.country }.iso2)

    @Test
    fun `a round asks about ten different countries`() {
        repeat(50) { seed ->
            assertEquals(10, newRound(seed).questions.distinctBy { it.country.iso2 }.size)
        }
    }

    @Test
    fun `every question has four different options from one continent, including the answer`() {
        repeat(50) { seed ->
            newRound(seed).questions.forEach { q ->
                assertEquals(4, q.options.distinctBy { it.iso2 }.size)
                assertTrue(q.country in q.options)
                assertTrue(q.options.all { it.continent == q.country.continent })
            }
        }
    }

    @Test
    fun `the answer is not always in the same position`() {
        val positions = (0 until 20).flatMap { seed ->
            newRound(seed).questions.map { it.options.indexOf(it.country) }
        }
        assertEquals(setOf(0, 1, 2, 3), positions.toSet())
    }

    @Test
    fun `the random source decides the round`() {
        assertEquals(newRound(seed = 7), newRound(seed = 7))
        assertNotEquals(newRound(seed = 7), newRound(seed = 8))
    }

    @Test
    fun `streak grows on right answers, resets on a wrong one, and the longest is kept`() {
        var round = newRound()
        round = round.answerRight().next().answerRight().next().answerRight()
        assertEquals(3, round.streak)

        round = round.next().answerWrong()
        assertEquals(0, round.streak)
        assertFalse(round.isCorrect)

        round = round.next().answerRight()
        assertEquals(1, round.streak)
        assertEquals(3, round.longestStreak)
        assertEquals(4, round.score)
    }

    @Test
    fun `only the first answer to a question counts`() {
        val answered = newRound().answerWrong()
        assertEquals(answered, answered.answerRight())
    }

    @Test
    fun `next clears the answer and moves on`() {
        val next = newRound().answerRight().next()
        assertEquals(1, next.index)
        assertFalse(next.isAnswered)
    }

    @Test
    fun `result tiers start at 10, 8, 6, 4 and 0`() {
        val tiers = (0..10).map { ResultTier.forScore(it) }
        assertEquals(
            List(4) { ResultTier.STARTER } + List(2) { ResultTier.FAIR } + List(2) { ResultTier.GOOD } +
                List(2) { ResultTier.EXCELLENT } + ResultTier.PERFECT,
            tiers,
        )
    }

    @Test
    fun `a best is new only when it is the first or higher`() {
        fun isNewBest(score: Int, previous: Int?) =
            QuizResult(QuizMode.FLAG, score, longestStreak = 0, previousBest = previous).isNewBest

        assertTrue(isNewBest(0, null))
        assertTrue(isNewBest(6, 5))
        assertFalse(isNewBest(5, 5))
        assertFalse(isNewBest(4, 5))
    }

    @Test
    fun `wording follows the mode`() {
        val kenya = TestWorld.countries.single { it.name == "Kenya" }

        assertEquals("What is the capital of Kenya?", QuizMode.CAPITAL.prompt(kenya))
        assertEquals("Nairobi", QuizMode.CAPITAL.optionText(kenya))
        assertEquals("Nairobi is the capital of which country?", QuizMode.COUNTRY.prompt(kenya))
        assertEquals("Kenya", QuizMode.COUNTRY.optionText(kenya))
        assertEquals("Which country does this flag belong to?", QuizMode.FLAG.prompt(kenya))
        assertEquals("🇰🇪", QuizMode.FLAG.picture(kenya))
    }
}
