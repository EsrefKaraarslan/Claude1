package com.elfali.cekim.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.elfali.cekim.camera.ShotAnalyzer
import com.elfali.cekim.flow.Review
import com.elfali.cekim.flow.SessionViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun ReviewScreen(vm: SessionViewModel, analyzer: ShotAnalyzer) {
    val c = vm.pending ?: return
    BackHandler { vm.retake() }
    val best = c.best
    var whole by remember(best?.file) { mutableStateOf<ImageBitmap?>(null) }
    var palm by remember(best?.file) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(best?.file) {
        val f = best?.file ?: return@LaunchedEffect
        whole = withContext(Dispatchers.IO) { runCatching { analyzer.preview(f)?.asImageBitmap() }.getOrNull() }
        val a = best.analysis
        if (a != null && !c.step.kind.isSideView) {
            palm = withContext(Dispatchers.IO) { runCatching { analyzer.palmCrop(f, a)?.asImageBitmap() }.getOrNull() }
        }
    }
    val notes = remember(c) { Review.notes(c, vm.firstLight(c.step.hand)) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Kontrol", style = MaterialTheme.typography.labelMedium, color = KahveAcik)
        Text(c.step.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Kahve)

        if (notes.isEmpty()) {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFDFF1E6))) {
                Text("Sorun görünmüyor. Aşağıdaki yakın görüntüde çizgiler net seçiliyorsa devam edin.", Modifier.padding(12.dp))
            }
        } else {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF0CC))) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    notes.forEach { Text("• $it") }
                }
            }
        }

        c.flex?.let { f ->
            Text(
                if (f.samples.size >= 10) "Başparmak ucu en çok yaklaşık ${f.maxBackBendDeg.toInt()}° geriye esnedi " +
                    "(${f.samples.size} kare ölçüldü). Bu ölçüm kaba bir tahmindir; asıl değerlendirme fotoğraflardan yapılır."
                else "Esneklik ölçülemedi.",
                style = MaterialTheme.typography.bodyMedium,
            )
        }

        if (palm != null) {
            Text("Avuç, tam çözünürlük (iki parmakla büyütebilirsiniz)", style = MaterialTheme.typography.labelLarge)
            ZoomableImage(palm!!)
        }
        Text("En net kare (${c.shots.size} kare çekildi)", style = MaterialTheme.typography.labelLarge)
        val w = whole
        if (w == null) {
            Box(Modifier.fillMaxWidth().aspectRatio(3f / 4f), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else {
            ZoomableImage(w)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = vm::retake, modifier = Modifier.weight(1f).height(52.dp)) { Text("Tekrar çek") }
            Button(onClick = vm::accept, modifier = Modifier.weight(1f).height(52.dp)) {
                Text("Uygun, devam")
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun ZoomableImage(img: ImageBitmap) {
    var scale by remember(img) { mutableFloatStateOf(1f) }
    var offset by remember(img) { mutableStateOf(Offset.Zero) }
    Box(
        Modifier.fillMaxWidth()
            .aspectRatio(img.width.toFloat() / img.height.toFloat())
            .clipToBounds()
            .background(Color.Black)
            .pointerInput(img) {
                // Two fingers zoom; one finger pans only once zoomed in, so the page still scrolls.
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        val fingers = event.changes.count { it.pressed }
                        if (fingers >= 2 || scale > 1f) {
                            scale = (scale * event.calculateZoom()).coerceIn(1f, 6f)
                            offset = if (scale <= 1.01f) Offset.Zero else offset + event.calculatePan()
                            event.changes.forEach { if (it.positionChanged()) it.consume() }
                        }
                    } while (event.changes.any { it.pressed })
                }
            },
    ) {
        Image(
            bitmap = img,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize().graphicsLayer {
                scaleX = scale; scaleY = scale
                translationX = offset.x; translationY = offset.y
            },
        )
    }
}
