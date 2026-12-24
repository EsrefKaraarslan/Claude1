package com.turkcedinle.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.turkcedinle.LiveState
import com.turkcedinle.Phase
import com.turkcedinle.R
import com.turkcedinle.Voice

@Composable
fun HomeScreen(
    state: LiveState,
    duck: Boolean,
    voice: Voice,
    canAddTile: Boolean,
    /** Panodaki yazıda YouTube linki çıkmadı. */
    linkMissing: Boolean,
    onOpenLink: () -> Unit,
    onToggle: () -> Unit,
    onDuck: (Boolean) -> Unit,
    onVoice: (Voice) -> Unit,
    onAddTile: () -> Unit,
    onChangeKey: () -> Unit,
) {
    Page {
        Title()
        Panel(stringResource(R.string.link_title)) {
            Body(stringResource(R.string.link_body))
            Button(onClick = onOpenLink, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                Text(stringResource(R.string.link_open), style = MaterialTheme.typography.titleMedium)
            }
            if (linkMissing) ErrorNote(stringResource(R.string.link_missing), "")
            Body(stringResource(R.string.link_note))
        }

        Panel(stringResource(R.string.live_title)) {
            Body(stringResource(R.string.live_body))
            FilledTonalButton(onClick = onToggle, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(stringResource(if (state.running) R.string.stop else R.string.start))
            }
            Body(stringResource(state.status()), Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            state.warning()?.let { ErrorNote(stringResource(it), state.trouble?.reply.orEmpty()) }
        }

        if (canAddTile) {
            Panel(stringResource(R.string.tile_title)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Body(stringResource(R.string.tile_body), Modifier.weight(1f))
                    FilledTonalButton(onClick = onAddTile, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.tile_add))
                    }
                }
            }
        }

        Panel(stringResource(R.string.settings_title)) {
            Row(
                modifier = Modifier.toggleable(value = duck, role = Role.Switch, onValueChange = onDuck),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Label(stringResource(R.string.duck_title))
                    Body(stringResource(R.string.duck_body))
                }
                Switch(checked = duck, onCheckedChange = null)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Label(stringResource(R.string.voice_title))
            VoicePicker(voice, onVoice)
            if (state.running) Body(stringResource(R.string.voice_note))
        }

        Panel(stringResource(R.string.info_title)) {
            Body(stringResource(R.string.info_privacy))
            Body(stringResource(R.string.info_free))
            Body(stringResource(R.string.info_data))
        }
        TextButton(onClick = onChangeKey) { Text(stringResource(R.string.key_change)) }
    }
}

@Composable
private fun Label(text: String) = Text(
    text,
    style = MaterialTheme.typography.bodyLarge,
    fontWeight = FontWeight.Medium,
    color = MaterialTheme.colorScheme.onSurface,
)

@Composable
private fun VoicePicker(selected: Voice, onVoice: (Voice) -> Unit) {
    Column(Modifier.selectableGroup()) {
        Voice.entries.forEach { voice ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .selectable(voice == selected, role = Role.RadioButton) { onVoice(voice) },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                RadioButton(selected = voice == selected, onClick = null)
                Text(
                    stringResource(voice.label),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Preview(showBackground = true, heightDp = 1200)
@Composable
private fun HomePreview() = AppTheme {
    HomeScreen(
        LiveState(phase = Phase.LIVE, level = 0.7f, speaking = true),
        duck = true, voice = Voice.SPEAKER, canAddTile = true, linkMissing = false, {}, {}, {}, {}, {}, {},
    )
}
