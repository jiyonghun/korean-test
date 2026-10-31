package com.signkorean.app

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.ViewModelProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.signkorean.core.*
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith

/** process-test.sh runs seed and verify in separate OS processes with force-stop in between. */
@RunWith(AndroidJUnit4::class)
class NativeProcessPersistenceTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun committedLearningAndAnsweredQuizResumeTogether() {
        lateinit var vm: SignViewModel
        compose.runOnIdle { vm = ViewModelProvider(compose.activity)[SignViewModel::class.java] }
        compose.waitUntil(20000) { vm.ui.value.loaded && !vm.ui.value.busy }
        val ids = vm.catalog.cards.take(3).map { it.id }
        val q =
            Rules.createQuiz(
                vm.catalog.questions,
                5,
                object : RandomSource {
                    override fun nextInt(bound: Int) = 0
                },
            )
        val first = vm.catalog.questions.single { it.id == q.questionIds.first() }
        if (InstrumentationRegistry.getArguments().getString("stage") != "verify") {
            val seeded =
                Rules.judge(
                    AppState(
                        settings = Settings(onboard = true),
                        learning = LearningSession(ids),
                        quiz = Rules.answerQuiz(q, vm.catalog.questions, first.id, first.correct),
                    ),
                    ids.first(),
                    Judgment.KNOWN,
                    java.time.LocalDate.of(2026, 10, 20),
                    100,
                )
            val old = vm.state.value.revision
            compose.runOnIdle { vm.command({ vm.navigate("home") }) { seeded } }
            compose.waitUntil(20000) { vm.state.value.revision > old && !vm.ui.value.busy }
        }
        assertEquals(1, vm.state.value.progress.getValue(ids.first()).known)
        assertEquals(1, vm.state.value.learning!!.index)
        assertEquals(q.choiceOrders, vm.state.value.quiz!!.choiceOrders)
        assertEquals(first.correct, vm.state.value.quiz!!.answers[first.id])
        compose.runOnIdle { vm.navigate("study") }
        compose.onNodeWithText("2 / 3").assertExists()
    }
}
