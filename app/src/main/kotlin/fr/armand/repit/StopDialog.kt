// SPDX-License-Identifier: GPL-3.0-or-later

package fr.armand.repit

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview

@Composable
fun StopDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(R.string.confirm_stop)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.keep_going)) } },
        title = { Text(stringResource(R.string.stop_question)) },
    )
}

@Preview
@Composable
private fun StopDialogPreview() {
    RepitTheme { StopDialog(onConfirm = {}, onDismiss = {}) }
}
