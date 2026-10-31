package com.signkorean.core

import java.time.LocalDate
import kotlin.test.*
import org.junit.Test

class LearningRulesTest {
    private val day = LocalDate.of(2026, 10, 20)

    @Test
    fun reviewIncludesEveryDueDifficultyWithoutHiddenSessionLimit() {
        val cards = (1..35).map {
            Card("verified_$it", "public", "안내", "", if (it % 2 == 0) "low" else "medium",
                "a.jpg", "AI", listOf(0f, 0f, 1f, 1f), 100, 100)
        }
        val options = SessionOptions(level = "high", count = 10, categories = listOf("public"))
        val state = AppState(
            settings = Settings(recent = options),
            progress = cards.associate { it.id to Progress(status = "practice", date = day.toString()) },
        )
        val due = Rules.candidates(cards, state, options, "review", day)
        assertEquals(Rules.review(cards, state, day), due)
        val started = Rules.startLearning(state, due.map { it.id }, options, "review")
        assertEquals(35, started.learning!!.ids.size)
        assertEquals(state.settings, started.settings)
        assertTrue(Rules.candidates(cards, state, options.copy(categories = listOf("food")), "review", day).isEmpty())
        assertEquals(listOf(cards.first().id),
            Rules.startLearning(state, listOf(cards.first().id), options, "record_review").learning!!.ids)
    }

    @Test
    fun repeatRetainsMistakeOrderAndFinishedSessionIsArchived() {
        val card =
            Card(
                "verified_2",
                "public",
                "안내",
                "annae",
                "low",
                "a.jpg",
                "AI",
                listOf(0f, 0f, 1f, 1f),
                100,
                100,
            )
        val completed =
            LearningSession(
                ids = listOf("verified_2", "verified_1"),
                index = 2,
                actions =
                    listOf(
                        LearningAction("verified_2", "practice"),
                        LearningAction("verified_1", "practice"),
                    ),
            )
        val state = AppState(learning = completed)
        assertEquals(
            listOf("verified_2", "verified_1"),
            Rules.candidates(
                    listOf(card.copy(id = "verified_1"), card),
                    state,
                    SessionOptions(categories = listOf("public")),
                    "repeat",
                    day,
                )
                .map { it.id },
        )
        val finished = Rules.finishLearning(state)
        assertNull(finished.learning)
        assertEquals(completed, finished.lastResult)
    }

    @Test
    fun practiceSchedulesTodayAndUndoRestoresPreviousProgress() {
        val before = AppState(learning = LearningSession(ids = listOf("a", "b")))
        val after = Rules.judge(before, "a", Judgment.PRACTICE, day, 100)
        assertEquals(1, after.learning!!.index)
        assertEquals(day.toString(), after.progress.getValue("a").date)
        assertEquals(1, after.progress.getValue("a").practice)
        assertEquals(before.progress, Rules.undo(after).progress)
        assertEquals(0, Rules.undo(after).learning!!.index)
        assertFailsWith<IllegalArgumentException> { Rules.undo(Rules.undo(after)) }
    }

    @Test
    fun staleCardCannotBeJudged() {
        assertFailsWith<IllegalArgumentException> {
            Rules.judge(
                AppState(learning = LearningSession(ids = listOf("a"))),
                "b",
                Judgment.KNOWN,
                day,
                0,
            )
        }
    }

    @Test
    fun knownSchedulesOneThreeSevenCalendarDays() {
        var state = AppState()
        for ((i, days) in listOf(1, 3, 7, 7).withIndex()) {
            state =
                Rules.judge(
                    state.copy(learning = LearningSession(ids = listOf("a"))),
                    "a",
                    Judgment.KNOWN,
                    day,
                    0,
                )
            assertEquals(day.plusDays(days.toLong()).toString(), state.progress.getValue("a").date)
            assertEquals(i + 1, state.progress.getValue("a").streak)
        }
    }

    @Test
    fun resetKeepsQuizAndPreferences() {
        val s =
            AppState(
                settings = Settings(onboard = true, roman = true),
                progress = mapOf("a" to Progress()),
                quiz = QuizSession(questionIds = listOf("q")),
                learning = LearningSession(listOf("a")),
                learningEvents = listOf(
                    LearningEvent(day.toString(), "card", "a", "practice"),
                    LearningEvent(day.toString(), "quiz", "q", "wrong", "choice_1"),
                    LearningEvent(day.minusDays(1).toString(), "quiz", "q2", "correct", "choice_2"),
                ),
            )
        val reset = Rules.resetLearning(s)
        assertTrue(reset.progress.isEmpty())
        assertNull(reset.learning)
        assertEquals(s.quiz, reset.quiz)
        assertEquals(s.settings, reset.settings)
        assertEquals(s.learningEvents.filter { it.kind == "quiz" }, reset.learningEvents)
    }

    @Test
    fun sourceDifficultyIdsAreAcceptedAndExplicitNewCardsStayFirst() {
        val card =
            Card(
                "a",
                "public",
                "안내",
                "annae",
                "low",
                "a.jpg",
                "AI",
                listOf(0f, 0f, 1f, 1f),
                100,
                100,
            )
        val options = SessionOptions(level = "low", categories = listOf("public"))
        assertEquals(
            listOf(card),
            Rules.candidates(listOf(card), AppState(), options, "learn", day),
        )
        val state =
            AppState(
                progress = mapOf("z" to Progress(), "b" to Progress(status = "learned", last = 0))
            )
        assertEquals(
            "z",
            Rules.candidates(
                    listOf(card.copy(id = "b"), card.copy(id = "z")),
                    state,
                    options,
                    "learn",
                    day,
                )
                .first()
                .id,
        )
    }

    @Test
    fun htmlCardOrderUsesNumericSourceOrderNotLexicalIds() {
        fun c(id: String) =
            Card(id, "public", "안내", "", "low", "x.jpg", "AI", listOf(0f, 0f, 1f, 1f), 100, 100)
        val cards = listOf(c("verified_8"), c("verified_100"))
        assertEquals(
            listOf("verified_8", "verified_100"),
            Rules.candidates(cards, AppState(), SessionOptions(), "learn", day).map { it.id },
        )
    }

    @Test
    fun nextLayersAreActualUpcomingCards() {
        for (n in 1..30) for (i in 0 until n) {
            val s = LearningSession(ids = (0 until n).map(Int::toString), index = i)
            assertEquals(s.ids.drop(i + 1).take(2), s.upcoming())
        }
    }

    @Test
    fun finishingKeepsHistoryButDoesNotLeaveAnActiveSession() {
        val initial = AppState(learning = LearningSession(listOf("a")))
        val judged = Rules.judge(initial, "a", Judgment.KNOWN, day, 10)
        val finished = Rules.finishLearning(judged)
        assertNull(finished.learning)
        assertNotNull(finished.lastResult)
        assertEquals(judged.progress, finished.progress)
        assertFails { Rules.finishLearning(initial) }
    }
}
