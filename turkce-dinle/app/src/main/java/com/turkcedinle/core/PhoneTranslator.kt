package com.turkcedinle.core

import java.util.concurrent.LinkedBlockingDeque
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread
import kotlin.math.abs

/** Sesi dinleyip kelimelere çevirir. Yalnızca tek iş parçacığından kullanılır. */
interface Ears : AutoCloseable {
    /**
     * 16 kHz, tek kanal ses ekler ve tanınan yeni kelimeleri verir. Tanıma adım adım
     * ilerler; adım henüz dolmadıysa null döner.
     */
    fun hear(samples: ShortArray): List<Token>?

    /** Baştan başlar. [atMs], sıradaki sesin zamanı; kelimelerin zamanı buna göre verilir. */
    fun restart(atMs: Long)
}

/** Çevirinin kendisi ve üzerinden geçtiği İngilizcesi. */
data class Translation(val english: String, val turkish: String)

/** Parçayı Türkçeye çevirir. */
interface Interpreter : AutoCloseable {
    /** Zaten Türkçeyse ya da çevrilecek bir şey yoksa null. */
    fun translate(text: String): Translation?
}

/** Türkçe metni seslendirir. */
interface Mouth : AutoCloseable {
    /** Sesi üretildikçe [sink]'e verir, bitince döner. Toplam süreyi (ms) döndürür. */
    fun say(text: String, sink: (ByteArray) -> Unit): Long
}

/** Türkçe sesi çalan taraf. */
interface Speaker {
    fun play(pcm: ByteArray)

    /** Sırada bekleyen Türkçe sesin doğal hızdaki süresi. */
    val queuedMs: Int
}

/**
 * Videonun sesini telefonun içinde Türkçeye çevirir: dinle, böl, çevir, söyle.
 *
 * İki iş parçacığı vardır. Biri sürekli dinler, öbürü hazır olan parçaları çevirip
 * seslendirir. Böylece bir parça söylenirken sonraki hazırlanır ve arada boşluk kalmaz.
 */
