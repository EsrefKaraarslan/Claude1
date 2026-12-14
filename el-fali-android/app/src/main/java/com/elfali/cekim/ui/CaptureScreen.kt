package com.elfali.cekim.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.elfali.cekim.camera.CameraEngine
import com.elfali.cekim.camera.LiveFrame
import com.elfali.cekim.camera.MotionSensor
import com.elfali.cekim.camera.ShotAnalyzer
import com.elfali.cekim.flow.CaptureController
import com.elfali.cekim.flow.Phase
import com.elfali.cekim.flow.SessionViewModel
import com.elfali.cekim.quality.Issue
import com.elfali.cekim.quality.LM
import com.elfali.cekim.quality.StepKind

@Composable
fun CaptureScreen(vm: SessionViewModel, engine: CameraEngine, analyzer: ShotAnalyzer, motion: MotionSensor) {
    val step = vm.currentStep ?: return
    val dir = vm.sessionDir ?: return
    val context = LocalContext.current
    var leaving by remember { mutableStateOf(false) }
    BackHandler { leaving = true }
    if (leaving) LeaveDialog(onLeave = { leaving = false; vm.leaveSession() }, onStay = { leaving = false })

    var granted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    var asked by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it; asked = true }
    LaunchedEffect(Unit) { if (!granted) launcher.launch(Manifest.permission.CAMERA) }
    if (!granted) {
        Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
            Text("Kamera izni gerekiyor", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))
            Text("Elinizi fotoğraflamak için kameraya erişmem gerekiyor. Fotoğraflar telefonda kalır.")
            Spacer(Modifier.height(16.dp))
            Button(onClick = { launcher.launch(Manifest.permission.CAMERA) }) { Text("İzin ver") }
            if (asked) {
                TextButton(onClick = {
                    context.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
                    )
                }) { Text("Ayarları aç") }
            }
            TextButton(onClick = { vm.leaveSession() }) { Text("Ana sayfaya dön") }
        }
        return
    }

    val owner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val controller = remember(step.id) {
        CaptureController(step, dir, engine, analyzer, motion, scope, vm.firstLight(step.hand)) { c ->
            vm.onCaptured(c, engine.info, engine.zoom.value)
        }
    }
    DisposableEffect(controller) {
        controller.start()
        motion.start()
        onDispose {
            controller.stop()
            motion.stop()
        }
    }
    DisposableEffect(Unit) { onDispose { engine.unbind() } }
    LaunchedEffect(controller) { vm.shutter.collect { controller.shutter() } }

    val frame by engine.frames.collectAsStateWithLifecycle()
    val phase by controller.phase.collectAsState()
    val issues by controller.issues.collectAsState()
    val ready by controller.readiness.collectAsState()
    val maxZoom by engine.maxZoom.collectAsState()
    val zoom by engine.zoom.collectAsState()
    val good = frame?.pose != null && issues.none { it.blocking }

    Column(Modifier.fillMaxSize().background(Color.Black)) {
        Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background).padding(horizontal = 16.dp, vertical = 10.dp)) {
            val done = vm.stepIndex + 1
            Text("Adım $done / ${vm.plan.size}" + if (step.optional) " · isteğe bağlı" else "", style = MaterialTheme.typography.labelMedium, color = KahveAcik)
            Text(step.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Kahve)
            Text(step.instruction, style = MaterialTheme.typography.bodySmall)
        }

        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(Modifier.aspectRatio(3f / 4f, matchHeightConstraintsFirst = true)) {
                AndroidView(
                    factory = { ctx ->
                        PreviewView(ctx).apply {
                            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                            scaleType = PreviewView.ScaleType.FILL_CENTER
                            engine.bind(owner, this) { vm.message = it }
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )
                HandOverlay(frame, good, Modifier.fillMaxSize())
                PhaseBanner(phase, Modifier.align(Alignment.Center))
                if (phase == Phase.Aiming && controller.autoShutter && ready > 0f) {
                    LinearProgressIndicator(
                        progress = { ready },
                        color = Yesil,
                        modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(6.dp),
                    )
                }
            }
        }

        Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background).padding(horizontal = 16.dp, vertical = 10.dp)) {
            StatusLine(frame, issues, phase, controller.autoShutter)
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (maxZoom >= 2f) {
                    FilterChip(selected = zoom < 1.5f, onClick = { engine.setZoom(1f) }, label = { Text("1×") })
                    FilterChip(selected = zoom >= 1.5f, onClick = { engine.setZoom(2f) }, label = { Text("2×") })
                }
                Spacer(Modifier.weight(1f))
                if (step.optional) OutlinedButton(onClick = vm::skip, enabled = phase == Phase.Aiming || phase is Phase.Failed) { Text("Atla") }
                Button(onClick = controller::shutter, enabled = phase == Phase.Aiming || phase is Phase.Failed) {
                    Text(if (step.kind == StepKind.FLEX) "Başla" else "Elle çek")
                }
            }
        }
    }
}

