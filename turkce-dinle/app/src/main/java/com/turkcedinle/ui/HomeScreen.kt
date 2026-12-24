package com.turkcedinle.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.turkcedinle.LiveState
import com.turkcedinle.Phase
import com.turkcedinle.R
import com.turkcedinle.core.PhoneTranslator.Line
import com.turkcedinle.core.Problem
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    state: LiveState,
    duck: Boolean,
    slowPhone: Boolean,
    canAddTile: Boolean,
    onToggle: () -> Unit,
    onDuck: (Boolean) -> Unit,
    onAddTile: () -> Unit,
    onVoiceSettings: () -> Unit,
    onInstallVoice: () -> Unit,
) {
    Page {
        Title()
        ListenButton(state, onToggle)
        Text(
            state.status(LocalContext.current.resources),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier
                .fillMaxWidth()
                .semantics { liveRegion = LiveRegionMode.Polite },
        )
        state.warning()?.let { ErrorNote(stringResource(it)) }
        if (state.problem == Problem.NO_TURKISH_VOICE) {
            Button(onClick = onInstallVoice, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                Text(stringResource(R.string.voice_install))
            }
        }
        if (slowPhone && state.phase != Phase.TOO_SLOW) Body(stringResource(R.string.slow_phone))
        state.line?.let { LastLine(it) }

        if (canAddTile) {
            Panel(stringResource(R.string.tile_title)) {
                Setting(stringResource(R.string.tile_body), stringResource(R.string.tile_add), onAddTile)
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
            Setting(stringResource(R.string.voice_body), stringResource(R.string.voice_change), onVoiceSettings)
        }

        Panel(stringResource(R.string.info_title)) {
            Body(stringResource(R.string.info_privacy))
            Body(stringResource(R.string.info_data))
            Body(stringResource(R.string.info_battery))
            Body(stringResource(R.string.info_accuracy))
            Body(stringResource(R.string.info_credits))
        }
    }
}

/** Son çevrilen söz. Çevirinin videonun kaç saniye gerisinden geldiğini de gösterir. */
@Composable
private fun LastLine(line: Line) {
    Panel(stringResource(R.string.line_title)) {
        Text(line.turkish, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
        Body(line.original)
        Text(
            stringResource(R.string.line_lag, (line.lagMs / 1_000f).roundToInt()),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun Setting(text: String, button: String, onClick: () -> Unit) = Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
) {
    Body(text, Modifier.weight(1f))
    FilledTonalButton(onClick = onClick, modifier = Modifier.heightIn(min = 48.dp)) { Text(button) }
}

@Composable
private fun Label(text: String) = Text(
    text,
    style = MaterialTheme.typography.bodyLarge,
    fontWeight = FontWeight.Medium,
    color = MaterialTheme.colorScheme.onSurface,
)

/** Büyük yuvarlak düğme. İçindeki çubuklar videodan gelen sese göre oynar. */
@Composable
private fun ListenButton(state: LiveState, onToggle: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val fill = if (state.running) colors.primaryContainer else colors.primary
    val ink = if (state.running) colors.onPrimaryContainer else colors.onPrimary
    val level by animateFloatAsState(if (state.running) state.level else 0f, tween(120), label = "level")

    Box(
        modifier = Modifier.padding(vertical = 12.dp).size(212.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(212.dp)) {
            drawCircle(colors.primary.copy(alpha = 0.10f), radius = size.minDimension / 2 * (0.88f + 0.12f * level))
        }
        Column(
            modifier = Modifier
                .size(180.dp)
                .clip(CircleShape)
                .background(fill)
                .clickable(role = Role.Button, onClick = onToggle),
            verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Bars(ink, level)
            Text(
                stringResource(if (state.running) R.string.stop else R.string.start),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = ink,
            )
        }
    }
}

private val BAR_HEIGHTS = floatArrayOf(0.30f, 0.80f, 0.42f, 1.0f, 0.30f)

@Composable
private fun Bars(color: Color, level: Float) {
    Canvas(Modifier.size(width = 84.dp, height = 60.dp)) {
        val stroke = 9.dp.toPx()
        val gap = (size.width - stroke) / (BAR_HEIGHTS.size - 1)
        BAR_HEIGHTS.forEachIndexed { i, base ->
            // Sessizken simgedeki biçim; ses geldikçe çubuklar uzar.
            val height = (size.height - stroke) * (base * (0.75f + 0.25f * level) + 0.35f * level).coerceAtMost(1f)
            val x = stroke / 2 + gap * i
            drawLine(
                color = color,
                start = Offset(x, center.y - height / 2),
                end = Offset(x, center.y + height / 2),
                strokeWidth = stroke,
                cap = StrokeCap.Round,
            )
        }
    }
}

@Preview(showBackground = true, heightDp = 1200)
@Composable
private fun HomePreview() = AppTheme {
    HomeScreen(
        LiveState(
            phase = Phase.LIVE, level = 0.7f, speaking = true,
            line = Line("The more choice people have,", "İnsanların ne kadar çok seçeneği varsa,", 3_400),
        ),
        duck = true, slowPhone = false, canAddTile = true, {}, {}, {}, {}, {},
    )
}
