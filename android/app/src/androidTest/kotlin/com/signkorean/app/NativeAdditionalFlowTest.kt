package com.signkorean.app

import android.graphics.Bitmap
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.ViewModelProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.signkorean.adapters.AndroidDocumentAccess
import com.signkorean.adapters.WebProgressCodec
import com.signkorean.core.*
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NativeAdditionalFlowTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    private lateinit var vm: SignViewModel

    private fun waitText(text: String) {
        compose.waitUntil(20000) {
            compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun waitSaved(old: Long) {
        compose.waitUntil(20000) { vm.state.value.revision > old && !vm.ui.value.busy }
    }

    private fun textLayout(text: String): TextLayoutResult {
        val node = compose.onNodeWithText(text).fetchSemanticsNode()
        val results = mutableListOf<TextLayoutResult>()
        assertTrue(node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results) == true)
        return results.single()
    }

    private fun assertTitleHasReadableLineSpacing(text: String) {
        val layout = textLayout(text)
        assertEquals(2, layout.lineCount)
        val baselineGap = layout.getLineBaseline(1) - layout.getLineBaseline(0)
        val minimumGap = with(layout.layoutInput.density) { 48.sp.toPx() }
        assertTrue(
            "Title baselines are too close: baselineGap=$baselineGap minimumGap=$minimumGap",
            baselineGap >= minimumGap,
        )
    }

    private fun fixture(state: AppState, screen: String) {
        val old = vm.state.value.revision
        compose.runOnIdle { vm.command({ vm.navigate(screen) }) { state } }
        waitSaved(old)
    }

    @Before
    fun prepare() {
        compose.runOnUiThread {
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags("en"))
        }
        compose.runOnIdle { vm = ViewModelProvider(compose.activity)[SignViewModel::class.java] }
        compose.waitUntil(20000) { vm.ui.value.loaded && !vm.ui.value.busy }
        fixture(AppState(settings = Settings(onboard = true)), "home")
        waitText("180 signs, free to learn.")
    }

    @After
    fun restoreLocale() {
        compose.runOnUiThread {
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags("en"))
        }
    }

    @Test
    fun previousCardCallbackCannotJudgeTheNextCard() {
        val ids = vm.catalog.cards.take(2).map { it.id }
        fixture(
            AppState(settings = Settings(onboard = true), learning = LearningSession(ids)),
            "study",
        )
        val old = vm.state.value.revision
        compose.runOnIdle { vm.judge(Judgment.KNOWN, ids.first()) }
        waitSaved(old)
        compose.runOnIdle { vm.judge(Judgment.KNOWN, ids.first()) }
        compose.waitUntil(20000) { !vm.ui.value.busy }
        assertEquals(1, vm.state.value.learning!!.index)
        assertEquals(1, vm.state.value.progress.getValue(ids.first()).known)
        assertFalse(ids.last() in vm.state.value.progress)
    }

    @Test
    fun largeTextInNarrowViewportKeepsEveryAnswerActionReachable() {
        fixture(
            AppState(
                settings = Settings(onboard = true),
                learning = LearningSession(listOf(vm.catalog.cards.first().id)),
            ),
            "study",
        )
        compose.runOnUiThread {
            compose.activity.setContent {
                val density = LocalDensity.current.density
                CompositionLocalProvider(LocalDensity provides Density(density, 2f)) {
                    Box(Modifier.width(280.dp).fillMaxHeight()) { SignApp(vm, {}, {}) }
                }
            }
        }
        listOf("×\nI don’t know", "↶\nUndo last answer", "I know").forEach { label ->
            val node = compose.onNodeWithText(label).performScrollTo().assertIsDisplayed()
            val b = node.getUnclippedBoundsInRoot()
            assertTrue(
                "Answer action clipped: $label $b",
                b.right > b.left && b.left >= 0.dp && b.right <= 280.dp,
            )
        }
        compose.onNodeWithText("I know").performClick()
        compose.waitUntil(20000) { vm.state.value.learning?.complete == true && !vm.ui.value.busy }
        assertEquals(1, vm.state.value.progress.values.sumOf { it.known })
    }

    @Test
    fun koreanAndJapaneseHomeTitleUseReadableLineSpacing() {
        listOf("당신 곁의 한국어를 만나보세요.", "街には、学べる韓国語がいっぱい。")
            .forEach { title ->
                compose.runOnUiThread {
                    compose.activity.setContent {
                        Box(Modifier.width(336.dp)) { Title(title) }
                    }
                }
                waitText(title)
                assertTitleHasReadableLineSpacing(title)
            }
    }

    @Test
    fun invalidContentReferencesCannotReplaceCommittedState() {
        val before = vm.state.value
        compose.runOnIdle {
            vm.command {
                it.copy(progress = mapOf("unknown-card" to Progress(status = "practice")))
            }
        }
        compose.waitUntil(20000) { !vm.ui.value.busy }
        assertEquals(before.progress, vm.state.value.progress)
        assertEquals("save_error", vm.ui.value.notice)
    }

    @Test
    fun quizAnswerResultRetryAndLearningIndependence() {
        val first = vm.catalog.cards.first().id
        val learning = LearningSession(ids = listOf(first))
        val progress =
            mapOf(first to Progress(status = "practice", practice = 1, date = "2026-10-20"))
        fixture(
            AppState(settings = Settings(onboard = true), learning = learning, progress = progress),
            "quizSetup",
        )
        compose.onNodeWithText("Start quiz").performScrollTo().performClick()
        compose.waitUntil(20000) { vm.state.value.quiz != null && !vm.ui.value.busy }
        val firstQuestion = vm.state.value.quiz!!.questionIds.first()
        for (i in 0..4) {
            compose.waitUntil(20000) { vm.state.value.quiz?.index == i && !vm.ui.value.busy }
            val session = vm.state.value.quiz!!
            val q = vm.catalog.question(session.questionIds[i], "en")
            val answer =
                if (i == 0) q.choices.first { it.id != q.correct }
                else q.choices.single { it.id == q.correct }
            waitText("${i+1} / 5")
            compose.onNodeWithText("${i+1} / 5").assertIsDisplayed()
            compose.onNodeWithText(answer.text).performScrollTo().performClick()
            waitText(if (i == 0) "Not quite" else "Correct")
            compose.onNodeWithText("Next").performScrollTo().performClick()
        }
        waitText("Correct: 4 / 5")
        compose.activity.openFileOutput("native-quiz-result.png", 0).use {
            compose
                .onRoot()
                .captureToImage()
                .asAndroidBitmap()
                .compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        assertEquals(progress, vm.state.value.progress)
        assertEquals(learning, vm.state.value.learning)
        val q = vm.catalog.question(firstQuestion, "en")
        compose.onNodeWithText(q.prompt).performScrollTo().performClick()
        compose.onNodeWithText(q.explanation).assertExists()
        compose.onNodeWithText("Try a new quiz").performScrollTo().performClick()
        compose.waitUntil(20000) {
            vm.state.value.quiz?.index == 0 &&
                vm.state.value.quiz?.answers?.isEmpty() == true &&
                !vm.ui.value.busy
        }
    }

    @Test
    fun invalidConfigurationResetAndReplayPreserveQuizPreferences() {
        val card = vm.catalog.cards.first().id
        val quiz =
            Rules.createQuiz(
                vm.catalog.questions,
                5,
                object : RandomSource {
                    override fun nextInt(bound: Int) = 0
                },
            )
        fixture(
            AppState(
                settings = Settings(onboard = true, roman = true),
                progress = mapOf(card to Progress(status = "practice", practice = 1)),
                quiz = quiz,
            ),
            "home",
        )
        compose.onNodeWithText("Start learning").performScrollTo().performClick()
        compose.onNodeWithText("Clear all").performScrollTo().performClick()
        compose.onNodeWithText("Start 0 signs").performScrollTo().assertIsNotEnabled()
        compose.runOnIdle { vm.navigate("settings") }
        compose.onNodeWithText("Reset sign learning").performScrollTo().performClick()
        compose.onNodeWithText("Cancel").performClick()
        assertTrue(vm.state.value.progress.isNotEmpty())
        compose.onNodeWithText("Reset sign learning").performScrollTo().performClick()
        compose.onNodeWithText("Reset").performClick()
        compose.waitUntil(20000) { vm.state.value.progress.isEmpty() && !vm.ui.value.busy }
        assertEquals(quiz, vm.state.value.quiz)
        assertTrue(vm.state.value.settings.roman)
        compose.onNodeWithText("Replay welcome").performScrollTo().performClick()
        waitText("Read signs. Feel at home in Korea.")
        assertEquals(quiz, vm.state.value.quiz)
    }

    @Test
    fun realDocumentAdapterImportAndRecovery() {
        val context = compose.activity.applicationContext
        val id = vm.catalog.cards.first().id
        val incoming =
            AppState(
                settings = Settings(onboard = true, roman = true),
                progress = mapOf(id to Progress(status = "practice", practice = 2)),
                learning = LearningSession(listOf(id)),
            )
        val file = File(context.cacheDir, "test-input/progress.json")
        file.parentFile!!.mkdirs()
        file.writeText(WebProgressCodec.export(incoming, "en"))
        val uri = FileProvider.getUriForFile(context, context.packageName + ".fixtures", file)
        val documents = AndroidDocumentAccess(context, Dispatchers.IO)
        val bytes = runBlocking { documents.read(uri.toString()) }
        compose.runOnIdle { vm.inspectImport(bytes) }
        waitText("Check before importing")
        compose.onNodeWithText("Cancel").performClick()
        assertTrue(vm.state.value.progress.isEmpty())
        compose.runOnIdle { vm.inspectImport(bytes) }
        waitText("Check before importing")
        compose.onNodeWithText("Replace records and import").performClick()
        compose.waitUntil(20000) { vm.state.value.progress[id]?.practice == 2 && !vm.ui.value.busy }
        assertNotNull(vm.state.value.recovery)
        compose.runOnIdle { vm.restore() }
        compose.waitUntil(20000) { vm.state.value.progress.isEmpty() && !vm.ui.value.busy }
        file.delete()
    }

    @Test
    fun japaneseLanguageAndActivityRecreationKeepStudyPosition() {
        val id = vm.catalog.cards.first().id
        fixture(
            AppState(settings = Settings(onboard = true), learning = LearningSession(listOf(id))),
            "study",
        )
        waitText("What does this sign mean?")
        compose.runOnIdle { vm.changeLanguage("ja") }
        waitText("この看板は、どんな意味でしょう？")
        compose.onNodeWithText("1 / 1").assertExists()
        compose.activity.openFileOutput("native-japanese-study.png", 0).use {
            compose
                .onRoot()
                .captureToImage()
                .asAndroidBitmap()
                .compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        compose.activityRule.scenario.recreate()
        waitText("この看板は、どんな意味でしょう？")
        compose.onNodeWithText("1 / 1").assertExists()
    }

    @Test
    fun languagePickerOffersOnlyEnglishAndJapanese() {
        compose.onNodeWithContentDescription("App language").performClick()
        waitText("Language")
        compose.onNodeWithText("English").assertExists()
        compose.onNodeWithText("日本語").assertExists()
        compose.onNodeWithText("한국어").assertDoesNotExist()
    }
}
