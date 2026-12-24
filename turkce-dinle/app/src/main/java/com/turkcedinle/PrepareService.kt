package com.turkcedinle

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.turkcedinle.core.Downloader
import com.turkcedinle.core.Problem
import com.turkcedinle.marian.LanguagePack
import com.turkcedinle.phone.Models
import com.turkcedinle.phone.Models.Reason
import com.turkcedinle.phone.Models.Setup
import com.turkcedinle.phone.SystemMouth
import com.turkcedinle.phone.Tuner
import java.io.IOException
import kotlin.concurrent.thread

/** Bir kerelik kurulum: konuşma tanıma ve çeviri dosyalarını indirir, telefona göre ayarlar. */
class PrepareService : Service() {
    private var worker: Thread? = null

    @Volatile
    private var downloader: Downloader? = null

    @Volatile
    private var stopped = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, getString(R.string.prepare_channel), NotificationManager.IMPORTANCE_LOW),
        )
        ServiceCompat.startForeground(
            this, NOTIFICATION, notification(Setup.Downloading(0, 0, offline = false)),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
        )
        // Duraklatılıp hemen sürdürülürse öncekinin bitmesi beklenir; ikisi aynı dosyaya yazmasın.
        if (worker == null) worker = thread(name = "kurulum") { synchronized(LOCK) { prepare() } }
        return START_NOT_STICKY
    }

    private fun prepare() {
        if (stopped) return
        val model = Models(this)
        // Ekran kapanınca işlemci uyursa indirme durur.
        val awake = getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "$packageName:kurulum")
        awake.acquire(LONGEST_MS)
        try {
            // Türkçe ses eksikse ses motoru onu, dosyalar inerken indirmeye başlasın.
            thread(name = "ses", isDaemon = true) { SystemMouth.works(this, waitS = 0) }
            download(model)
            publish(Setup.Tuning)
            if (!model.packs.has(LanguagePack.ENGLISH_TO_TURKISH)) model.packs.install(LanguagePack.ENGLISH_TO_TURKISH)
            val result = Tuner.run(model.folder)
            Settings(this).apply { threads = result.threads; load = result.load }
            Log.i(TAG, "ayar: ${result.threads} çekirdek, yük ${result.load}")
            val voice = SystemMouth.works(this, waitS = VOICE_S)
            Log.i(TAG, if (voice) "Türkçe ses hazır" else "Türkçe ses yok")
            if (!voice) LiveState.flow.value = LiveState(phase = Phase.FAILED, problem = Problem.NO_TURKISH_VOICE)
            publish(Setup.Ready)
        } catch (_: InterruptedException) {
            // Kullanıcı duraklattı; inen kısım saklanır.
        } catch (e: NoSpace) {
            publish(Setup.Failed(Reason.NO_SPACE))
        } catch (e: IOException) {
            Log.w(TAG, "indirilemedi", e)
            publish(Setup.Failed(Reason.DOWNLOAD))
        } catch (e: RuntimeException) {
            Log.e(TAG, "ayarlanamadı", e)
            publish(Setup.Failed(Reason.BROKEN))
        } finally {
            if (awake.isHeld) awake.release()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    /** Önce konuşma tanıma, sonra çeviri dosyaları; ekran ikisini tek indirme olarak gösterir. */
    private fun download(model: Models) {
        val total = model.totalBytes
        var before = 0L
        val report = { it: Downloader.Progress -> publish(Setup.Downloading(before + it.done, total, it.offline)) }
        val downloaders = listOfNotNull(
            Downloader(BuildConfig.MODEL_BASE, model.parts, model.folder, report),
            LanguagePack.ENGLISH_TO_TURKISH.takeUnless(model.packs::has)?.let { model.packs.downloader(it, report) },
        )
        val done = downloaders.sumOf { it.done() }
        publish(Setup.Downloading(done, total, offline = false))
        model.folder.mkdirs()
        if (model.folder.usableSpace < total - done + SPARE_BYTES) throw NoSpace()
        try {
            for (next in downloaders) {
                downloader = next
                if (stopped) throw InterruptedException()
                next.run()
                before += next.done()
            }
        } catch (e: Downloader.Refused) {
            throw e
        } catch (e: IOException) {
            throw NoSpace()
        }
    }

    private class NoSpace : IOException()

    private fun publish(setup: Setup) {
        if (stopped) return
        Models.setup.value = setup
        if (setup is Setup.Downloading || setup is Setup.Tuning) {
            getSystemService(NotificationManager::class.java).notify(NOTIFICATION, notification(setup))
        }
    }

    // Android 15, veri indiren servisleri günde 6 saatle sınırlar.
    override fun onTimeout(startId: Int, fgsType: Int) = stopSelf()

    override fun onDestroy() {
        val unfinished = Models.setup.value.let { it is Setup.Downloading || it is Setup.Tuning }
        stopped = true
        downloader?.stop()
        if (unfinished) Models.setup.value = Setup.Needed
        super.onDestroy()
    }

    private fun notification(setup: Setup): Notification {
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        val builder = NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_tile)
            .setContentTitle(getString(R.string.prepare_channel))
            .setContentIntent(open)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
        if (setup is Setup.Downloading && setup.total > 0) {
            builder.setProgress(1_000, (setup.done * 1_000 / setup.total).toInt(), false)
                .setContentText(setup.text(resources))
        } else {
            builder.setProgress(0, 0, true).setContentText(getString(R.string.prepare_tuning))
        }
        return builder.build()
    }

    companion object {
        private const val TAG = "Kurulum"
        private const val CHANNEL = "kurulum"
        private const val NOTIFICATION = 3
        private const val LONGEST_MS = 3 * 60 * 60_000L

        /** Dosyalar indikten sonra Türkçe ses en çok bu kadar daha beklenir. */
        private const val VOICE_S = 40
        private val LOCK = Any()

        /** Telefonda bundan az boş yer kalmasın. */
        private const val SPARE_BYTES = 300_000_000L

        fun start(context: Context) =
            ContextCompat.startForegroundService(context, Intent(context, PrepareService::class.java))

        fun stop(context: Context) {
            context.stopService(Intent(context, PrepareService::class.java))
        }
    }
}
