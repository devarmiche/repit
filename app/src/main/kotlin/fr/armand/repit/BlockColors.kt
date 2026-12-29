// SPDX-License-Identifier: GPL-3.0-or-later

package fr.armand.repit

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
data class BlockColors(
    val container: Color,
    val content: Color,
)

val WorkColors = BlockColors(container = Color(0xFFC9F26B), content = Color(0xFF182000))
val RestColors = BlockColors(container = Color(0xFF12304A), content = Color(0xFFD5E8FF))
