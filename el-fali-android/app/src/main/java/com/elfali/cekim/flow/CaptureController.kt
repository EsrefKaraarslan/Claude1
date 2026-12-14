package com.elfali.cekim.flow

import android.os.SystemClock
import com.elfali.cekim.camera.CameraEngine
import com.elfali.cekim.camera.LiveFrame
import com.elfali.cekim.camera.MotionSensor
import com.elfali.cekim.camera.ShotAnalyzer
import com.elfali.cekim.quality.HandGeometry
import com.elfali.cekim.quality.HandPose
import com.elfali.cekim.quality.Issue
import com.elfali.cekim.quality.MotionTracker
import com.elfali.cekim.quality.P3
import com.elfali.cekim.quality.RoiStats
import com.elfali.cekim.quality.StepKind
import com.elfali.cekim.quality.StepRules
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

sealed interface Phase {
    data object Aiming : Phase
    data object Focusing : Phase
    data class Shooting(val index: Int, val count: Int) : Phase
    data class Recording(val progress: Float) : Phase
    data object Analyzing : Phase
    data class Failed(val message: String) : Phase
}

/**
 * Runs one step: watches the live frames, fires the shutter once the hand has been framed well and held
 * still, takes the burst, then measures each saved photo.
 */
class CaptureController(
    private val step: StepDef,
    private val dir: File,
    private val engine: CameraEngine,
    private val analyzer: ShotAnalyzer,
    private val motion: MotionSensor,
    private val scope: CoroutineScope,
    private val referenceLight: RoiStats?,
    private val onFinished: (StepCapture) -> Unit,
) {
    /** New shots go here first; they replace the step's accepted shots only when the user accepts them. */
    private val staging = stagingDir(dir)
    private val _phase = MutableStateFlow<Phase>(Phase.Aiming)
    val phase: StateFlow<Phase> = _phase
    private val _issues = MutableStateFlow<List<Issue>>(emptyList())
    val issues: StateFlow<List<Issue>> = _issues
    private val _readiness = MutableStateFlow(0f)
    val readiness: StateFlow<Float> = _readiness

    val autoShutter: Boolean = step.kind != StepKind.FLEX
    private val tracker = MotionTracker()
    private var goodSince = -1L
    private var watcher: Job? = null
    private var armedAt = Long.MAX_VALUE

    private class Pending(val file: File, val index: Int, val t: Long, val gyro: Float?, val pose: HandPose?, val roi: RoiStats?)

    fun start() {
        watcher?.cancel()
        // Give the user time to read the new instruction before the automatic shutter may fire.
        armedAt = SystemClock.uptimeMillis() + ARM_MS
        watcher = scope.launch { engine.frames.collect { onFrame(it) } }
    }

    fun stop() {
        watcher?.cancel()
    }

    private fun onFrame(f: LiveFrame?) {
        if (f == null) return
        val list = StepRules.evaluate(step.kind, step.hand, f.pose, f.roi, referenceLight)
        _issues.value = list
        tracker.add(f.pose, f.tMs)
        if (_phase.value != Phase.Aiming || !autoShutter) return
        val phoneStill = !motion.available || motion.current < PHONE_STILL_RAD_S
        val ok = f.tMs >= armedAt && f.pose != null && !StepRules.blocking(list) && tracker.isStable() && phoneStill
        if (!ok) {
            goodSince = -1
            _readiness.value = 0f
            return
        }
        if (goodSince < 0) goodSince = f.tMs
        val r = ((f.tMs - goodSince) / HOLD_MS.toFloat()).coerceIn(0f, 1f)
        _readiness.value = r
        if (r >= 1f) shoot(manual = false)
    }

    /** The on-screen button or a volume key. */
    fun shutter() {
        if (_phase.value is Phase.Failed) _phase.value = Phase.Aiming
        if (_phase.value != Phase.Aiming) return
        if (step.kind == StepKind.FLEX) recordFlex() else shoot(manual = true)
    }

    private fun clearOldFiles() {
        staging.mkdirs()
        staging.listFiles()?.forEach { it.delete() }
    }

    private suspend fun focusOnPalm(): Boolean {
        val c = engine.frames.value?.pose?.let { HandGeometry.palmCenter(it) } ?: P3(0.5f, 0.5f)
        val ok = engine.focusAt(c.x, c.y)
        delay(150)
        return ok
    }

    private suspend fun takeOne(index: Int, manual: Boolean): Pending {
        motion.resetPeak()
        val live = engine.frames.value
        val file = File(staging, "${step.id}_$index.jpg")
        val t = System.currentTimeMillis()
        engine.takePicture(file)
        return Pending(file, index, t, motion.peak(), live?.pose, live?.roi)
    }

    private suspend fun finish(pending: List<Pending>, atShutter: List<Issue>, focusOk: Boolean, manual: Boolean, flex: FlexResult?) {
        _phase.value = Phase.Analyzing
        val records = withContext(Dispatchers.Default) {
            pending.map { p ->
                val a = runCatching { analyzer.analyze(p.file) }.getOrNull()
                ShotRecord(p.file, p.index, p.t, manual, p.gyro, p.pose, p.roi, a)
            }
        }
        onFinished(StepCapture(step, records, atShutter, focusOk, !manual, flex))
    }

    private fun fail(e: Throwable) {
        engine.cancelFocus()
        _readiness.value = 0f
        goodSince = -1
        _phase.value = Phase.Failed("Çekim olmadı: ${e.message ?: e.javaClass.simpleName}. Tekrar deneyin.")
    }

    private fun shoot(manual: Boolean) {
        _phase.value = Phase.Focusing
        scope.launch {
            val atShutter = _issues.value
            try {
                clearOldFiles()
                val focusOk = focusOnPalm()
                val pending = (1..step.shots).map { i ->
                    _phase.value = Phase.Shooting(i, step.shots)
                    takeOne(i, manual)
                }
                engine.cancelFocus()
                finish(pending, atShutter, focusOk, manual, null)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                fail(e)
            }
        }
    }

    /** Four seconds of landmarks while the user bends the thumb back, with two photos on the way. */
    private fun recordFlex() {
        _phase.value = Phase.Focusing
        scope.launch {
            val atShutter = _issues.value
            try {
                clearOldFiles()
                val focusOk = focusOnPalm()
                val samples = mutableListOf<FlexSample>()
                val start = SystemClock.uptimeMillis()
                _phase.value = Phase.Recording(0f)
                val rec = launch {
                    engine.frames.collect { f ->
                        val p = f?.pose ?: return@collect
                        if (f.tMs < start) return@collect
                        if (HandGeometry.palmFacing(p, step.hand)) {
                            samples += FlexSample(f.tMs - start, HandGeometry.thumbTipBendDeg(p), HandGeometry.thumbIndexOpeningDeg(p), p)
                        }
                        _phase.value = Phase.Recording(((f.tMs - start) / FLEX_MS.toFloat()).coerceIn(0f, 1f))
                    }
                }
                val pending = mutableListOf<Pending>()
                val shotTimes = listOf(1500L, 3200L).take(step.shots)
                for ((i, at) in shotTimes.withIndex()) {
                    delay((at - (SystemClock.uptimeMillis() - start)).coerceAtLeast(0))
                    pending += takeOne(i + 1, manual = true)
                }
                delay((FLEX_MS - (SystemClock.uptimeMillis() - start)).coerceAtLeast(0))
                rec.cancel()
                engine.cancelFocus()
                finish(pending, atShutter, focusOk, manual = true, flex = FlexResult(samples.toList()))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                fail(e)
            }
        }
    }

    companion object {
        /** How long the hand must stay well framed and still before the automatic shutter fires. */
        const val HOLD_MS = 400L
        /** No automatic shot in the first moments of a step. */
        const val ARM_MS = 2500L
        /** Phone rotation (gyroscope) above this means the hand-held phone is still moving. */
        const val PHONE_STILL_RAD_S = 0.3f
        const val FLEX_MS = 4000L
    }
}

fun stagingDir(sessionDir: File) = File(sessionDir, ".yeni")
