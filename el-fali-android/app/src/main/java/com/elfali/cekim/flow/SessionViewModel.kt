package com.elfali.cekim.flow

import android.app.Application
import android.content.Intent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.elfali.cekim.ElCekimApp
import com.elfali.cekim.data.Metadata
import com.elfali.cekim.data.SessionStore
import com.elfali.cekim.data.SessionSummary
import com.elfali.cekim.quality.Hand
import com.elfali.cekim.quality.RoiStats
import com.elfali.cekim.quality.StepKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

enum class Screen { HOME, START, CAPTURE, REVIEW, DONE }

class SessionViewModel(app: Application) : AndroidViewModel(app) {
    val store = SessionStore(app)
    private val appVersion: String = runCatching {
        app.packageManager.getPackageInfo(app.packageName, 0).versionName
    }.getOrNull() ?: "?"

    var screen by mutableStateOf(Screen.HOME)
        private set
    var sessions by mutableStateOf<List<SessionSummary>>(emptyList())
        private set

    var sessionDir by mutableStateOf<File?>(null)
        private set
    private var createdAt = 0L
    private var answers: UserAnswers? = null
    var plan by mutableStateOf<List<StepDef>>(emptyList())
        private set
    val results = mutableStateMapOf<String, StepResult>()
    var stepIndex by mutableIntStateOf(0)
        private set
    var pending by mutableStateOf<StepCapture?>(null)
        private set
    private var cameraInfo: Map<String, Any?> = emptyMap()
    private var zoom = 1f

    /** Volume keys act as a shutter on the capture screen. */
    private val _shutter = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val shutter: SharedFlow<Unit> = _shutter

    var busy by mutableStateOf<String?>(null)
        private set
    var message by mutableStateOf<String?>(null)

    val currentStep: StepDef? get() = plan.getOrNull(stepIndex)

    /** Text of the last crash, if the app closed unexpectedly last time. */
    var lastCrash by mutableStateOf<String?>(null)
        private set

    init {
        refresh()
        lastCrash = runCatching { ElCekimApp.crashFile(app).takeIf { it.exists() }?.readText() }.getOrNull()
    }

