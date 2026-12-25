package com.turkcedinle

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import android.webkit.WebView
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import com.turkcedinle.core.Dubbing
import com.turkcedinle.core.Google
import com.turkcedinle.core.Line
import com.turkcedinle.core.LiveSpeech
import com.turkcedinle.core.Pcm
import com.turkcedinle.core.Report
import com.turkcedinle.core.Script
import com.turkcedinle.core.SpareReader
import com.turkcedinle.core.Speech
import com.turkcedinle.core.Trouble
import com.turkcedinle.core.VideoInfo
import com.turkcedinle.core.VideoLink
import com.turkcedinle.ui.AppTheme
import com.turkcedinle.ui.WatchScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import kotlin.math.roundToInt

/** İzleme ekranında görünenler. */
data class WatchState(
    val title: String = "",
    val tall: Boolean = false,
    /** Video, Türkçesinin hazırlanmasını bekliyor. */
    val waiting: Boolean = true,
    /** Beklenen hazırlığın tamamlanan bölümü, 0..1. */
    val prepared: Float = 0f,
    /** Video en az bir kez gerçekten oynadı. */
    val started: Boolean = false,
    val trouble: Trouble? = null,
    /** Google'ın sesleri o gün bitti, telefonun kendi sesi okuyor. */
    val phoneVoice: Boolean = false,
    /** Video hiç açılamıyorsa nedeni. */
    val refusal: Refusal? = null,
    /** Sorun raporu panoya kopyalandı. */
    val copied: Boolean = false,
)

/** [elsewhere]: video YouTube uygulamasında açılabilir. [again]: yeniden denemek işe yarayabilir. */
enum class Refusal(val text: Int, val elsewhere: Boolean = false, val again: Boolean = false) {
    NO_LINK(R.string.watch_no_link),
    GONE(R.string.watch_gone),
    EMBED(R.string.watch_embed, elsewhere = true, again = true),
    LIVE(R.string.watch_live, elsewhere = true),
    NETWORK(R.string.problem_network_check, again = true),
    PLAYER(R.string.watch_player, elsewhere = true, again = true),
    WEBVIEW(R.string.watch_webview, elsewhere = true),
}

/** Linki verilen videonun önce ilk saniyelerinin Türkçesini hazırlar, sonra videoyu Türkçe sesle oynatır. */
class WatchActivity : ComponentActivity(), Dubbing.Listener {

    private var state by mutableStateOf(WatchState())
    private var fullScreen by mutableStateOf<View?>(null)
    private var page: VideoPage? = null
    private var dubbing: Dubbing? = null
    private var phone: PhoneSpeech? = null
    private var opened = 0.0
    private var position = 0.0
    private var crashes = 0
    private lateinit var clips: File

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val settings = Settings(this)
        if (settings.apiKey.isEmpty()) {
            startActivity(Intent(this, MainActivity::class.java))
            finish()
            return
        }
        crashes = savedInstanceState?.getInt(CRASHES) ?: 0
        if (savedInstanceState == null) report = Report()
        clips = File(cacheDir, "ses").apply { deleteRecursively(); mkdirs() }
        val link = VideoLink.find(intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty())
        if (link == null) {
            state = state.copy(refusal = Refusal.NO_LINK)
        } else {
            val start = link.start.toDouble()
            open(link, savedInstanceState?.getDouble(POSITION, start) ?: start, settings)
        }

