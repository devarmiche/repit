// SPDX-License-Identifier: GPL-3.0-or-later

package fr.armand.repit

import android.content.res.Configuration
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private const val REPEAT_INITIAL_DELAY_MILLIS = 500L
private const val REPEAT_FIRST_INTERVAL_MILLIS = 200L
private const val REPEAT_SHORTEST_INTERVAL_MILLIS = 40L
private const val REPEAT_INTERVAL_FACTOR = 0.9
private const val STEP_BUTTON_CONTAINER_ALPHA = 0.12f
private const val BLOCK_COUNT = 3

private val BlockSpacing = 12.dp
private val ScreenPadding = 16.dp
private val ValueMaxSize = 72.sp
private val WideValueMaxSize = 56.sp

private class SettingLabels(
    @param:StringRes val name: Int,
    @param:StringRes val decrease: Int,
    @param:StringRes val increase: Int,
    @param:StringRes val edit: Int,
)

private val Setting.labels: SettingLabels
    get() =
        when (this) {
            Setting.WORK -> {
                SettingLabels(R.string.work, R.string.decrease_work, R.string.increase_work, R.string.edit_work)
            }

            Setting.REST -> {
                SettingLabels(R.string.rest, R.string.decrease_rest, R.string.increase_rest, R.string.edit_rest)
            }

            Setting.ROUNDS -> {
                SettingLabels(R.string.rounds, R.string.decrease_rounds, R.string.increase_rounds, R.string.edit_rounds)
            }
        }

private val Setting.colors: BlockColors
    @Composable get() =
        when (this) {
            Setting.WORK -> WorkColors
            Setting.REST -> RestColors
            Setting.ROUNDS -> BlockColors(MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.onSurface)
        }

@Composable
fun SetupScreen(
    settings: WorkoutSettings,
    onSettingsChange: (WorkoutSettings) -> Unit,
    onStart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var editedSetting by rememberSaveable { mutableStateOf<Setting?>(null) }

    SystemBarIcons(background = MaterialTheme.colorScheme.background)
    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        BoxWithConstraints(Modifier.safeDrawingPadding().padding(ScreenPadding)) {
            val isWide = maxWidth > maxHeight
            Column(verticalArrangement = Arrangement.spacedBy(BlockSpacing)) {
                SettingBlocks(
                    settings = settings,
                    isWide = isWide,
                    onSettingsChange = onSettingsChange,
                    onEdit = { editedSetting = it },
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = stringResource(R.string.total, LocalResources.current.formatDuration(settings.totalSeconds)),
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center,
                )
                Button(onClick = onStart, modifier = Modifier.fillMaxWidth().height(80.dp)) {
                    Text(
                        text = stringResource(R.string.start),
                        autoSize = TextAutoSize.StepBased(maxFontSize = 28.sp),
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Medium),
                        maxLines = 1,
                    )
                }
            }
        }
    }

    editedSetting?.let { setting ->
        ValueEntryDialog(
            title = stringResource(setting.labels.edit),
            initialValue = settings[setting],
            isDuration = setting != Setting.ROUNDS,
            onConfirm = {
                onSettingsChange(settings.with(setting, it))
                editedSetting = null
            },
            onDismiss = { editedSetting = null },
        )
    }
}

@Composable
private fun SettingBlocks(
    settings: WorkoutSettings,
    isWide: Boolean,
    onSettingsChange: (WorkoutSettings) -> Unit,
    onEdit: (Setting) -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier) {
        val viewportHeight = maxHeight
        val block: @Composable (Setting, Modifier) -> Unit = { setting, blockModifier ->
            SettingBlock(
                setting = setting,
                value = settings[setting],
                isWide = isWide,
                onValueChange = { onSettingsChange(settings.with(setting, it)) },
                onEdit = { onEdit(setting) },
                modifier = blockModifier,
            )
        }
        val scrollModifier = Modifier.verticalScroll(rememberScrollState())
        if (isWide) {
            Row(scrollModifier, horizontalArrangement = Arrangement.spacedBy(BlockSpacing)) {
                Setting.entries.forEach { block(it, Modifier.weight(1f).heightIn(min = viewportHeight)) }
            }
        } else {
            val blockHeight = (viewportHeight - BlockSpacing * (BLOCK_COUNT - 1)) / BLOCK_COUNT
            Column(scrollModifier, verticalArrangement = Arrangement.spacedBy(BlockSpacing)) {
                Setting.entries.forEach { block(it, Modifier.fillMaxWidth().heightIn(min = blockHeight)) }
            }
        }
    }
}

