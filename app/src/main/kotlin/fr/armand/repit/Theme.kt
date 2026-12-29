// SPDX-License-Identifier: GPL-3.0-or-later

package fr.armand.repit

import android.content.Context
import android.os.Build
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.core.view.WindowCompat

private const val LIGHT_BACKGROUND_LUMINANCE = 0.5f

/** The colours of the wallpaper, which exist from Android 12, or else the default ones of Material. */
fun repitColorScheme(
    context: Context,
    isDark: Boolean,
): ColorScheme =
    when {
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S -> if (isDark) darkColorScheme() else lightColorScheme()
        isDark -> dynamicDarkColorScheme(context)
        else -> dynamicLightColorScheme(context)
    }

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
        colorScheme = repitColorScheme(LocalContext.current, isSystemInDarkTheme()),
        typography = RepitTypography,
        content = content,
    )
}
