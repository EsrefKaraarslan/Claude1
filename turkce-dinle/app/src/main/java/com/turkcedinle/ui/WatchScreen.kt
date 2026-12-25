package com.turkcedinle.ui

import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.turkcedinle.R
import com.turkcedinle.WatchState
import com.turkcedinle.core.Problem
import com.turkcedinle.message
import kotlinx.coroutines.delay

@Composable
fun WatchScreen(
    state: WatchState,
    /** Telefon yan tutuluyor; video oynarken ekranda yalnızca o kalır. */
    wide: Boolean,
    video: View?,
    fullScreen: View?,
    onOpenYoutube: () -> Unit,
    onAgain: () -> Unit,
    onCopyReport: () -> Unit,
    onClose: () -> Unit,
) {
    // Ekranda yer değiştirirken video kopmasın diye bütün olarak taşınır.
    val player = remember(video) { video?.let { movableContentOf { shape: Modifier -> Embedded(it, shape) } } }
    val details = @Composable { place: Modifier -> Details(state, place, onOpenYoutube, onAgain, onCopyReport, onClose) }
    val alone = wide && state.started && state.refusal == null && !state.waiting && state.trouble?.problem?.fatal != true
    Box(Modifier.fillMaxSize().background(if (alone) Color.Black else MaterialTheme.colorScheme.background)) {
        when {
            state.refusal != null || player == null -> details(Modifier.safeDrawingPadding())
            alone -> player(Modifier.fillMaxSize())
            wide -> Row(Modifier.fillMaxSize().safeDrawingPadding()) {
                player(Modifier.weight(2f).then(if (state.tall) Modifier.fillMaxHeight() else Modifier.aspectRatio(16f / 9)))
                details(Modifier.weight(1f))
            }

            else -> Column(Modifier.fillMaxSize().safeDrawingPadding()) {
                player(Modifier.fillMaxWidth().then(if (state.tall) Modifier.weight(1f) else Modifier.aspectRatio(16f / 9)))
                details(Modifier)
            }
        }
        if (fullScreen != null) Embedded(fullScreen, Modifier.fillMaxSize().background(Color.Black))
    }
}

@Composable
private fun Embedded(view: View, modifier: Modifier) = AndroidView(
    factory = {
        (view.parent as? ViewGroup)?.removeView(view)
        view
    },
    modifier = modifier.clipToBounds(), // WebView zeminini kendi sınırlarının dışına da boyuyor.
)

@Composable
private fun Details(
    state: WatchState,
    modifier: Modifier,
    onOpenYoutube: () -> Unit,
    onAgain: () -> Unit,
    onCopyReport: () -> Unit,
    onClose: () -> Unit,
) {
    Column(
        modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (state.title.isNotEmpty()) {
            Text(
                state.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        val refusal = state.refusal
        if (refusal != null) {
            ErrorNote(stringResource(refusal.text), "")
            if (refusal.elsewhere) {
                Button(onClick = onOpenYoutube, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.watch_open_youtube))
                }
            }
            if (refusal.again) TextButton(onClick = onAgain) { Text(stringResource(R.string.watch_again)) }
            TextButton(onClick = onClose) { Text(stringResource(R.string.watch_close)) }
            ReportButton(state.copied, onCopyReport)
            return@Column
        }
        // Türkçesi hazır ama YouTube videoyu daha göndermedi.
        val loading = !state.started && (state.prepared >= 1 || !state.waiting)
        val slow by produceState(false, loading) {
            value = false
            if (loading) delay(PATIENCE_MS)
            value = loading
        }
        val status = when {
            loading && slow -> R.string.watch_slow
            loading -> R.string.watch_loading
            state.waiting -> R.string.watch_preparing
            else -> R.string.watch_playing
        }
        Body(stringResource(status), Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        if (state.waiting || loading) {
            val bar = Modifier.fillMaxWidth()
            // Google'ın dinleyip ilk sözü yazması birkaç saniye sürer; o sırada oran belli değildir.
            if (state.prepared > 0 && !loading) LinearProgressIndicator({ state.prepared }, bar) else LinearProgressIndicator(bar)
        }
        if (state.phoneVoice) Body(stringResource(R.string.watch_phone_voice))
        if (loading && slow) TextButton(onClick = onAgain) { Text(stringResource(R.string.watch_again)) }
        state.trouble?.takeIf { state.waiting || it.problem.fatal || it.problem == Problem.BLOCKED }?.let {
            val text = if (it.problem in UNWILLING) R.string.watch_denied else it.problem.message()
            ErrorNote(stringResource(text), it.reply)
        }
        ReportButton(state.copied, onCopyReport)
    }
}

/** Video bu kadar sürede başlamazsa yeniden denemek önerilir. */
private const val PATIENCE_MS = 12_000L

/** Linkle izlerken bunların nedeni çoğunlukla videodur. */
private val UNWILLING = setOf(Problem.DENIED, Problem.REJECTED)

@Composable
private fun ReportButton(copied: Boolean, onCopy: () -> Unit) {
    TextButton(onClick = onCopy) { Text(stringResource(R.string.watch_report)) }
    if (copied) Body(stringResource(R.string.watch_report_copied))
}
