package com.signkorean.app

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.ViewModelProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class NativeFlowTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Before
    fun clearOnlyThisTestAppState() {
        lateinit var vm: SignViewModel
        compose.runOnIdle { vm = ViewModelProvider(compose.activity)[SignViewModel::class.java] }
        compose.waitUntil(20000) { vm.ui.value.loaded && !vm.ui.value.busy }
        val revision = vm.state.value.revision
        compose.runOnIdle { vm.command({ vm.navigate("home") }) { com.signkorean.core.AppState() } }
        compose.waitUntil(20000) {
            vm.state.value.revision > revision &&
                !vm.ui.value.busy &&
                !vm.state.value.settings.onboard
        }
        waitText("Read signs. Feel at home in Korea.")
    }

    private fun waitText(text: String) {
        compose.waitUntil(20000) {
            compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun saveScreenshot(name: String) {
        val image = compose.onRoot().captureToImage().asAndroidBitmap()
        compose.activity.openFileOutput(name, 0).use {
            image.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    @Test
    fun learningMeaningIsNotJudgedUntilContinueAndQuizIsIndependent() {
        compose.waitUntil(20000) {
            compose.onAllNodesWithText("Start").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Start").performClick()
        waitText("Save")
        compose.onNodeWithText("Save").performScrollTo().performClick()
        waitText("180 signs, free to learn.")
        compose.onNodeWithText("180 signs, free to learn.").assertExists()
        val image = compose.onRoot().captureToImage().asAndroidBitmap()
        compose.activity.openFileOutput("native-home.png", 0).use {
            image.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        compose
            .onNodeWithText("Start a session", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        compose.onNodeWithText("Start · 10").performScrollTo().performClick()
        waitText("What does this sign mean?")
        compose.onNodeWithText("What does this sign mean?").assertExists()
        compose.onNodeWithText("1 / 10").assertExists()
        saveScreenshot("native-study.png")
        compose.onRoot().performKeyInput {
            pressKey(androidx.compose.ui.input.key.Key.DirectionLeft)
        }
        compose.onNodeWithText("Let’s learn this sign").assertExists()
        compose.onNodeWithText("Close").performClick()
        compose.onNodeWithTag("study-photo").performScrollTo().performTouchInput { swipeLeft() }
        compose.onNodeWithText("Let’s learn this sign").assertExists()
        compose.onNodeWithText("Close").performClick()
        compose.onNodeWithText("1 / 10").assertExists()
        compose.onNodeWithText("×\nI don’t know").performScrollTo().performClick()
        compose.onNodeWithText("Next").performScrollTo().performClick()
        waitText("2 / 10")
        compose.onNodeWithText("2 / 10").assertExists()
        compose.onNodeWithText("↶\nUndo last answer").performScrollTo().performClick()
        waitText("1 / 10")
        compose.onNodeWithText("1 / 10").assertExists()
        compose.activityRule.scenario.recreate()
        // Rotation/locale recreation preserves the active route and DB position.
        waitText("1 / 10")
        compose.onNodeWithText("1 / 10").assertExists()
    }
}
