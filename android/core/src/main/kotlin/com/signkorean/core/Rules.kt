package com.signkorean.core

import java.time.LocalDate

object Rules {
    fun judge(state: AppState, cardId: String, j: Judgment, today: LocalDate, now: Long): AppState {
        val s = requireNotNull(state.learning)
        require(!s.complete && s.ids[s.index] == cardId)
        val old = state.progress[cardId]
        val p = old ?: Progress()
        val next =
            if (j == Judgment.KNOWN)
                p.copy(
                    status = "learned",
                    known = Math.addExact(p.known, 1),
                    streak = Math.addExact(p.streak, 1),
                    date =
                        today
                            .plusDays(if (p.streak == 0) 1 else if (p.streak == 1) 3 else 7)
                            .toString(),
                    last = now,
                )
            else
                p.copy(
                    status = "practice",
                    practice = Math.addExact(p.practice, 1),
                    streak = 0,
                    date = today.toString(),
                    last = now,
                )
        return state.copy(
            progress = state.progress + (cardId to next),
            learningEvents = state.learningEvents + LearningEvent(today.toString(), "card", cardId, if (j == Judgment.KNOWN) "known" else "practice"),
            learning =
                s.copy(
                    index = s.index + 1,
                    undo = true,
                    actions =
                        s.actions +
                            LearningAction(
                                cardId,
                                if (j == Judgment.KNOWN) "known" else "practice",
                                old,
                            ),
                ),
        )
    }

    fun undo(state: AppState): AppState {
        val s = requireNotNull(state.learning)
        require(s.undo && s.actions.isNotEmpty() && s.index > 0)
        val a = s.actions.last()
        return state.copy(
            progress =
                if (a.before == null) state.progress - a.id
                else state.progress + (a.id to a.before),
            learningEvents = state.learningEvents.toMutableList().apply {
                val index = indexOfLast { it.kind == "card" && it.itemId == a.id }
                if (index >= 0) removeAt(index)
            },
            learning = s.copy(index = s.index - 1, actions = s.actions.dropLast(1), undo = false),
        )
    }

    fun finishLearning(state: AppState): AppState {
        val session = requireNotNull(state.learning)
        require(session.complete)
        return state.copy(learning = null, lastResult = session)
    }

    fun resetLearning(state: AppState) =
        state.copy(
            progress = emptyMap(),
            learning = null,
            legacyLastResult = null,
            lastResult = null,
            legacyHints = emptyList(),
            learningEvents = state.learningEvents.filter { it.kind == "quiz" },
        )

    fun due(p: Progress, today: LocalDate) =
        p.status == "practice" || p.date?.let { LocalDate.parse(it) <= today } == true

    fun review(cards: List<Card>, state: AppState, today: LocalDate) =
        cards
            .filter { state.progress[it.id]?.let { p -> due(p, today) } == true }
            .sortedWith(
                compareBy<Card> {
                        if (state.progress.getValue(it.id).status == "practice") 0 else 1
                    }
                    .thenBy { state.progress.getValue(it.id).date ?: "" }
                    .thenBy { state.progress.getValue(it.id).last }
                    .thenBy { it.id }
            )

    fun candidates(
        cards: List<Card>,
        state: AppState,
        options: SessionOptions,
        mode: String,
        today: LocalDate,
    ): List<Card> {
        require(options.count in listOf(10, 20, 30))
        require(options.level in listOf("low", "medium", "high"))
        require(options.categories.isNotEmpty() && options.categories.all { it in CATEGORIES })
        val allowed =
            when (mode) {
                "review" -> review(cards, state, today).map { it.id }.toSet()
                "repeat" ->
                    state.learning?.actions?.filter { it.j == "practice" }?.map { it.id }?.toSet()
                        ?: emptySet()
                else -> cards.map { it.id }.toSet()
            }
        val selected =
            cards.filter {
                it.id in allowed &&
                    (mode == "review" || it.level == options.level) &&
                    it.category in options.categories
            }
        return if (mode == "repeat") {
            val rank =
                state.learning!!
                    .actions
                    .filter { it.j == "practice" }
                    .map { it.id }
                    .withIndex()
                    .associate { it.value to it.index }
            selected.sortedBy { rank[it.id] }
        } else if (mode == "review") review(selected, state, today)
        else
            selected.sortedWith(
                compareBy<Card> { if ((state.progress[it.id]?.status ?: "new") == "new") 0 else 1 }
                    .thenBy { state.progress[it.id]?.last ?: 0 }
                    .thenBy { it.id.removePrefix("verified_").toIntOrNull() ?: Int.MAX_VALUE }
                    .thenBy { it.id }
            )
    }

