// SPDX-License-Identifier: GPL-3.0-or-later

package fr.armand.repit

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SetupScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var settings by mutableStateOf(WorkoutSettings())

    private fun showSetup(initialSettings: WorkoutSettings = WorkoutSettings()) {
        settings = initialSettings
        composeRule.setContent {
            RepitTheme { SetupScreen(settings = settings, onSettingsChange = { settings = it }, onStart = {}) }
        }
    }

    @Test
    fun plusAddsFiveSecondsToWork() {
        showSetup()

        composeRule.onNodeWithContentDescription("Increase work").performClick()

        composeRule.onNodeWithText("45 s").assertIsDisplayed()
    }

    @Test
    fun minusRemovesFiveSecondsFromRest() {
        showSetup()

        composeRule.onNodeWithContentDescription("Decrease rest").performClick()

        composeRule.onNodeWithText("15 s").assertIsDisplayed()
    }

    @Test
    fun plusAddsOneRound() {
        showSetup()

        composeRule.onNodeWithContentDescription("Increase rounds").performClick()

        composeRule.onNodeWithText("9").assertIsDisplayed()
    }

    @Test
    fun longPressRepeatsTheStep() {
        showSetup()

        composeRule
            .onNodeWithContentDescription(
                "Increase rounds",
            ).performTouchInput { longClick(durationMillis = 1_500) }

        assertTrue("Rounds: ${settings.rounds}", settings.rounds > WorkoutSettings().rounds + 3)
    }

    @Test
    fun minusIsDisabledAtTheMinimum() {
        showSetup(WorkoutSettings(workSeconds = 5, restSeconds = 0, rounds = 1))

        listOf("Decrease work", "Decrease rest", "Decrease rounds").forEach {
            composeRule.onNodeWithContentDescription(it).assertIsNotEnabled()
        }
    }

    @Test
    fun plusIsDisabledAtTheMaximum() {
        showSetup(WorkoutSettings(workSeconds = 3_600, restSeconds = 3_600, rounds = 99))

        listOf("Increase work", "Increase rest", "Increase rounds").forEach {
            composeRule.onNodeWithContentDescription(it).assertIsNotEnabled()
        }
    }

    @Test
    fun durationIsTypedInMinutesAndSeconds() {
        showSetup()

        composeRule.onNodeWithText("40 s").performClick()
        composeRule.onNodeWithText("Minutes").performTextReplacement("1")
        composeRule.onNodeWithText("Seconds").performTextReplacement("30")
        composeRule.onNodeWithText("OK").performClick()

        assertEquals(90, settings.workSeconds)
    }

    @Test
    fun typedValueAboveTheLimitIsLimited() {
        showSetup()

        composeRule.onNodeWithText("20 s").performClick()
        composeRule.onNodeWithText("Minutes").performTextReplacement("99")
        composeRule.onNodeWithText("OK").performClick()

        assertEquals(3_600, settings.restSeconds)
    }

    @Test
    fun cancellingTheEntryKeepsTheValue() {
        showSetup()

        composeRule.onNodeWithText("8").performClick()
        composeRule.onNodeWithText("Cancel").performClick()

        assertEquals(WorkoutSettings(), settings)
    }

    @Test
    fun totalFollowsEachSetting() {
        showSetup(WorkoutSettings(workSeconds = 20, restSeconds = 10, rounds = 8))
        composeRule.onNodeWithText("Total 3:50").assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Increase work").performClick()
        composeRule.onNodeWithText("Total 4:30").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Increase rest").performClick()
        composeRule.onNodeWithText("Total 5:05").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Decrease rounds").performClick()
        composeRule.onNodeWithText("Total 4:25").assertIsDisplayed()
    }

    @Test
    fun everyIconButtonHasALabel() {
        showSetup()

        listOf(
            "Decrease work",
            "Increase work",
            "Decrease rest",
            "Increase rest",
            "Decrease rounds",
            "Increase rounds",
        ).forEach { composeRule.onNodeWithContentDescription(it).assertHasClickAction() }
    }
}
