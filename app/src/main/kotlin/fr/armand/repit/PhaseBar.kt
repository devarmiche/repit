// SPDX-License-Identifier: GPL-3.0-or-later

package fr.armand.repit

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

private const val REMAINING_PHASE_ALPHA = 0.3f
private const val MAX_PHASE_SEGMENTS = 20

// With many segments, the gaps still take at most a quarter of the bar.
private const val SEGMENTS_PER_GAP = 4

@Composable
fun PhaseBar(
    state: WorkoutState,
    now: Long,
) {
    val segments = remember(state.phases) { state.segments(MAX_PHASE_SEGMENTS) }
    BoxWithConstraints {
        val gap = minOf(4.dp, maxWidth / (segments.size * SEGMENTS_PER_GAP))
        Row(Modifier.fillMaxWidth().height(12.dp), Arrangement.spacedBy(gap)) {
            var elapsedBefore = 0L
            segments.forEach { segment ->
                val progress = (state.elapsedMillis(now) - elapsedBefore).toFloat() / segment.durationMillis
                elapsedBefore += segment.durationMillis
                Box(
                    Modifier
                        .weight(segment.durationMillis.toFloat())
                        .fillMaxHeight()
                        .background(LocalContentColor.current.copy(alpha = REMAINING_PHASE_ALPHA)),
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(progress.coerceIn(0f, 1f))
                            .fillMaxHeight()
                            .background(LocalContentColor.current),
                    )
                }
            }
        }
    }
}
