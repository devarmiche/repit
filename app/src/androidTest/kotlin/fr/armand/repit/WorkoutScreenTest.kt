// SPDX-License-Identifier: GPL-3.0-or-later

package fr.armand.repit

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class WorkoutScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val phases = WorkoutSettings(workSeconds = 90, restSeconds = 20, rounds = 8).toPhases()
    private val workState = WorkoutState(phases, phaseDeadline = 100_000, phaseIndex = 5)
    private val restState = WorkoutState(phases, phaseDeadline = 100_000, phaseIndex = 6)

    private var state by mutableStateOf(workState)
    private var now by mutableStateOf(10_000L)
    private val actions = mutableListOf<WorkoutAction>()
    private var isDismissed = false

    private fun show(initialState: WorkoutState) {
        state = initialState
        composeRule.setContent {
            RepitTheme { WorkoutScreen(state, now, onAction = { actions += it }, onDismiss = { isDismissed = true }) }
        }
    }

    @Test
    fun workShowsThePhaseTheTimeAndTheRound() {
        show(workState)

        listOf("Work", "1:30", "3 of 8").forEach { composeRule.onNodeWithText(it).assertIsDisplayed() }
    }

    @Test
    fun restShowsItsName() {
        show(restState)

        composeRule.onNodeWithText("Rest").assertIsDisplayed()
    }

    @Test
    fun preparationShowsItsName() {
        show(workState.copy(phaseIndex = 0))

        composeRule.onNodeWithText("Get ready").assertIsDisplayed()
    }

    @Test
    fun theTimeIsRoundedUp() {
        show(restState)

        now = 87_999

        composeRule.onNodeWithText("13").assertIsDisplayed()
    }

    @Test
    fun theTotalRemainingTimeIsShown() {
        show(restState.copy(phaseIndex = phases.lastIndex - 1))

        now = 80_000

        composeRule.onNodeWithText("1:50 left").assertIsDisplayed()
    }

    @Test
    fun pauseIsSent() {
        show(workState)

        composeRule.onNodeWithText("Pause").performClick()

        assertEquals(listOf(WorkoutAction.PAUSE), actions)
    }

    @Test
    fun resumeIsSentFromAPause() {
        show(workState.copy(pausedAt = 10_000))

        composeRule.onNodeWithText("Resume").performClick()

        assertEquals(listOf(WorkoutAction.RESUME), actions)
    }

    @Test
    fun stopAsksForAConfirmation() {
        show(workState)

        composeRule.onNodeWithText("Stop").performClick()

        composeRule.onNodeWithText("Stop the workout?").assertIsDisplayed()
        assertEquals(emptyList<WorkoutAction>(), actions)
    }

    @Test
    fun aConfirmedStopIsSent() {
        show(workState)
        composeRule.onNodeWithText("Stop").performClick()

        composeRule.onNodeWithText("Stop workout").performClick()

        assertEquals(listOf(WorkoutAction.STOP), actions)
    }

    @Test
    fun aDeclinedStopKeepsTheWorkout() {
        show(workState)
        composeRule.onNodeWithText("Stop").performClick()

        composeRule.onNodeWithText("Keep going").performClick()

        composeRule.onNodeWithText("Stop the workout?").assertDoesNotExist()
        assertEquals(emptyList<WorkoutAction>(), actions)
    }

    @Test
    fun theEndClosesTheStopQuestion() {
        show(workState)
        composeRule.onNodeWithText("Stop").performClick()

        state = workState.copy(phaseIndex = phases.lastIndex, isFinished = true)

        composeRule.onNodeWithText("Stop the workout?").assertDoesNotExist()
    }

    @Test
    fun theNextPhaseIsRequested() {
        show(workState)

        composeRule.onNodeWithContentDescription("Next phase").performClick()

        assertEquals(listOf(WorkoutAction.NEXT_PHASE), actions)
    }

    @Test
    fun thePreviousPhaseIsRequested() {
        show(workState)

        composeRule.onNodeWithContentDescription("Previous phase").performClick()

        assertEquals(listOf(WorkoutAction.PREVIOUS_PHASE), actions)
    }

    @Test
    fun thePreparationHasNoPreviousPhase() {
        show(workState.copy(phaseIndex = 0))

        composeRule.onNodeWithContentDescription("Previous phase").assertIsNotEnabled()
    }

    @Test
    fun theLastWorkHasNoNextPhase() {
        show(workState.copy(phaseIndex = phases.lastIndex))

        composeRule.onNodeWithContentDescription("Next phase").assertIsNotEnabled()
    }

    @Test
    fun theEndLeadsBackToTheSetup() {
        show(workState.copy(phaseIndex = phases.lastIndex, isFinished = true))
        composeRule.onNodeWithText("Done").assertIsDisplayed()

        composeRule.onNodeWithText("Back to setup").performClick()

        assertTrue(isDismissed)
    }

    @Test
    fun aPhaseChangeIsAnnounced() {
        show(workState)

        state = restState

        composeRule
            .onNodeWithContentDescription("Rest 3 of 8")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
    }

    @Test
    fun aSecondIsNotAnnounced() {
        show(workState)

        now = 11_000

        composeRule.onNodeWithText("1:29").assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.LiveRegion))
    }
}
