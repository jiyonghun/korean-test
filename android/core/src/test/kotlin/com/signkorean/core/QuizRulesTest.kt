package com.signkorean.core

import kotlin.test.*
import org.junit.Test

class QuizRulesTest {
    private val qs =
        (1..50).map { n ->
            Question(
                "q$n",
                "c$n",
                "Question",
                listOf("a", "b", "c", "d").map { Choice(it, it) },
                "b",
                "Explain",
                listOf(0f, 0f, 1f, 1f),
            )
        }

    @Test
    fun everyQuestionAndAll24ChoiceOrdersKeepTheSameCorrectId() {
        fun permutations(xs: List<String>): List<List<String>> =
            if (xs.isEmpty()) listOf(emptyList())
            else xs.flatMap { x -> permutations(xs - x).map { listOf(x) + it } }
        for (q in qs) for (order in permutations(q.choices.map { it.id })) for (choice in order) {
            val session = QuizSession(listOf(q.id), mapOf(q.id to order))
            val answer = Rules.answerQuiz(session, qs, q.id, choice)
            assertEquals(if (choice == q.correct) 1 else 0, Rules.correctCount(answer, qs))
            assertEquals(answer, Rules.answerQuiz(answer, qs, q.id, "a"))
        }
    }

    @Test
    fun insufficientPoolAndOutOfBoundsRngCannotCreatePartialQuiz() {
        assertFails {
            Rules.createQuiz(
                qs.take(4),
                5,
                object : RandomSource {
                    override fun nextInt(bound: Int) = 0
                },
            )
        }
        assertFails {
            Rules.createQuiz(
                qs,
                5,
                object : RandomSource {
                    override fun nextInt(bound: Int) = bound
                },
            )
        }
    }

    @Test
    fun sessionsHaveNoDuplicatesAndAnswersUseIds() {
        for (seed in 0..99) {
            val random = kotlin.random.Random(seed)
            val s =
                Rules.createQuiz(
                    qs,
                    10,
                    object : RandomSource {
                        override fun nextInt(bound: Int) = random.nextInt(bound)
                    },
                )
            assertEquals(10, s.questionIds.distinct().size)
            var session = s
            for (id in s.questionIds) {
                session = Rules.answerQuiz(session, qs, id, "b")
                assertEquals(session, Rules.answerQuiz(session, qs, id, "a"))
                session = Rules.advanceQuiz(session)
            }
            assertTrue(session.complete)
            assertEquals(10, Rules.correctCount(session, qs))
        }
    }

    @Test
    fun unansweredAndInvalidRequestsCannotAdvance() {
        assertFailsWith<IllegalArgumentException> { Rules.advanceQuiz(QuizSession(listOf("q1"))) }
        assertFailsWith<IllegalArgumentException> {
            Rules.createQuiz(
                qs,
                4,
                object : RandomSource {
                    override fun nextInt(bound: Int) = 0
                },
            )
        }
    }
}