@Composable
fun LeaveDialog(onLeave: () -> Unit, onStay: () -> Unit) {
    AlertDialog(
        onDismissRequest = onStay,
        title = { Text("Çekimden çıkılsın mı?") },
        text = { Text("Onayladığınız adımlar kaydedildi; ana sayfadan gönderebilirsiniz. Yarım kalan adım silinir.") },
        confirmButton = { TextButton(onClick = onLeave) { Text("Çık") } },
        dismissButton = { TextButton(onClick = onStay) { Text("Devam et") } },
    )
}

@Composable
private fun StatusLine(frame: LiveFrame?, issues: List<Issue>, phase: Phase, auto: Boolean) {
    val (text, color) = when {
        phase is Phase.Failed -> phase.message to Kirmizi
        phase != Phase.Aiming -> "Kıpırdamayın…" to Kahve
        frame == null -> "Kamera açılıyor…" to Kahve
        !frame.trackerAvailable -> "El tespiti çalışmıyor. Eli kadraja alıp \"Elle çek\"e basın." to Amber
        issues.isNotEmpty() && issues.first().blocking -> issues.first().message to Amber
        !auto -> "Hazır. \"Başla\"ya basın." to Yesil
        issues.isNotEmpty() -> "${issues.first().message} Yine de birazdan çekilecek." to Yesil
        else -> "Güzel. Kıpırdamadan tutun, fotoğraf kendiliğinden çekilecek." to Yesil
    }
    Text(text, color = color, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
}

@Composable
private fun PhaseBanner(phase: Phase, modifier: Modifier) {
    val text = when (phase) {
        Phase.Aiming -> return
        Phase.Focusing -> "Odaklanıyor…"
        is Phase.Shooting -> "Çekiliyor ${phase.index}/${phase.count}\nkıpırdamayın"
        is Phase.Recording -> "Başparmağınızı geriye esnetin\n${(4 - phase.progress * 4).toInt().coerceAtLeast(0) + 1} sn"
        Phase.Analyzing -> "Fotoğraflar ölçülüyor…"
        is Phase.Failed -> return
    }
    Box(modifier.background(Color(0xAA000000), RoundedCornerShape(12.dp)).padding(horizontal = 18.dp, vertical = 12.dp)) {
        Text(text, color = Color.White, textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium)
    }
}

/** Draws the detected hand on the preview; the preview box and the analysis frame are both 3:4. */
@Composable
private fun HandOverlay(frame: LiveFrame?, good: Boolean, modifier: Modifier) {
    Canvas(modifier) {
        val pose = frame?.pose
        if (pose == null) {
            val inset = size.width * 0.12f
            drawRoundRect(
                color = Color.White.copy(alpha = 0.6f),
                topLeft = Offset(inset, inset),
                size = Size(size.width - 2 * inset, size.height - 2 * inset),
                cornerRadius = CornerRadius(40f, 40f),
                style = Stroke(width = 4f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(30f, 20f))),
            )
            return@Canvas
        }
        val c = if (good) Yesil else Amber
        fun pt(i: Int) = Offset(pose.image[i].x * size.width, pose.image[i].y * size.height)
        for ((a, b) in LM.CONNECTIONS) drawLine(c, pt(a), pt(b), strokeWidth = 5f)
        for (i in 0..20) drawCircle(Color.White, radius = 7f, center = pt(i))
    }
}