    fun crashReportIntent(): Intent? {
        val text = lastCrash ?: return null
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "El Çekim hata kaydı")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        return Intent.createChooser(send, "Hata kaydını gönder")
    }

    fun clearCrash() {
        ElCekimApp.crashFile(getApplication()).delete()
        lastCrash = null
    }

    fun refresh() {
        viewModelScope.launch { sessions = withContext(Dispatchers.IO) { store.list() } }
    }

    fun volumeShutter(): Boolean {
        if (screen != Screen.CAPTURE) return false
        _shutter.tryEmit(Unit)
        return true
    }

    fun openStart() { screen = Screen.START }

    fun backToHome() {
        if (sessionDir != null) leaveSession() else screen = Screen.HOME
    }

    fun begin(a: UserAnswers) {
        sessionDir = store.newSessionDir()
        createdAt = System.currentTimeMillis()
        answers = a
        plan = Steps.forSession(a.dominant)
        results.clear()
        stepIndex = 0
        pending = null
        save(finished = false)
        screen = Screen.CAPTURE
    }

    fun onCaptured(c: StepCapture, camera: Map<String, Any?>, zoomRatio: Float) {
        cameraInfo = HashMap(camera)
        zoom = zoomRatio
        pending = c
        screen = Screen.REVIEW
    }

    fun accept() {
        val staged = pending ?: return
        val c = moveIntoSession(staged)
        results[c.step.id] = StepResult(c.step, StepStatus.DONE, c, System.currentTimeMillis())
        pending = null
        save(finished = false)
        next()
    }

    /** Replaces the step's earlier accepted photos with the new ones from the staging folder. */
    private fun moveIntoSession(c: StepCapture): StepCapture {
        val dir = sessionDir ?: return c
        deleteStepFiles(c.step)
        val shots = c.shots.map { s ->
            val target = File(dir, s.file.name)
            if (s.file.parentFile != dir && (s.file.renameTo(target) || runCatching { s.file.copyTo(target, true); s.file.delete() }.isSuccess)) {
                s.copy(file = target)
            } else s
        }
        return c.copy(shots = shots)
    }

    /** Stores line detection for the photo under review (ignored if the user has moved on). */
    fun setLines(file: File, r: com.elfali.cekim.lines.LineResult?) {
        val c = pending ?: return
        if (c.best?.file == file && r != null) pending = c.copy(lines = r)
    }

    fun retake() {
        pending = null
        screen = Screen.CAPTURE
    }

    fun skip() {
        val s = currentStep ?: return
        if (!s.optional) return
        deleteStepFiles(s)
        sessionDir?.let { stagingDir(it).deleteRecursively() }
        pending = null
        results[s.id] = StepResult(s, StepStatus.SKIPPED, null, System.currentTimeMillis())
        save(finished = false)
        next()
    }

    /** From the summary: shoot one step again. */
    fun redo(stepId: String) {
        val i = plan.indexOfFirst { it.id == stepId }
        if (i < 0) return
        stepIndex = i
        pending = null
        screen = Screen.CAPTURE
    }

    private fun next() {
        // After a redo from the summary, go back to the summary instead of walking the rest again.
        val nextOpen = plan.indices.firstOrNull { it > stepIndex && results[plan[it].id] == null }
            ?: plan.indices.firstOrNull { results[plan[it].id] == null }
        if (nextOpen == null) {
            stepIndex = plan.size
            save(finished = true)
            refresh()
            screen = Screen.DONE
        } else {
            stepIndex = nextOpen
            screen = Screen.CAPTURE
        }
    }

    /** Leaves the session: keeps accepted steps, drops anything not accepted, removes an empty session. */
    fun leaveSession() {
        val dir = sessionDir
        if (dir != null) {
            stagingDir(dir).deleteRecursively()
            val keep = results.values.flatMap { r -> r.capture?.shots?.map { it.file.name } ?: emptyList() }.toSet()
            dir.listFiles { f -> f.name.endsWith(".jpg") && f.name !in keep }?.forEach { it.delete() }
            if (results.values.none { it.status == StepStatus.DONE }) store.delete(dir) else save(finished = stepIndex >= plan.size)
        }
        sessionDir = null
        pending = null
        results.clear()
        plan = emptyList()
        refresh()
        screen = Screen.HOME
    }

    fun firstLight(hand: Hand): RoiStats? =
        results["${hand.fileTag}_${StepDef.kindTag(StepKind.PALM)}"]?.capture?.best?.analysis?.roi

    private fun deleteStepFiles(s: StepDef) {
        sessionDir?.listFiles { f -> f.name.startsWith("${s.id}_") && f.name.endsWith(".jpg") }?.forEach { it.delete() }
    }

    private fun save(finished: Boolean) {
        val dir = sessionDir ?: return
        val a = answers ?: return
        val json = Metadata.build(dir.name, createdAt, a, plan, results.toMap(), cameraInfo, zoom, finished, appVersion)
        store.writeMetadata(dir, json)
    }

    fun share(dir: File, light: Boolean, launch: (Intent) -> Unit) {
        viewModelScope.launch {
            busy = "Paket hazırlanıyor…"
            val intent = runCatching { withContext(Dispatchers.IO) { store.shareIntent(store.zip(dir, light)) } }
            busy = null
            intent.onSuccess(launch).onFailure { message = "Paket hazırlanamadı: ${it.message}" }
        }
    }

    fun saveToDownloads(dir: File, light: Boolean) {
        viewModelScope.launch {
            busy = "İndirilenler klasörüne kaydediliyor…"
            val ok = runCatching { withContext(Dispatchers.IO) { store.saveToDownloads(store.zip(dir, light)) } }.getOrDefault(false)
            busy = null
            message = if (ok) "Kaydedildi: İndirilenler › ElCekim" else "Kaydedilemedi."
        }
    }

    fun deleteSession(dir: File) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { store.delete(dir) }
            refresh()
        }
    }

    fun sizeText(dir: File, light: Boolean): String {
        val mb = store.sizeOf(store.filesFor(dir, light)) / 1_000_000.0
        return "%.0f MB".format(mb.coerceAtLeast(1.0))
    }
}
