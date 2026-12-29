// SPDX-License-Identifier: GPL-3.0-or-later

package fr.armand.repit

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.core.view.WindowCompat

private const val LIGHT_BACKGROUND_LUMINANCE = 0.5f

private val LightColorScheme =
    lightColorScheme(
        primary = Color(0xFF1A1C16),
        onPrimary = Color(0xFFF8FAF1),
        background = Color(0xFFF8FAF1),
        onBackground = Color(0xFF1A1C16),
        surface = Color(0xFFECEFE3),
        onSurface = Color(0xFF1A1C16),
        surfaceContainerHigh = Color(0xFFECEFE3),
        onSurfaceVariant = Color(0xFF45483C),
        outline = Color(0xFF45483C),
    )

private val DarkColorScheme =
    darkColorScheme(
        primary = Color(0xFFE3E4D8),
        onPrimary = Color(0xFF12140D),
        background = Color(0xFF12140D),
        onBackground = Color(0xFFE3E4D8),
        surface = Color(0xFF1E211A),
        onSurface = Color(0xFFE3E4D8),
        surfaceContainerHigh = Color(0xFF1E211A),
        onSurfaceVariant = Color(0xFFC6C8B9),
        outline = Color(0xFFC6C8B9),
    )

// Roboto Flex digits all share one advance width by default, so times need no "tnum" feature.
private val RobotoFlex =
    FontFamily(
        listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.Bold).map { weight ->
            Font(
                resId = R.font.roboto_flex,
                weight = weight,
                variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
            )
        },
    )

private fun TextStyle.withRobotoFlex() = copy(fontFamily = RobotoFlex)

private val RepitTypography =
    Typography().run {
        copy(
            displayLarge = displayLarge.withRobotoFlex(),
            displayMedium = displayMedium.withRobotoFlex(),
            displaySmall = displaySmall.withRobotoFlex(),
            headlineLarge = headlineLarge.withRobotoFlex(),
            headlineMedium = headlineMedium.withRobotoFlex(),
            headlineSmall = headlineSmall.withRobotoFlex(),
            titleLarge = titleLarge.withRobotoFlex(),
            titleMedium = titleMedium.withRobotoFlex(),
            titleSmall = titleSmall.withRobotoFlex(),
            bodyLarge = bodyLarge.withRobotoFlex(),
            bodyMedium = bodyMedium.withRobotoFlex(),
            bodySmall = bodySmall.withRobotoFlex(),
            labelLarge = labelLarge.withRobotoFlex(),
            labelMedium = labelMedium.withRobotoFlex(),
            labelSmall = labelSmall.withRobotoFlex(),
        )
    }

/** Keeps the system bar icons readable on [background]. */
@Composable
fun SystemBarIcons(background: Color) {
    val window = LocalActivity.current?.window ?: return
    SideEffect {
        WindowCompat.getInsetsController(window, window.decorView).run {
            isAppearanceLightStatusBars = background.luminance() > LIGHT_BACKGROUND_LUMINANCE
            isAppearanceLightNavigationBars = background.luminance() > LIGHT_BACKGROUND_LUMINANCE
        }
    }
}

@Composable
fun RepitTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColorScheme else LightColorScheme,
        typography = RepitTypography,
        content = content,
    )
}
