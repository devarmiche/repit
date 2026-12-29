// SPDX-License-Identifier: GPL-3.0-or-later

package fr.armand.repit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

private const val SECONDS_PER_MINUTE = 60
private const val MAX_DIGITS = 2

/** Edits a number of rounds, or a duration in seconds split into minutes and seconds. */
@Composable
fun ValueEntryDialog(
    title: String,
    initialValue: Int,
    isDuration: Boolean,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val initialMinutes = if (isDuration) initialValue / SECONDS_PER_MINUTE else 0
    var minutes by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(selectedNumber(initialMinutes))
    }
    var units by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(selectedNumber(initialValue - initialMinutes * SECONDS_PER_MINUTE))
    }
    val focusRequester = remember { FocusRequester() }
    val confirm = { onConfirm(minutes.toNumber() * SECONDS_PER_MINUTE + units.toNumber()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = confirm) { Text(stringResource(R.string.confirm)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
        title = { Text(title) },
        text = {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (isDuration) {
                    NumberField(
                        value = minutes,
                        onValueChange = { minutes = it },
                        label = stringResource(R.string.minutes),
                        onDone = confirm,
                        modifier = Modifier.weight(1f),
                    )
                }
                NumberField(
                    value = units,
                    onValueChange = { units = it },
                    label = stringResource(if (isDuration) R.string.seconds else R.string.rounds),
                    onDone = confirm,
                    modifier = Modifier.weight(1f).focusRequester(focusRequester),
                )
            }
        },
    )
    LaunchedEffect(Unit) { focusRequester.requestFocus() }
}

@Composable
private fun NumberField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    label: String,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { if (it.text.length <= MAX_DIGITS && it.text.all(Char::isDigit)) onValueChange(it) },
        modifier = modifier,
        label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        singleLine = true,
    )
}

private fun selectedNumber(number: Int): TextFieldValue {
    val text = number.toString()
    return TextFieldValue(text, selection = TextRange(0, text.length))
}

private fun TextFieldValue.toNumber(): Int = text.toIntOrNull() ?: 0

@Preview
@Composable
private fun ValueEntryDialogPreview() {
    RepitTheme {
        ValueEntryDialog(title = "Edit work", initialValue = 90, isDuration = true, onConfirm = {}, onDismiss = {})
    }
}
