// SPDX-License-Identifier: GPL-3.0-or-later

package fr.armand.repit

import android.Manifest
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.os.Build
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test

private const val TIMEOUT_MILLIS = 10_000L

class MainActivityTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun allowNotifications() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            InstrumentationRegistry
                .getInstrumentation()
                .uiAutomation
                .grantRuntimePermission(composeRule.activity.packageName, Manifest.permission.POST_NOTIFICATIONS)
        }
        waitForText("Start")
    }

    @After
    fun stopWorkout() {
        if (WorkoutService.state.value != null) confirmStop()
        composeRule.waitUntil(TIMEOUT_MILLIS) { WorkoutService.state.value == null }
    }

    private fun waitForText(text: String) {
        composeRule.waitUntil(TIMEOUT_MILLIS) {
            composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun startWorkout() {
        composeRule.onNodeWithText("Start").performClick()
        waitForText("Get ready")
    }

    private fun confirmStop() {
        composeRule.onNodeWithText("Stop").performClick()
        composeRule.onNodeWithText("Stop workout").performClick()
    }

    private fun hasClickLabel(label: String) =
        SemanticsMatcher("has the click label $label") {
            it.config.getOrNull(SemanticsActions.OnClick)?.label == label
        }

    @Test
    fun startOpensTheWorkoutWithTheChosenValues() {
        composeRule.onNode(hasClickLabel("Edit rounds")).performClick()
        composeRule.onNode(hasSetTextAction()).performTextReplacement("3")
        composeRule.onNodeWithText("OK").performClick()

        startWorkout()

        composeRule.onNodeWithText("1 of 3").assertIsDisplayed()
    }

    @Test
    fun pauseBecomesResume() {
        startWorkout()

        composeRule.onNodeWithText("Pause").performClick()

        waitForText("Resume")
    }

    @Test
    fun stopLeadsBackToTheSetup() {
        startWorkout()

        confirmStop()

        waitForText("Start")
    }

    @Test
    fun rotationKeepsTheWorkout() {
        startWorkout()
        composeRule.onNodeWithText("Pause").performClick()
        waitForText("Resume")

        composeRule.activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        composeRule.waitUntil(TIMEOUT_MILLIS) {
            composeRule.activity.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        }

        waitForText("Resume")
        composeRule.onNodeWithText("Get ready").assertIsDisplayed()
    }
}
