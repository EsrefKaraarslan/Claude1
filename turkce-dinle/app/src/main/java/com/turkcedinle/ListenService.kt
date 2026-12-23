package com.turkcedinle

import android.app.Activity
import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioManager
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import com.turkcedinle.core.Pcm
import com.turkcedinle.core.Problem
import com.turkcedinle.core.Translator
import com.turkcedinle.core.Trouble
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Siz YouTube'dayken arka planda çalışır: sesi alır, çevirtir, Türkçesini çalar. */
class ListenService : Service() {
    private val main = Handler(Looper.getMainLooper())
    private val scope = MainScope()
    private lateinit var audio: AudioManager
    private lateinit var notifications: NotificationManager

    private var projection: MediaProjection? = null
    private var capture: PlaybackCapture? = null
    private var translator: Translator? = null
    private var player: TurkishPlayer? = null

    private val projectionCallback = object : MediaProjection.Callback() {
        // Yeni Android sürümleri ekran kilitlenince paylaşımı keser; kullanıcı nedenini bilsin.
        // Kilitli değilse kendisi durum çubuğundan durdurmuştur.
        override fun onStop() {
            val locked = getSystemService(KeyguardManager::class.java).isKeyguardLocked
            shutDown(if (locked) Trouble(Problem.SCREEN_LOCKED) else null)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        audio = getSystemService(AudioManager::class.java)
        notifications = getSystemService(NotificationManager::class.java)
        notifications.createNotificationChannel(
            NotificationChannel(CHANNEL, getString(R.string.channel_name), NotificationManager.IMPORTANCE_LOW),
        )
        // Siz YouTube'dayken bir sorun çıkarsa bildirim perdesinde görünsün.
        scope.launch {
            LiveState.flow
                .map { it.warning() ?: it.copy(speaking = false).status() }
                .distinctUntilChanged()
                .collect { if (projection != null) notifications.notify(RUNNING_ID, runningNotification(it)) }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val consent = intent?.let { IntentCompat.getParcelableExtra(it, EXTRA_CONSENT, Intent::class.java) }
        if (intent?.action != ACTION_START || consent == null) {
            shutDown(null)
            return START_NOT_STICKY
        }
        notifications.cancel(FAILED_ID)
        startForeground(
            RUNNING_ID,
            runningNotification(R.string.status_waiting),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION or ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
        )
        if (projection == null) begin(consent)
        return START_NOT_STICKY
    }

    private fun begin(consent: Intent) {
        val settings = Settings(this)
        val granted = getSystemService(MediaProjectionManager::class.java)
            .getMediaProjection(Activity.RESULT_OK, consent)
        if (granted == null) {
            shutDown(null)
            return
        }
        projection = granted
        granted.registerCallback(projectionCallback, main)

        val player = TurkishPlayer(
            ducker = Ducker(audio, enabled = { settings.duck }),
            onSpeaking = { speaking -> LiveState.flow.update { it.copy(speaking = speaking) } },
            onError = ::onAudioError,
        ).also { player = it }

        val translator = Translator(
            wsBase = BuildConfig.WS_BASE,
            apiKey = settings.apiKey,
            voice = settings.voice.id,
            onAudio = player::play,
            onStatus = ::onStatus,
        ).also { translator = it }

        val blocked = BlockedDetector()
        var lastSound = SystemClock.elapsedRealtime()
        val capture = PlaybackCapture(
            projection = granted,
            onChunk = { pcm, peak ->
                val silent = peak < Pcm.SILENCE_PEAK
                val now = SystemClock.elapsedRealtime()
                if (!silent) lastSound = now
                if (now - lastSound > FORGOTTEN_MS) {
                    main.post { if (projection === granted) shutDown(Trouble(Problem.LONG_SILENCE)) }
                }
                translator.offer(pcm, silent)
                val othersPlaying = silent && !LiveState.flow.value.speaking && audio.isMusicActive
                val isBlocked = blocked.update(silent, othersPlaying)
                LiveState.flow.update { it.copy(level = Pcm.level(peak), blocked = isBlocked) }
            },
            onError = ::onAudioError,
        ).also { capture = it }

        LiveState.flow.value = LiveState(phase = Phase.WAITING)
        player.start()
        capture.start()
    }

    private fun onAudioError() {
        // Paylaşımı kullanıcı durdurduysa ses de kopar; onun haberi gelsin diye biraz beklenir.
        val failed = projection ?: return
        main.postDelayed({ if (projection === failed) shutDown(Trouble(Problem.REJECTED)) }, 500)
    }

    private fun onStatus(status: Translator.Status) {
        if (status is Translator.Status.Failed) {
            main.post { shutDown(status.trouble) }
            return
        }
        LiveState.flow.update {
            if (!it.running) return@update it
            when (status) {
                Translator.Status.Waiting -> it.copy(phase = Phase.WAITING, trouble = null)
                Translator.Status.Connecting -> it.copy(phase = Phase.CONNECTING, trouble = null)
                Translator.Status.Live -> it.copy(phase = Phase.LIVE, trouble = null)
                is Translator.Status.Retrying -> it.copy(phase = Phase.RETRYING, trouble = status.trouble)
                is Translator.Status.Failed -> it
            }
        }
    }

    /** [trouble] doluysa çeviri kendiliğinden durmuştur; kullanıcıya nedeni söylenir. */
    private fun shutDown(trouble: Trouble?) {
        release()
        stopForeground(STOP_FOREGROUND_REMOVE)
        if (trouble == null) {
            LiveState.flow.value = LiveState()
        } else {
            LiveState.flow.value = LiveState(phase = Phase.FAILED, trouble = trouble)
            notifications.notify(FAILED_ID, failedNotification(trouble.problem))
            Toast.makeText(this, R.string.stopped_title, Toast.LENGTH_LONG).show()
        }
        stopSelf()
    }

    private fun release() {
        capture?.stop()
        translator?.close()
        player?.stop()
        projection?.let {
            it.unregisterCallback(projectionCallback)
            it.stop()
        }
        capture = null
        translator = null
        player = null
        projection = null
    }

    override fun onDestroy() {
        scope.cancel()
        release()
        if (LiveState.flow.value.running) LiveState.flow.value = LiveState()
        super.onDestroy()
    }

    private fun runningNotification(text: Int): Notification {
        val stop = PendingIntent.getService(
            this, 1, Intent(this, ListenService::class.java).setAction(ACTION_STOP), PendingIntent.FLAG_IMMUTABLE,
        )
        return notification(R.string.running_title, text)
            .addAction(0, getString(R.string.stop), stop)
            .setOngoing(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    private fun failedNotification(problem: Problem): Notification =
        notification(R.string.stopped_title, problem.message()).setAutoCancel(true).build()

    private fun notification(title: Int, text: Int): NotificationCompat.Builder {
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_tile)
            .setContentTitle(getString(title))
            .setContentText(getString(text))
            .setStyle(NotificationCompat.BigTextStyle().bigText(getString(text)))
            .setContentIntent(open)
            .setOnlyAlertOnce(true)
    }

    companion object {
        private const val CHANNEL = "canli-ceviri"
        private const val RUNNING_ID = 1
        private const val FAILED_ID = 2

        /** Açık unutulursa sonradan çalan sesler Google'a gitmesin, pil de boşa harcanmasın. */
        private const val FORGOTTEN_MS = 10 * 60_000L
        private const val ACTION_START = "com.turkcedinle.START"
        private const val ACTION_STOP = "com.turkcedinle.STOP"
        private const val EXTRA_CONSENT = "consent"

        fun start(context: Context, consent: Intent) {
            val intent = Intent(context, ListenService::class.java)
                .setAction(ACTION_START)
                .putExtra(EXTRA_CONSENT, consent)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, ListenService::class.java))
        }
    }
}