class PhoneTranslator(
    private val openEars: () -> Ears,
    private val openInterpreter: () -> Interpreter,
    private val openMouth: () -> Mouth,
    private val speaker: Speaker,
    private val pace: Pace,
    private val onStatus: (Status) -> Unit,
    private val onLine: (Line) -> Unit = {},
    private val clock: () -> Long = { System.nanoTime() / 1_000_000 },
) : AutoCloseable {

    sealed interface Status {
        /** Model belleğe alınıyor. */
        data object Preparing : Status

        /** Çalan ses bekleniyor. */
        data object Waiting : Status
        data object Live : Status

        /** Telefon yetişemedi, bir kısım atlandı. */
        data object TooSlow : Status
        data class Failed(val problem: Problem) : Status
    }

    /** Son söylenen cümle ve videonun kaç ms gerisinden başladığı. */
    data class Line(val original: String, val turkish: String, val lagMs: Long)

    private class Sound(val samples: ShortArray, val silent: Boolean, val atMs: Long)

    private val sounds = LinkedBlockingDeque<Sound>()
    private val phrases = LinkedBlockingDeque<Phrase>()

    private val threads = ArrayList<Thread>()

    @Volatile
    private var running = false
    private var status: Status? = null
    private var soundMs = 0L

    /** Videonun buraya kadarı dinlendi ve parçaları [phrases]'a kondu. */
    @Volatile
    private var heardMs = 0L

    fun start() {
        running = true
        threads += thread(name = "dinleyen", isDaemon = true) { guarded(::listen) }
        threads += thread(name = "konusan", isDaemon = true) { guarded(::speak) }
    }

    /** 100 ms'lik bir ses parçası ekler. [silent], parçada duyulur ses olmadığını söyler. */
    fun offer(samples: ShortArray, silent: Boolean) {
        if (!running) return
        // Parçalar kesintisizdir ama düzensiz aralıklarla gelir; zamanları sayılarak bulunur.
        val length = samples.size / SAMPLES_PER_MS
        val startedMs = clock() - length
        if (abs(startedMs - soundMs) > 1_000) soundMs = startedMs
        sounds += Sound(samples, silent, soundMs)
        soundMs += length
    }

    override fun close() {
        running = false
        threads.forEach(Thread::interrupt)
    }

    private fun listen() {
        publish(Status.Preparing)
        openEars().use { ears ->
            publish(Status.Waiting)
            while (sounds.size > PRE_ROLL) sounds.take() // Hazırlanırken geçen söz çoktan eskidi.
            val cutter = PhraseCutter()
            val recent = ArrayDeque<Sound>()
            var silentMs = Long.MAX_VALUE / 2
            var awake = false
            var tokens = 0
            var lastTokenMs = 0L
            var slowUntilMs = 0L
            while (running) {
                var sound = sounds.take()
                if (sounds.size > TOO_LATE) {
                    // Telefon yetişemiyor. Eskiyi atlayıp güncel sese geç, yoksa çeviri hep geride kalır.
                    while (sounds.size > PRE_ROLL) sound = sounds.take()
                    phrases += cutter.finish()
                    recent.clear()
                    awake = false
                    slowUntilMs = sound.atMs + SLOW_NOTICE_MS
                    publish(Status.TooSlow)
                }
                val previous = recent.lastOrNull()
                if (previous != null && abs(sound.atMs - previous.atMs - previous.ms()) > 100) {
                    // Arada ses kaybı olmuş. Kelimelerin zamanı kaymasın diye baştan başla.
                    phrases += cutter.finish()
                    recent.clear()
                    awake = false
                }
                recent.addLast(sound)
                while (recent.size > KEPT) recent.removeFirst()
                silentMs = if (sound.silent) silentMs + sound.ms() else 0

                if (silentMs >= SLEEP_AFTER_MS) {
                    if (awake) {
                        awake = false
                        phrases += cutter.finish()
                        publish(Status.Waiting)
                    }
                    continue // Çalan bir şey yokken işlemci ve pil harcanmaz.
                }
                val now = sound.atMs + sound.ms()
                cutter.listen(sound.samples, sound.atMs)
                val heard = if (awake) {
                    ears.hear(sound.samples)
                } else {
                    // İlk kelimenin başı kaybolmasın diye biraz öncesinden başla.
                    awake = true
                    tokens = 0
                    ears.replay(recent.takeLast(PRE_ROLL))
                }
                if (sound.atMs >= slowUntilMs) publish(Status.Live)
                if (heard == null) continue
                if (heard.isNotEmpty()) lastTokenMs = heard.last().atMs
                tokens += heard.size
                phrases += cutter.add(heard, now)

                // Tanıyıcının hafızası şişmesin diye uygun bir arada tazelenir.
                if (tokens > RENEW_TOKENS && cutter.isEmpty && now - lastTokenMs > RENEW_PAUSE_MS) {
                    tokens = 0
                    val since = lastTokenMs + PhraseCutter.RECOGNITION_DELAY_MS
                    ears.replay(recent.filter { it.atMs > since })?.let { phrases += cutter.add(it, now) }
                }
                heardMs = now
            }
        }
    }

    /** Baştan başlayıp [from]'u yeniden dinler. */
    private fun Ears.replay(from: List<Sound>): List<Token>? {
        val first = from.firstOrNull() ?: return null
        restart(first.atMs)
        return from.mapNotNull { hear(it.samples) }.takeIf { it.isNotEmpty() }?.flatten()
    }

    private fun speak() {
        openMouth().use { mouth ->
            openInterpreter().use { interpreter ->
                val joiner = MeaningJoiner(interpreter::translate)
                while (running) {
                    // Sırada zaten yeterince Türkçe varsa bekle; geride kalınırsa atlanabilsin.
                    while (speaker.queuedMs > MAX_QUEUED_MS) Thread.sleep(50)
                    // Saate değil, dinlenene bakılır: telefon geride kaldıysa sözün devamı daha yoldadır.
                    val heardUntilMs = heardMs
                    val piece = phrases.poll(100, TimeUnit.MILLISECONDS)
                    val ready = if (piece == null) {
                        joiner.giveUp(heardUntilMs)
                    } else if (piece.text.isNotEmpty() && clock() - piece.endMs > STALE_MS) {
                        joiner.clear()
                        null
                    } else {
                        // Arkada parça birikmişse ara çeviriyle vakit kaybedilmez.
                        joiner.add(piece, moreReady = phrases.peek()?.text?.isNotEmpty() == true)
                    }
                    val (phrase, turkish) = ready ?: continue
                    var lag = 0L
                    val duration = mouth.say(turkish) { pcm ->
                        if (lag == 0L) {
                            val queued = speaker.queuedMs
                            lag = clock() - phrase.startMs + (queued / pace.speedFor(queued)).toLong()
                        }
                        speaker.play(pcm)
                    }
                    if (duration <= 0) continue
                    pace.onPhrase(phrase.durationMs, duration)
                    onLine(Line(phrase.text, turkish, lag))
                }
            }
        }
    }

    private fun publish(next: Status) {
        synchronized(this) {
            if (!running || next == status) return
            status = next
        }
        onStatus(next)
    }

    private fun guarded(work: () -> Unit) {
        try {
            work()
        } catch (_: InterruptedException) {
            // close() çağrıldı.
        } catch (e: ProblemException) {
            publish(Status.Failed(e.problem))
        } catch (e: Exception) {
            if (!running) return
            e.printStackTrace()
            publish(Status.Failed(Problem.UNEXPECTED))
        }
    }

    private fun Sound.ms() = samples.size / SAMPLES_PER_MS

    private companion object {
        const val SAMPLES_PER_MS = 16L

        /** 100 ms'lik parça sayıları. */
        const val PRE_ROLL = 5
        const val KEPT = 40
        const val TOO_LATE = 60

        const val SLEEP_AFTER_MS = 2_500L
        const val SLOW_NOTICE_MS = 20_000L
        const val RENEW_TOKENS = 600
        const val RENEW_PAUSE_MS = 900L

        const val MAX_QUEUED_MS = 3_000
        const val STALE_MS = 12_000L
    }
}