@Composable
private fun SettingBlock(
    setting: Setting,
    value: Int,
    isWide: Boolean,
    onValueChange: (Int) -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val decreaseButton = @Composable {
        StepButton(
            icon = R.drawable.ic_remove,
            label = setting.labels.decrease,
            enabled = value > setting.range.first,
            colors = setting.colors,
            onStep = { onValueChange(value - setting.step) },
        )
    }
    val increaseButton = @Composable {
        StepButton(
            icon = R.drawable.ic_add,
            label = setting.labels.increase,
            enabled = value < setting.range.last,
            colors = setting.colors,
            onStep = { onValueChange(value + setting.step) },
        )
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(32.dp),
        color = setting.colors.container,
        contentColor = setting.colors.content,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = if (isWide) 8.dp else 16.dp),
            verticalArrangement = Arrangement.SpaceEvenly,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(stringResource(setting.labels.name), style = MaterialTheme.typography.titleLarge)
            if (isWide) {
                SettingValue(setting, value, WideValueMaxSize, onEdit, Modifier.fillMaxWidth())
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                    decreaseButton()
                    increaseButton()
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    decreaseButton()
                    SettingValue(setting, value, ValueMaxSize, onEdit, Modifier.weight(1f))
                    increaseButton()
                }
            }
        }
    }
}

@Composable
private fun SettingValue(
    setting: Setting,
    value: Int,
    maxFontSize: TextUnit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val resources = LocalResources.current
    Text(
        text = if (setting == Setting.ROUNDS) resources.formatClock(value) else resources.formatDuration(value),
        modifier =
            modifier
                .padding(horizontal = 8.dp)
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClickLabel = stringResource(setting.labels.edit), role = Role.Button, onClick = onEdit),
        autoSize = TextAutoSize.StepBased(maxFontSize = maxFontSize),
        style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.Medium),
        textAlign = TextAlign.Center,
        maxLines = 1,
    )
}

@Composable
private fun StepButton(
    @DrawableRes icon: Int,
    @StringRes label: Int,
    enabled: Boolean,
    colors: BlockColors,
    onStep: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val currentOnStep by rememberUpdatedState(onStep)
    var hasRepeated by remember { mutableStateOf(false) }

    LaunchedEffect(isPressed) {
        if (isPressed) {
            hasRepeated = false
            delay(REPEAT_INITIAL_DELAY_MILLIS)
            hasRepeated = true
            var interval = REPEAT_FIRST_INTERVAL_MILLIS
            while (true) {
                currentOnStep()
                delay(interval)
                interval = (interval * REPEAT_INTERVAL_FACTOR).toLong().coerceAtLeast(REPEAT_SHORTEST_INTERVAL_MILLIS)
            }
        }
    }

    FilledIconButton(
        onClick = {
            // Releasing a long press also triggers a click, which must not add a step.
            if (!hasRepeated) onStep()
            hasRepeated = false
        },
        modifier = Modifier.size(60.dp),
        enabled = enabled,
        colors =
            IconButtonDefaults.filledIconButtonColors(
                containerColor = colors.content.copy(alpha = STEP_BUTTON_CONTAINER_ALPHA),
                contentColor = colors.content,
                disabledContainerColor = colors.content.copy(alpha = STEP_BUTTON_CONTAINER_ALPHA / 2),
                disabledContentColor = colors.content.copy(alpha = 0.38f),
            ),
        interactionSource = interactionSource,
    ) {
        Icon(painterResource(icon), contentDescription = stringResource(label))
    }
}

@Preview
@Preview(uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(widthDp = 800, heightDp = 360)
@Composable
private fun SetupScreenPreview() {
    RepitTheme { SetupScreen(settings = WorkoutSettings(), onSettingsChange = {}, onStart = {}) }
}
