// SPDX-License-Identifier: GPL-3.0-or-later

package fr.armand.repit

import android.content.res.Configuration
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

private const val COLOR_TRANSITION_MILLIS = 300
private const val SECONDARY_BUTTON_ALPHA = 0.12f
private const val PAUSE_BUTTON_WEIGHT = 1.5f

private val ScreenPadding = 16.dp
private val SectionSpacing = 16.dp

private val WorkoutState.colors: BlockColors
    @Composable get() =
        when {
            isFinished || currentPhase.type == PhaseType.PREPARATION -> {
                MaterialTheme.colorScheme.neutralColors
            }

            currentPhase.type == PhaseType.WORK -> {
                MaterialTheme.colorScheme.workColors
            }

            else -> {
                MaterialTheme.colorScheme.restColors
            }
        }

@Composable
fun WorkoutScreen(
    state: WorkoutState,
    now: Long,
    onAction: (WorkoutAction) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isStopRequested by rememberSaveable { mutableStateOf(false) }
    val container by animateColorAsState(state.colors.container, tween(COLOR_TRANSITION_MILLIS), label = "container")
    val content by animateColorAsState(state.colors.content, tween(COLOR_TRANSITION_MILLIS), label = "content")

    SystemBarIcons(background = state.colors.container)
    Surface(modifier = modifier.fillMaxSize().keepScreenOn(), color = container, contentColor = content) {
        BoxWithConstraints(Modifier.safeDrawingPadding().padding(ScreenPadding)) {
            if (maxWidth > maxHeight) {
                Row(Modifier.fillMaxSize(), Arrangement.spacedBy(ScreenPadding), Alignment.CenterVertically) {
                    PhaseStatus(state, now, onAction, Modifier.weight(1f).fillMaxHeight())
                    Column(Modifier.weight(1f), Arrangement.spacedBy(SectionSpacing)) {
                        if (!state.isFinished) WorkoutProgress(state, now)
                        WorkoutButtons(state, container, onAction, { isStopRequested = true }, onDismiss)
                    }
                }
            } else {
                Column(Modifier.fillMaxSize(), Arrangement.spacedBy(SectionSpacing)) {
                    PhaseStatus(state, now, onAction, Modifier.weight(1f).fillMaxWidth())
                    if (!state.isFinished) WorkoutProgress(state, now)
                    WorkoutButtons(state, container, onAction, { isStopRequested = true }, onDismiss)
                }
            }
        }
    }

    // The workout goes on behind the question, and its end makes the question pointless.
    if (isStopRequested && !state.isFinished) {
        StopDialog(
            onConfirm = {
                isStopRequested = false
                onAction(WorkoutAction.STOP)
            },
            onDismiss = { isStopRequested = false },
        )
    }
}

