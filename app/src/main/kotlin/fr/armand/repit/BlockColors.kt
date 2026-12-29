// SPDX-License-Identifier: GPL-3.0-or-later

package fr.armand.repit

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
data class BlockColors(
    val container: Color,
    val content: Color,
)

// A strong and a soft colour stay easy to tell apart from two metres, even with a grey wallpaper.
val ColorScheme.workColors get() = BlockColors(container = primary, content = onPrimary)
val ColorScheme.restColors get() = BlockColors(container = secondaryContainer, content = onSecondaryContainer)
val ColorScheme.neutralColors get() = BlockColors(container = surfaceContainerHigh, content = onSurface)
