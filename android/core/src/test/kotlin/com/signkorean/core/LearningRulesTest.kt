package com.signkorean.core

import kotlin.test.*
import java.time.LocalDate
import org.junit.Test

class LearningRulesTest {
    private val day = LocalDate.of(2026, 10, 20)
    @Test fun practiceSchedulesTodayAndUndoRestoresPreviousProgress() {
        val before = AppState(learning = LearningSession(ids = listOf("a", "b")))
        val after = Rules.judge(before, "a", Judgment.PRACTICE, day, 100)
        assertEquals(1, after.learning!!.index)
        assertEquals(day.toString(), after.progress.getValue("a").date)
        assertEquals(1, after.progress.getValue("a").practice)
        assertEquals(before.progress, Rules.undo(after).progress)
        assertEquals(0, Rules.undo(after).learning!!.index)
        assertFailsWith<IllegalArgumentException> { Rules.undo(Rules.undo(after)) }
    }
    @Test fun staleCardCannotBeJudged() {
        assertFailsWith<IllegalArgumentException> { Rules.judge(AppState(learning=LearningSession(ids=listOf("a"))), "b", Judgment.KNOWN, day, 0) }
    }
    @Test fun knownSchedulesOneThreeSevenCalendarDays() {
        var state = AppState()
        for ((i, days) in listOf(1,3,7,7).withIndex()) {
            state=Rules.judge(state.copy(learning=LearningSession(ids=listOf("a"))),"a",Judgment.KNOWN,day,0)
            assertEquals(day.plusDays(days.toLong()).toString(),state.progress.getValue("a").date)
            assertEquals(i+1,state.progress.getValue("a").streak)
        }
    }
    @Test fun resetKeepsQuizAndPreferences() {
        val s=AppState(settings=Settings(onboard=true,roman=true),progress=mapOf("a" to Progress()),quiz=QuizSession(questionIds=listOf("q")))
        val reset=Rules.resetLearning(s)
        assertTrue(reset.progress.isEmpty()); assertEquals(s.quiz,reset.quiz); assertEquals(s.settings,reset.settings)
    }
    @Test fun nextLayersAreActualUpcomingCards() {
        for(n in 1..30) for(i in 0 until n) {
            val s=LearningSession(ids=(0 until n).map(Int::toString), index=i)
            assertEquals(s.ids.drop(i+1).take(2),s.upcoming())
        }
    }
}