@Composable
private fun PhaseStatus(
    state: WorkoutState,
    now: Long,
    onAction: (WorkoutAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val resources = LocalResources.current
    val announcement = resources.workoutTitle(state)
    Column(modifier, Arrangement.Center, Alignment.CenterHorizontally) {
        SingleLineText(
            text =
                stringResource(
                    when {
                        state.isFinished -> R.string.done
                        state.currentPhase.type == PhaseType.PREPARATION -> R.string.get_ready
                        state.currentPhase.type == PhaseType.WORK -> R.string.work
                        else -> R.string.rest
                    },
                ),
            maxFontSize = if (state.isFinished) 96.sp else 48.sp,
            modifier =
                Modifier.semantics {
                    // The round makes the announcement change even between two works without rest.
                    contentDescription = announcement
                    liveRegion = LiveRegionMode.Polite
                },
        )
        if (!state.isFinished) {
            SingleLineText(
                text = resources.formatClock(state.phaseRemainingMillis(now).toDisplayedSeconds()),
                maxFontSize = 230.sp,
                modifier = Modifier.weight(1f, fill = false),
                fontWeight = FontWeight.Bold,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                RoundIconButton(
                    icon = R.drawable.ic_skip_previous,
                    label = R.string.previous_phase,
                    enabled = state.previousPhase != null,
                    contentColor = LocalContentColor.current,
                    onClick = { onAction(WorkoutAction.PREVIOUS_PHASE) },
                )
                SingleLineText(
                    text = stringResource(R.string.round_of, state.currentPhase.round, state.rounds),
                    maxFontSize = 48.sp,
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                )
                RoundIconButton(
                    icon = R.drawable.ic_skip_next,
                    label = R.string.next_phase,
                    enabled = state.nextPhase != null,
                    contentColor = LocalContentColor.current,
                    onClick = { onAction(WorkoutAction.NEXT_PHASE) },
                )
            }
        }
    }
}

@Composable
private fun WorkoutProgress(
    state: WorkoutState,
    now: Long,
) {
    Column(verticalArrangement = Arrangement.spacedBy(SectionSpacing / 2)) {
        PhaseBar(state, now)
        SingleLineText(
            text =
                stringResource(
                    R.string.time_left,
                    LocalResources.current.formatDuration(state.totalRemainingMillis(now).toDisplayedSeconds()),
                ),
            maxFontSize = 28.sp,
        )
    }
}

@Composable
private fun WorkoutButtons(
    state: WorkoutState,
    background: Color,
    onAction: (WorkoutAction) -> Unit,
    onStopClick: () -> Unit,
    onDismiss: () -> Unit,
) {
    val content = LocalContentColor.current
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
        if (state.isFinished) {
            WorkoutButton(R.string.back_to_setup, content, background, onDismiss, Modifier.weight(1f))
        } else {
            WorkoutButton(
                label = if (state.isPaused) R.string.resume else R.string.pause,
                containerColor = content,
                contentColor = background,
                onClick = { onAction(if (state.isPaused) WorkoutAction.RESUME else WorkoutAction.PAUSE) },
                modifier = Modifier.weight(PAUSE_BUTTON_WEIGHT),
            )
            WorkoutButton(
                label = R.string.stop,
                containerColor = content.copy(alpha = SECONDARY_BUTTON_ALPHA),
                contentColor = content,
                onClick = onStopClick,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun WorkoutButton(
    label: Int,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(96.dp),
        colors = ButtonDefaults.buttonColors(containerColor = containerColor, contentColor = contentColor),
        contentPadding = PaddingValues(horizontal = 8.dp),
    ) {
        SingleLineText(stringResource(label), maxFontSize = 28.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun SingleLineText(
    text: String,
    maxFontSize: TextUnit,
    modifier: Modifier = Modifier,
    fontWeight: FontWeight = FontWeight.Medium,
) {
    Text(
        text = text,
        modifier = modifier.fillMaxWidth(),
        autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = maxFontSize),
        fontWeight = fontWeight,
        textAlign = TextAlign.Center,
        lineHeight = 1.15.em,
        maxLines = 1,
    )
}

private val PreviewState = WorkoutState(WorkoutSettings().toPhases(), phaseDeadline = 12_000)

@Preview
@Preview(uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun PreparationPreview() {
    RepitTheme { WorkoutScreen(PreviewState.copy(phaseIndex = 0), now = 8_000, onAction = {}, onDismiss = {}) }
}

@Preview
@Preview(widthDp = 800, heightDp = 360)
@Composable
private fun WorkPreview() {
    RepitTheme { WorkoutScreen(PreviewState.copy(phaseIndex = 5), now = 0, onAction = {}, onDismiss = {}) }
}

@Preview
@Composable
private fun PausedRestPreview() {
    val state = PreviewState.copy(phaseIndex = 6, pausedAt = 0)
    RepitTheme { WorkoutScreen(state, now = 0, onAction = {}, onDismiss = {}) }
}

@Preview
@Composable
private fun DonePreview() {
    val state = PreviewState.copy(phaseIndex = 15, isFinished = true)
    RepitTheme { WorkoutScreen(state, now = 0, onAction = {}, onDismiss = {}) }
}
