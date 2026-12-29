// SPDX-License-Identifier: GPL-3.0-or-later

package fr.armand.repit

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

private const val CONTAINER_ALPHA = 0.12f
private const val DISABLED_CONTENT_ALPHA = 0.38f

@Composable
fun RoundIconButton(
    @DrawableRes icon: Int,
    @StringRes label: Int,
    enabled: Boolean,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    interactionSource: MutableInteractionSource? = null,
) {
    FilledIconButton(
        onClick = onClick,
        modifier = modifier.size(60.dp),
        enabled = enabled,
        colors =
            IconButtonDefaults.filledIconButtonColors(
                containerColor = contentColor.copy(alpha = CONTAINER_ALPHA),
                contentColor = contentColor,
                disabledContainerColor = contentColor.copy(alpha = CONTAINER_ALPHA / 2),
                disabledContentColor = contentColor.copy(alpha = DISABLED_CONTENT_ALPHA),
            ),
        interactionSource = interactionSource,
    ) {
        Icon(painterResource(icon), contentDescription = stringResource(label))
    }
}
