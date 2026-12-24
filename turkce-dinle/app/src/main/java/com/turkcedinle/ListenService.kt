package com.turkcedinle

import android.app.Activity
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
import com.turkcedinle.core.Pace
import com.turkcedinle.core.Pcm
import com.turkcedinle.core.PhoneTranslator
import com.turkcedinle.core.PhoneTranslator.Status
import com.turkcedinle.core.Problem
import com.turkcedinle.phone.OfflineInterpreter
import com.turkcedinle.phone.SherpaEars
import com.turkcedinle.phone.Models
import com.turkcedinle.phone.SystemMouth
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
    private var translator: PhoneTranslator? = null
    private var player: TurkishPlayer? = null

    private val projectionCallback = object : MediaProjection.Callback() {
        // Kullanıcı paylaşımı Android'in kendi düğmesinden durdurdu.
        override fun onStop() = shutDown(null)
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
                .map { it.warning()?.let(::getString) ?: it.copy(speaking = false).status(resources) }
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
            runningNotification(getString(R.string.status_preparing)),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION or ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
        )
        if (projection == null) begin(consent)
        return START_NOT_STICKY
    }

    private fun begin(consent: Intent) {
        val settings = Settings(this)
        val model = Models(this)
        if (!model.installed) {
            shutDown(Problem.MODEL_MISSING)
            return
        }
        val granted = getSystemService(MediaProjectionManager::class.java)
            .getMediaProjection(Activity.RESULT_OK, consent)
        if (granted == null) {
            shutDown(null)
            return
        }
        projection = granted
        granted.registerCallback(projectionCallback, main)

        val pace = Pace()
        val player = TurkishPlayer(
            ducker = Ducker(audio, enabled = { settings.duck }),
            pace = pace,
            onSpeaking = { speaking -> LiveState.flow.update { it.copy(speaking = speaking) } },
            onError = ::onAudioError,
        ).also { player = it }

        val translator = PhoneTranslator(
            openEars = { SherpaEars(model.folder, settings.threads) },
            openInterpreter = {
                OfflineInterpreter(model.packs, onPack = { pack -> LiveState.flow.update { it.copy(pack = pack) } })
            },
            openMouth = { SystemMouth(this) },
            speaker = player,
            pace = pace,
            onStatus = ::onStatus,
            onLine = { line -> LiveState.flow.update { it.copy(line = line) } },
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
                    main.post { if (projection === granted) shutDown(Problem.LONG_SILENCE) }
                }
                translator.offer(Pcm.shorts(pcm), silent)
                val othersPlaying = silent && !LiveState.flow.value.speaking && audio.isMusicActive
                val isBlocked = blocked.update(silent, othersPlaying)
                LiveState.flow.update { it.copy(level = Pcm.level(peak), blocked = isBlocked) }
            },
            onError = ::onAudioError,
        ).also { capture = it }

        LiveState.flow.value = LiveState(phase = Phase.PREPARING)
        player.start()
        translator.start()
        capture.start()
    }

    private fun onAudioError() {
        // Paylaşımı kullanıcı durdurduysa ses de kopar; onun haberi gelsin diye biraz beklenir.
        val failed = projection ?: return
        main.postDelayed({ if (projection === failed) shutDown(Problem.AUDIO) }, 500)
    }

    private fun onStatus(status: Status) {
        val phase = when (status) {
            Status.Preparing -> Phase.PREPARING
            Status.Waiting -> Phase.WAITING
            Status.Live -> Phase.LIVE
            Status.TooSlow -> Phase.TOO_SLOW
            is Status.Failed -> {
                main.post { shutDown(status.problem) }
                return
            }
        }
        LiveState.flow.update { if (it.running) it.copy(phase = phase) else it }
    }

    /** [problem] doluysa çeviri kendiliğinden durmuştur; kullanıcıya nedeni söylenir. */
    private fun shutDown(problem: Problem?) {
        release()
        stopForeground(STOP_FOREGROUND_REMOVE)
        if (problem == null) {
            LiveState.flow.value = LiveState()
        } else {
            LiveState.flow.value = LiveState(phase = Phase.FAILED, problem = problem)
            notifications.notify(FAILED_ID, failedNotification(problem))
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

    private fun runningNotification(text: String): Notification {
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
        notification(R.string.stopped_title, getString(problem.message())).setAutoCancel(true).build()

    private fun notification(title: Int, text: String): NotificationCompat.Builder {
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_tile)
            .setContentTitle(getString(title))
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(open)
            .setOnlyAlertOnce(true)
    }

    companion object {
        private const val CHANNEL = "canli-ceviri"
        private const val RUNNING_ID = 1
        private const val FAILED_ID = 2

        /** Açık unutulursa pil boşa harcanmasın. */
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
