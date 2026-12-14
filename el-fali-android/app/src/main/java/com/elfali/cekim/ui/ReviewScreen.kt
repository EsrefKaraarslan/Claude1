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
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Path
import com.elfali.cekim.camera.ShotAnalyzer
import com.elfali.cekim.lines.LineDetector
import com.elfali.cekim.lines.LineResult
import com.elfali.cekim.quality.StepKind
import com.elfali.cekim.flow.Review
import com.elfali.cekim.flow.SessionViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun ReviewScreen(vm: SessionViewModel, analyzer: ShotAnalyzer, lineDetector: LineDetector) {
    val c = vm.pending ?: return
    BackHandler { vm.retake() }
    val best = c.best
    var whole by remember(best?.file) { mutableStateOf<ImageBitmap?>(null) }
    var palm by remember(best?.file) { mutableStateOf<ImageBitmap?>(null) }
    var wholeRaw by remember(best?.file) { mutableStateOf<Bitmap?>(null) }
    val wantLines = c.step.kind == StepKind.PALM || c.step.kind == StepKind.PALM_LIGHT2
    var lineState by remember(best?.file) { mutableStateOf(if (wantLines) "Çizgiler aranıyor…" else null) }
    LaunchedEffect(best?.file) {
        val f = best?.file ?: return@LaunchedEffect
        wholeRaw = withContext(Dispatchers.IO) { runCatching { analyzer.preview(f) }.getOrNull() }
        whole = wholeRaw?.asImageBitmap()
        val a = best.analysis
        if (a != null && !c.step.kind.isSideView) {
            palm = withContext(Dispatchers.IO) { runCatching { analyzer.palmCrop(f, a)?.asImageBitmap() }.getOrNull() }
        }
        if (wantLines) {
            if (a?.pose == null || !lineDetector.available) {
                lineState = if (a?.pose == null) "El bulunamadığı için çizgi aranamadı." else null
            } else {
                val r = withContext(Dispatchers.Default) { runCatching { lineDetector.detect(f, a) } }
                r.onSuccess { res ->
                    vm.setLines(f, res)
                    lineState = when {
                        res == null -> "Çizgiler aranamadı."
                        res.lines.isEmpty() -> "Belirgin ana çizgi bulunamadı. Işık ya da netlik yetersiz olabilir."
                        else -> null
                    }
                    val base = wholeRaw
                    if (res != null && base != null && res.lines.isNotEmpty()) {
                        whole = withContext(Dispatchers.Default) { drawLines(base, res).asImageBitmap() }
                    }
                }.onFailure { lineState = "Çizgi tespiti çalışmadı: ${it.message}" }
            }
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
        if (wantLines) {
            val lr = c.lines
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFF3ECE4))) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Otomatik çizgi tespiti (deneme)", fontWeight = FontWeight.Bold)
                    lineState?.let { Text(it) }
                    lr?.lines?.forEach { l ->
                        Text(
                            "■ ${l.name.tr}: ~${l.lengthMm.toInt()} mm" + if (l.pieces > 1) ", ${l.pieces} parça" else "",
                            color = Color(l.name.argb),
                        )
                    }
                    if (lr != null && lr.lines.isNotEmpty()) {
                        Text(
                            "Çizgiler aşağıdaki fotoğrafın üzerine çizildi. Yanlış görünüyorsa sorun değil; asıl okuma fotoğraftan yapılır.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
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

/** A copy of [base] (the upright preview) with the detected lines drawn on it. */
private fun drawLines(base: Bitmap, r: LineResult): Bitmap {
    val out = base.copy(Bitmap.Config.ARGB_8888, true)
    val cv = android.graphics.Canvas(out)
    val k = base.width.toFloat() / r.imageW
    val halo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = 7f * base.width / 1000f; color = android.graphics.Color.argb(170, 255, 255, 255)
        strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
    }
    val pen = Paint(halo).apply { strokeWidth = 3.5f * base.width / 1000f }
    for (l in r.lines) {
        if (l.points.size < 2) continue
        val path = Path()
        path.moveTo(l.points[0].x * k, l.points[0].y * k)
        for (i in 1 until l.points.size) path.lineTo(l.points[i].x * k, l.points[i].y * k)
        cv.drawPath(path, halo)
        pen.color = l.name.argb.toInt()
        cv.drawPath(path, pen)
    }
    return out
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
