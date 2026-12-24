package com.turkcedinle.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.turkcedinle.R
import com.turkcedinle.core.Problem
import com.turkcedinle.core.Trouble
import com.turkcedinle.message

@Composable
fun SetupScreen(
    checking: Boolean,
    trouble: Trouble?,
    canCancel: Boolean,
    onCancel: () -> Unit,
    onGetKey: () -> Unit,
    onPaste: () -> String?,
    onSave: (String) -> Unit,
) {
    var key by rememberSaveable { mutableStateOf("") }
    val canSave = key.isNotEmpty() && !checking

    Page {
        Title()
        Panel(stringResource(R.string.setup_title)) {
            Body(stringResource(R.string.setup_body))
            Step(1, stringResource(R.string.setup_step1))
            Step(2, stringResource(R.string.setup_step2))
            Step(3, stringResource(R.string.setup_step3))
            Button(
                onClick = onGetKey,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
            ) { Text(stringResource(R.string.setup_get)) }
            Body(stringResource(R.string.setup_note))
        }
        Panel(null) {
            OutlinedTextField(
                value = key,
                onValueChange = { key = it.trim() },
                label = { Text(stringResource(R.string.setup_field)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    autoCorrectEnabled = false,
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { if (canSave) onSave(key) }),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { onPaste()?.let { key = it } },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) { Text(stringResource(R.string.setup_paste)) }
                FilledTonalButton(
                    onClick = { onSave(key) },
                    enabled = canSave,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Text(stringResource(if (checking) R.string.setup_checking else R.string.setup_save))
                }
            }
            if (trouble != null) {
                val message =
                    if (trouble.problem == Problem.NETWORK) R.string.problem_network_check
                    else trouble.problem.message()
                ErrorNote(stringResource(message), trouble.reply)
            }
        }
        if (canCancel) {
            TextButton(onClick = onCancel) { Text(stringResource(R.string.cancel)) }
        }
    }
}

@Composable
private fun Step(number: Int, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "$number",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
        Column(Modifier.weight(1f).padding(top = 3.dp)) {
            Text(
                text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Preview(showBackground = true, heightDp = 780)
@Composable
private fun SetupPreview() = AppTheme {
    SetupScreen(false, Trouble(Problem.KEY_INVALID, "400 API key not valid."), canCancel = true, {}, {}, { null }, {})
}