        setContent {
            AppTheme {
                val wide = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
                LaunchedEffect(wide, fullScreen) { hideBars(wide || fullScreen != null) }
                LaunchedEffect(fullScreen) { requestedOrientation = orientation() }
                BackHandler(fullScreen != null) { page?.leaveFullScreen() }
                WatchScreen(
                    state = state,
                    wide = wide,
                    video = page?.view,
                    fullScreen = fullScreen,
                    onOpenYoutube = { link?.let(::openInYoutube) },
                    onAgain = ::recreate,
                    onCopyReport = ::copyReport,
                    onClose = ::finish,
                )
            }
        }
    }

    private fun open(link: VideoLink, at: Double, settings: Settings) {
        opened = at
        position = at
        state = state.copy(tall = link.tall)
        val webView = WebView.getCurrentWebViewPackage()?.versionName
        report.note("Türkçe Dinle ${BuildConfig.VERSION_NAME}, Android ${Build.VERSION.RELEASE}, WebView $webView, video ${link.id}, baş $at")
        val google = Google(BuildConfig.HTTP_BASE, settings.apiKey)
        val voice = settings.voice
        val phone = PhoneSpeech(this, clips, report::note)
        this.phone = phone
        var about = ""
        val dubbing = Dubbing(
            scope = lifecycleScope,
            writer = Script(google, link.id, note = report::note) { about },
            reader = SpareReader(
                main = Speech(google, note = report::note) { voice.reader(it) },
                spare = LiveSpeech(BuildConfig.WS_BASE, settings.apiKey, note = report::note) { voice.reader(it) },
                last = phone,
                note = report::note,
                onLast = { runOnUiThread { state = state.copy(phoneVoice = true) } },
            ),
            listener = this,
        )
        this.dubbing = dubbing
        lifecycleScope.launch {
            about = withContext(Dispatchers.IO) { VideoInfo().about(link.id) }
            report.note("video: $about")
            dubbing.start(at)
        }
        page = VideoPage(this, ::clip, ::onPage) { fullScreen = it }.apply {
            val duck = if (settings.duck) QUIET else 100
            send("load", JSONObject().put("id", link.id).put("start", at).put("cushion", CUSHION).put("duck", duck))
        }
    }

    // --- Oynatıcıdan gelenler ---

    private fun onPage(name: String, value: Any?) {
        if (name != "time") report.note("oynatıcı: $name ${value ?: ""}")
        when (name) {
            "ready" -> {
                val video = value as JSONObject
                state = state.copy(title = video.optString("title"))
                if (video.optBoolean("live")) refuse(Refusal.LIVE)
            }

            "time" -> {
                val now = value as JSONObject
                position = now.getDouble("t")
                if (now.optInt("state") == PLAYING && !state.started) state = state.copy(started = true)
                now.optDouble("duration").takeIf { it > 0 }?.let { dubbing?.durationIs(it) }
                dubbing?.at(position)
                if (position > opened + 30) crashes = 0
            }

            "seek" -> dubbing?.at((value as Number).toDouble())
            "waiting" -> state = state.copy(waiting = value == true, prepared = 0f)
            "error" -> refuse(
                when (value) {
                    2, 100 -> Refusal.GONE
                    101, 150 -> Refusal.EMBED
                    "network" -> Refusal.NETWORK
                    else -> Refusal.PLAYER
                },
            )

            // Sayfayı Android bellek açmak için kapatmış ya da eski bir WebView kaldıramamış olabilir.
            "gone" -> if (++crashes > 1) refuse(Refusal.WEBVIEW) else recreate()
        }
    }

    private fun refuse(why: Refusal) {
        state = state.copy(refusal = why)
        page?.send("pause", null)
        dubbing?.stop()
    }

    private fun clip(id: Int): ByteArray? = File(clips, "$id.wav").takeIf { it.exists() }?.readBytes()

    // --- Hazırlıktan gelenler ---

    override fun onLine(id: Int, line: Line, pcm: ByteArray) {
        File(clips, "$id.wav").writeBytes(Pcm.wav(pcm, Speech.SAMPLE_RATE))
        val length = pcm.size / 2.0 / Speech.SAMPLE_RATE
        report.note("söz hazır: $id ${line.start}–${line.end} ses ${(length * 10).roundToInt() / 10.0}")
        val spoken = JSONObject().put("id", id).put("start", line.start).put("end", line.end).put("length", length)
        runOnUiThread { page?.send("line", spoken) }
    }

    override fun onReady(from: Double, to: Double) = runOnUiThread {
        page?.send("cover", JSONArray().put(from).put(to))
        state = state.copy(prepared = ((to - from) / CUSHION).toFloat().coerceIn(0f, 1f))
    }

    override fun onTrouble(trouble: Trouble?) = runOnUiThread { state = state.copy(trouble = trouble) }

    // --- Ekran ---

    private fun hideBars(hide: Boolean) {
        val bars = WindowCompat.getInsetsController(window, window.decorView)
        bars.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (hide) bars.hide(WindowInsetsCompat.Type.systemBars()) else bars.show(WindowInsetsCompat.Type.systemBars())
    }

    /** Tam ekran düğmesine basınca, telefonun dönme kilidi açık olsa bile ekran yan döner. */
    private fun orientation(): Int =
        if (fullScreen != null && !state.tall) ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        else ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED

    private fun copyReport() {
        getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("Türkçe Dinle", report.text()))
        state = state.copy(copied = true)
    }

    private fun openInYoutube(link: VideoLink) {
        val url = Uri.parse("https://www.youtube.com/watch?v=${link.id}&t=${position.roundToInt()}s")
        runCatching { startActivity(Intent(Intent.ACTION_VIEW, url)) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        position = 0.0
        crashes = 0
        setIntent(intent)
        recreate()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        if (position > 0) outState.putDouble(POSITION, position)
        outState.putInt(CRASHES, crashes)
    }

    override fun onStart() {
        super.onStart()
        page?.view?.onResume()
    }

    override fun onStop() {
        page?.send("pause", null)
        page?.view?.onPause()
        super.onStop()
    }

    override fun onDestroy() {
        page?.close()
        phone?.close()
        super.onDestroy()
    }

    companion object {
        /** Video, ilk bu kadar saniyenin Türkçesi hazır olunca başlar. */
        private const val CUSHION = 15
        private const val QUIET = 15

        /** YouTube oynatıcısının "oynuyor" durumu. */
        private const val PLAYING = 1
        private const val POSITION = "konum"
        private const val CRASHES = "cokme"

        /** Ekran yeniden kurulsa da sürer. */
        private var report = Report()

        fun intent(context: Context, link: String): Intent =
            Intent(context, WatchActivity::class.java).putExtra(Intent.EXTRA_TEXT, link)
    }
}
