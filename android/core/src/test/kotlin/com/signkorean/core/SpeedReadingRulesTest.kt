package com.signkorean.core

import kotlin.test.*
import org.junit.Test

class SpeedReadingRulesTest {
    private fun cards(count: Int = 20) =
        (1..count).map { index ->
            Card(
                id = "card_$index",
                category = "public",
                korean = "단어$index",
                roman = "",
                level = "low",
                photo = "photo-$index.jpg",
                location = "AI",
                box = listOf(0f, 0f, 1f, 1f),
                width = 100,
                height = 100,
            )
        }

    private val random =
        object : RandomSource {
            override fun nextInt(bound: Int) = 0
        }

    @Test
    fun createsFiveOrTenUniqueSignsWithFourDifferentWordChoices() {
        for (count in listOf(5, 10)) {
            val session =
                Rules.createSpeedReading(cards(), SpeedReadingSettings(count, 3000), random)
            assertEquals(count, session.cardIds.size)
            assertEquals(count, session.cardIds.distinct().size)
            session.cardIds.forEach { id ->
                val choices = session.choiceOrders.getValue(id)
                assertEquals(4, choices.size)
                assertEquals(4, choices.distinct().size)
                assertTrue(id in choices)
            }
        }
    }

    @Test
    fun answerIsStoredOnceAndAdvanceRequiresAnAnswer() {
        val session = Rules.createSpeedReading(cards(), SpeedReadingSettings(), random)
        val id = session.cardIds.first()
        assertFails { Rules.advanceSpeedReading(session) }
        val answered = Rules.answerSpeedReading(session, id, session.choiceOrders.getValue(id).last(), 420)
        assertEquals(420, answered.answers.getValue(id).responseMs)
        assertFails { Rules.answerSpeedReading(answered, id, id, 1) }
        assertEquals(1, Rules.advanceSpeedReading(answered).index)
    }

    @Test
    fun resultCalculatesCorrectWrongAndAverageResponseTime() {
        var session = Rules.createSpeedReading(cards(), SpeedReadingSettings(), random)
        session.cardIds.forEachIndexed { index, id ->
            val selected =
                if (index == 0) session.choiceOrders.getValue(id).first { it != id } else id
            session = Rules.answerSpeedReading(session, id, selected, (index + 1) * 100L)
            session = Rules.advanceSpeedReading(session)
        }
        val result = Rules.speedReadingResult(session)
        assertEquals(5, result.total)
        assertEquals(4, result.correct)
        assertEquals(300, result.averageResponseMs)
        assertEquals(listOf(session.cardIds.first()), result.wrongCardIds)
    }

    @Test
    fun rejectsInvalidSettingsAndDuplicateKoreanChoicePool() {
        assertFails { Rules.createSpeedReading(cards(), SpeedReadingSettings(7, 3000), random) }
        assertFails { Rules.createSpeedReading(cards(), SpeedReadingSettings(5, 2000), random) }
        assertFails {
            Rules.createSpeedReading(
                cards(5).map { it.copy(korean = "같음") },
                SpeedReadingSettings(),
                random,
            )
        }
    }
}
