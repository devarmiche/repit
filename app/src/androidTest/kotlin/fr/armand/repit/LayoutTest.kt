// SPDX-License-Identifier: GPL-3.0-or-later

package fr.armand.repit

import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.Locales
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.then
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

private val Portrait = DpSize(360.dp, 640.dp)
private val Landscape = DpSize(640.dp, 360.dp)

/** Checks the longest texts, the largest system font and small screens together. */
class LayoutTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun show(
        size: DpSize,
        content: @Composable () -> Unit,
    ) = composeRule.setContent {
        DeviceConfigurationOverride(
            DeviceConfigurationOverride.ForcedSize(size) then
                DeviceConfigurationOverride.FontScale(2f) then
                DeviceConfigurationOverride.Locales(LocaleList("en-XA")),
        ) { RepitTheme(content) }
    }

    private fun showSetup(size: DpSize) =
        show(size) {
            SetupScreen(WorkoutSettings(workSeconds = 3_600, restSeconds = 3_600, rounds = 99), {}, {})
        }

    private fun showWorkout(size: DpSize) =
        show(size) {
            val phases = WorkoutSettings(workSeconds = 3_600, restSeconds = 3_600, rounds = 99).toPhases()
            WorkoutScreen(WorkoutState(phases, phaseDeadline = 3_600_000, phaseIndex = 0), now = 0, {}, {})
        }

    private fun SemanticsNode.textLayout(): TextLayoutResult {
        val layouts = mutableListOf<TextLayoutResult>()
        val wasRead = config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
        assertEquals(true, wasRead)
        return layouts.single()
    }

    // hasVisualOverflow is also true for a text that wraps its content, so it cannot be used here.
    private fun TextLayoutResult.isCut(): Boolean =
        multiParagraph.didExceedMaxLines ||
            multiParagraph.height > size.height ||
            (0 until lineCount).any { getLineRight(it) - getLineLeft(it) > size.width }

    private fun assertNoTextIsCut() {
        val textNodes =
            composeRule
                .onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text), useUnmergedTree = true)
                .fetchSemanticsNodes()
        val cutTexts =
            textNodes
                .filter { it.textLayout().isCut() }
                .map { it.config[SemanticsProperties.Text] }
        assertTrue(textNodes.isNotEmpty())
        assertEquals(emptyList<Any>(), cutTexts)
    }

    @Test
    fun setupShowsItsWholeTextsInPortrait() {
        showSetup(Portrait)

        assertNoTextIsCut()
    }

    @Test
    fun setupShowsItsWholeTextsInLandscape() {
        showSetup(Landscape)

        assertNoTextIsCut()
    }

    @Test
    fun setupButtonsStayReachableInLandscape() {
        showSetup(Landscape)

        val stepButtons = composeRule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.ContentDescription))
        repeat(6) { stepButtons[it].performScrollTo().assertIsDisplayed() }
    }

    @Test
    fun workoutShowsItsWholeTextsInPortrait() {
        showWorkout(Portrait)

        assertNoTextIsCut()
    }

    @Test
    fun workoutShowsItsWholeTextsInLandscape() {
        showWorkout(Landscape)

        assertNoTextIsCut()
    }

    @Test
    fun stopQuestionShowsItsWholeTexts() {
        show(Portrait) { StopDialog(onConfirm = {}, onDismiss = {}) }

        assertNoTextIsCut()
    }

    @Test
    fun workoutButtonsAreVisibleInLandscape() {
        showWorkout(Landscape)

        val buttons = composeRule.onAllNodes(hasClickAction())
        repeat(4) { buttons[it].assertIsDisplayed() }
    }

    @Test
    fun visibleTextsComeFromTheResources() {
        showSetup(Portrait)

        composeRule.onNodeWithText("Start").assertDoesNotExist()
    }
}