    fun startLearning(state: AppState, ids: List<String>, options: SessionOptions, source: String) =
        state
            .copy(
                settings =
                    if (source in listOf("review", "record_review")) state.settings
                    else state.settings.copy(recent = options),
                learning =
                    LearningSession(
                        ids =
                            if (source in listOf("review", "record_review")) ids.distinct()
                            else ids.distinct().take(options.count),
                        source = source,
                        options = options,
                    ),
            )
            .also { require(it.learning!!.ids.isNotEmpty()) }

    fun <T> shuffled(items: List<T>, random: RandomSource): List<T> {
        val a = items.toMutableList()
        for (i in a.lastIndex downTo 1) {
            val j = random.nextInt(i + 1)
            require(j in 0..i)
            val t = a[i]
            a[i] = a[j]
            a[j] = t
        }
        return a
    }

    fun createQuiz(questions: List<Question>, count: Int, random: RandomSource): QuizSession {
        require(count in listOf(5, 10) && questions.size >= count)
        val q = shuffled(questions, random).take(count)
        return QuizSession(
            q.map { it.id },
            q.associate { it.id to shuffled(it.choices.map { c -> c.id }, random) },
        )
    }

    fun answerQuiz(
        s: QuizSession,
        questions: List<Question>,
        id: String,
        choice: String,
    ): QuizSession {
        require(!s.complete && s.questionIds[s.index] == id)
        if (id in s.answers) return s
        require(questions.single { it.id == id }.choices.any { it.id == choice })
        return s.copy(answers = s.answers + (id to choice))
    }

    fun advanceQuiz(s: QuizSession): QuizSession {
        require(!s.complete && s.questionIds[s.index] in s.answers)
        return s.copy(index = s.index + 1)
    }

    fun correctCount(s: QuizSession, questions: List<Question>) =
        s.answers.count { (id, a) -> questions.single { it.id == id }.correct == a }

    fun createSpeedReading(
        cards: List<Card>,
        settings: SpeedReadingSettings,
        random: RandomSource,
    ): SpeedReadingSession {
        require(settings.count in listOf(5, 10))
        require(settings.exposureMs in listOf(1000, 3000, 5000))
        val uniqueWords = cards.distinctBy { it.korean }
        require(uniqueWords.size >= maxOf(settings.count, 4))
        val targets = shuffled(uniqueWords, random).take(settings.count)
        val choices =
            targets.associate { target ->
                val distractors =
                    shuffled(uniqueWords.filter { it.korean != target.korean }, random).take(3)
                target.id to shuffled(listOf(target.id) + distractors.map { it.id }, random)
            }
        return SpeedReadingSession(
            cardIds = targets.map { it.id },
            choiceOrders = choices,
            exposureMs = settings.exposureMs,
        )
    }

    fun answerSpeedReading(
        session: SpeedReadingSession,
        cardId: String,
        selectedCardId: String,
        responseMs: Long,
    ): SpeedReadingSession {
        require(!session.complete && session.cardIds[session.index] == cardId)
        require(cardId !in session.answers)
        require(responseMs >= 0)
        require(selectedCardId in session.choiceOrders.getValue(cardId))
        return session.copy(
            answers =
                session.answers +
                    (cardId to SpeedReadingAnswer(selectedCardId, responseMs)),
        )
    }

    fun advanceSpeedReading(session: SpeedReadingSession): SpeedReadingSession {
        require(!session.complete)
        require(session.cardIds[session.index] in session.answers)
        return session.copy(index = session.index + 1)
    }

    fun speedReadingResult(session: SpeedReadingSession): SpeedReadingResult {
        require(session.complete && session.answers.keys == session.cardIds.toSet())
        val correct = session.cardIds.count { id -> session.answers.getValue(id).selectedCardId == id }
        val average = session.answers.values.map { it.responseMs }.average().toLong()
        return SpeedReadingResult(
            total = session.cardIds.size,
            correct = correct,
            averageResponseMs = average,
            wrongCardIds =
                session.cardIds.filter { id -> session.answers.getValue(id).selectedCardId != id },
        )
    }
}
