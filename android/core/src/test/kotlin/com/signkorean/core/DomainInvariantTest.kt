package com.signkorean.core

import java.time.LocalDate
import kotlin.test.*
import org.junit.Test

class DomainInvariantTest {
    private val today = LocalDate.of(2026, 10, 20)
    private val cards =
        (1..180).map { n ->
            Card(
                "verified_$n",
                CATEGORIES[(n - 1) % 6],
                "안내",
                "annae",
                listOf("low", "medium", "high")[(n - 1) / 60],
                "x.jpg",
                "AI",
                listOf(0f, 0f, 1f, 1f),
                100,
                100,
            )
        }

    @Test
    fun allDifficultyCategoryCountCombinationsHaveDistinctEligibleIds() {
        for (level in listOf("low", "medium", "high")) for (category in CATEGORIES) for (count in
            listOf(10, 20, 30)) {
            val options = SessionOptions(level, count, listOf(category))
            val eligible = Rules.candidates(cards, AppState(), options, "learn", today)
            val session =
                Rules.startLearning(AppState(), eligible.map { it.id }, options, "home").learning!!
            assertTrue(session.ids.isNotEmpty() && session.ids.size <= count)
            assertEquals(session.ids, session.ids.distinct())
            assertTrue(eligible.all { it.level == level && it.category == category })
        }
    }

    @Test
    fun realNextCardsNeverRepeatFrontOrInventBackCards() {
        for (n in listOf(1, 2, 3, 30)) for (index in 0 until n) {
            val ids = (1..n).map(Int::toString)
            val s = LearningSession(ids, index)
            assertEquals(ids.drop(index + 1).take(2), s.upcoming())
            assertEquals(minOf(2, n - index - 1), s.upcoming().size)
        }
    }

    @Test
    fun leapMonthYearAndDueBoundariesAreCalendarBased() {
        for (day in listOf("2024-02-28", "2024-02-29", "2026-01-31", "2026-12-31")) {
            val d = LocalDate.parse(day)
            val s =
                Rules.judge(
                    AppState(learning = LearningSession(listOf("a"))),
                    "a",
                    Judgment.KNOWN,
                    d,
                    0,
                )
            val p = s.progress.getValue("a")
            assertEquals(d.plusDays(1).toString(), p.date)
            assertFalse(Rules.due(p, d))
            assertTrue(Rules.due(p, d.plusDays(1)))
            assertTrue(Rules.due(p, d.plusDays(2)))
        }
        assertTrue(Rules.due(Progress(status = "practice"), today))
        assertFalse(Rules.due(Progress(), today))
    }

    @Test
    fun practiceResetsStreakAndUndoOfFinalCardRestoresWholeState() {
        val p = Progress(status = "learned", known = 3, streak = 3, date = "2026-10-27", last = 10)
        val old = AppState(progress = mapOf("a" to p), learning = LearningSession(listOf("a")))
        val judged = Rules.judge(old, "a", Judgment.PRACTICE, today, 20)
        assertEquals(0, judged.progress.getValue("a").streak)
        assertTrue(judged.learning!!.complete)
        val undo = Rules.undo(judged)
        assertEquals(old.progress, undo.progress)
        assertEquals(old.learning, undo.learning)
    }

    @Test
    fun invalidCandidateConfigurationAndOverflowDoNotMutateInput() {
        val state =
            AppState(
                learning = LearningSession(listOf("a")),
                progress = mapOf("a" to Progress(known = Int.MAX_VALUE)),
            )
        assertFails { Rules.judge(state, "a", Judgment.KNOWN, today, 0) }
        assertEquals(Int.MAX_VALUE, state.progress.getValue("a").known)
        assertFails {
            Rules.candidates(cards, state, SessionOptions(categories = emptyList()), "learn", today)
        }
        assertFails { Rules.candidates(cards, state, SessionOptions(count = 0), "learn", today) }
    }

    @Test
    fun reviewTieBreakIsIndependentOfInputOrderAndFutureItemsAreExcluded() {
        val state =
            AppState(
                progress =
                    mapOf(
                        "a" to Progress(status = "practice", date = "2026-10-20", last = 1),
                        "b" to Progress(status = "learned", date = "2026-10-19"),
                        "c" to Progress(status = "learned", date = "2026-10-21"),
                        "d" to Progress(status = "practice", date = "2026-10-20", last = 1),
                    )
            )
        val input = listOf("d", "c", "b", "a").map { cards.first().copy(id = it) }
        assertEquals(listOf("a", "d", "b"), Rules.review(input, state, today).map { it.id })
        assertEquals(
            Rules.review(input, state, today),
            Rules.review(input.reversed(), state, today),
        )
    }
}
