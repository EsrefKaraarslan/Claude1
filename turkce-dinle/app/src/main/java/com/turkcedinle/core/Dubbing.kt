package com.turkcedinle.core

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Videoda söylenen bir sözün Türkçesi. Süreler videonun başından, saniyedir. */
data class Line(val start: Double, val end: Double, val speaker: String, val text: String)

/**
 * Videonun Türkçesini, oynayan yerin önünden giderek hazırlar: önce söylenenleri yazdırır,
 * sonra yazılanları okutur. Kullanıcı videoda atlarsa hazırlık da oraya geçer.
 *
 * Bütün durum tek sıradan işlenen eşyordamlarda değişir, bu yüzden kilit gerekmez.
 */
class Dubbing(
    scope: CoroutineScope,
    private val writer: Writer,
    private val reader: Reader,
    private val listener: Listener,
    private val limits: Limits = Limits(),
    dispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    interface Writer {
        /**
         * Videonun [from]–[to] arasında söylenenleri yazar, her sözü yazdıkça [emit] ile verir.
         * [before] az önceki sözlerdir. Yarım kalan son cümle yazılmaz; yazının ulaştığı an döner.
         */
        suspend fun write(from: Double, to: Double, before: List<Line>, emit: suspend (Line) -> Unit): Double
    }

    interface Reader {
        /** Sözü okur: 24 kHz, 16 bit, tek kanal ses. Okunamayacak bir sözse null. */
        suspend fun read(line: Line): ByteArray?
    }

    interface Listener {
        fun onLine(id: Int, line: Line, pcm: ByteArray)

        /** [from]–[to] arasındaki bütün sözler verildi. */
        fun onReady(from: Double, to: Double)

        /** null: sorun geçti. */
        fun onTrouble(trouble: Trouble?)
    }

    class Limits(
        /** Video hemen başlayabilsin diye ilk bölüm kısa tutulur. */
        val firstSection: Double = 60.0,
        /** Ücretsiz kullanımda günlük istek sayısı sınırlı olduğu için sonrakiler uzundur. */
        val section: Double = 300.0,
        /** Yazı ve ses, oynayan yerin en çok bu kadar önüne geçer. */
        val writeAhead: Double = 240.0,
        val readAhead: Double = 90.0,
        val readers: Int = 3,
        val firstRetryMs: Long = 1_000,
        val maxRetryMs: Long = 30_000,
    )

    private class Entry(val id: Int, val line: Line) {
        var reading = false
        var ready = false
    }

    /** Tek istekte yazdırılan bölüm. [to], yazının şimdiye kadar ulaştığı yer. */
    private class Section(val from: Double, val until: Double) {
        var to = from
        val entries = ArrayList<Entry>()
    }

    private val job = Job(scope.coroutineContext[Job])
    private val scope = CoroutineScope(scope.coroutineContext + dispatcher.limitedParallelism(1) + job)
    private val sections = ArrayList<Section>()
    private var position = 0.0
    private var duration = Double.MAX_VALUE
    private var lastId = 0
    private var reported: Pair<Double, Double>? = null
    private var writing: Section? = null
    private var writeJob: Job? = null
    private val moved = Channel<Unit>(Channel.CONFLATED)
    private val unread = Channel<Unit>(Channel.CONFLATED)

    fun start(at: Double) {
        scope.launch {
            position = at
            writeJob = launch { writeOn() }
            repeat(limits.readers) { launch { readOn() } }
        }
    }

    /** Hazırlığı bırakır; süren istekler kesilir. */
    fun stop() = job.cancel()

    fun durationIs(seconds: Double) = launch {
        duration = seconds
        report()
        moved.trySend(Unit)
    }

    /** Video şu anda [t]'de. Normal oynarken de, atlayınca da çağrılır. */
    fun at(t: Double) = launch {
        val jump = t < position - 1 || t > position + 5
        position = t
        val active = writing
        if (jump && active != null && t !in active.from - 1..active.until) {
            writeJob?.cancel()
            writeJob = scope.launch { writeOn() }
        }
        report()
        moved.trySend(Unit)
        unread.trySend(Unit)
    }

    private fun launch(block: () -> Unit) {
        scope.launch { block() }
    }

    // --- Yazma ---

    private suspend fun writeOn() {
        var failures = 0
        var blocks = 0
        var carefulUntil = 0.0
        while (true) {
            val from = unwrittenAfter(position)
            val ahead = from - position
            // Süre bilinmeden ileri gidilmez: videonun sonundan ötesi istenince Google hata veriyor.
            val blind = duration == Double.MAX_VALUE && ahead >= limits.firstSection / 2
            if (blind || ahead > limits.writeAhead || from >= duration - 0.5) {
                moved.receive()
                continue
            }
            val short = ahead < limits.firstSection / 2 || from < carefulUntil
            val size = if (short) limits.firstSection else limits.section
            val next = sections.filter { it.from > from }.minOfOrNull { it.from } ?: Double.MAX_VALUE
            val section = Section(from, minOf(from + size, next, duration))
            sections += section
            writing = section
            try {
                val reached = writer.write(section.from, section.until, linesBefore(from)) { add(section, it) }
                section.to = maxOf(section.to, minOf(reached, section.until))
                if (section.to < section.from + 1) section.to = section.until // Yoksa aynı yer sonsuza dek istenir.
                failures = 0
                blocks = 0
                listener.onTrouble(null)
            } catch (e: GoogleException) {
                val blocked = e.trouble.problem == Problem.BLOCKED
                if (blocked && ++blocks < GIVE_UP && !short) {
                    carefulUntil = section.until // Yalnız takıldığı yer atlansın diye kalanı kısa kısa istenir.
                    continue
                }
                listener.onTrouble(e.trouble)
                when {
                    e.trouble.problem.fatal -> return
                    blocked -> section.to = if (blocks < GIVE_UP) section.until else maxOf(section.until, carefulUntil)
                    else -> delay(e.retryAfterMs ?: backoff(failures++))
                }
            } finally {
                writing = null
                if (section.to <= section.from) sections -= section
            }
            report()
        }
    }

    private fun add(section: Section, line: Line) {
        // Model zamanları zaman zaman geriye sarabiliyor; sözler hep ileri gitsin.
        val start = maxOf(line.start, section.entries.lastOrNull()?.line?.start?.plus(0.1) ?: section.from)
        val placed = line.copy(start = start, end = maxOf(line.end, start + 0.3))
        section.entries += Entry(++lastId, placed)
        section.to = maxOf(section.to, placed.end)
        report()
        unread.trySend(Unit)
    }

    private fun unwrittenAfter(t: Double): Double {
        var at = t
        while (true) at = sections.firstOrNull { it.from <= at + 0.1 && at < it.to - 0.05 }?.to ?: return at
    }

    private fun linesBefore(t: Double): List<Line> =
        sections.flatMap { it.entries }.map { it.line }.filter { it.start < t }.sortedBy { it.start }.takeLast(CONTEXT)

    // --- Okuma ---

    private suspend fun readOn() {
        var failures = 0
        while (true) {
            val entry = nextUnread()
            if (entry == null) {
                unread.receive()
                continue
            }
            unread.trySend(Unit) // Sıradaki söz varsa öbür okuyucu da başlasın.
            entry.reading = true
            try {
                val pcm = reader.read(entry.line)
                entry.ready = true
                failures = 0
                if (pcm != null) listener.onLine(entry.id, entry.line, pcm)
                report()
            } catch (e: GoogleException) {
                listener.onTrouble(e.trouble)
                if (e.trouble.problem.fatal) return
                entry.reading = false
                delay(e.retryAfterMs ?: backoff(failures++))
            } catch (e: CancellationException) {
                entry.reading = false
                throw e
            }
        }
    }

    private fun nextUnread(): Entry? = sections.flatMap { it.entries }
        .filter { !it.ready && !it.reading && it.line.start > position - 1 && it.line.start < position + limits.readAhead }
        .minByOrNull { it.line.start }

    /** Oynayan yerden başlayarak kesintisiz hazır olan aralığı bildirir. */
    private fun report() {
        var to = position
        while (true) {
            val section = sections.firstOrNull { it.from <= to + 0.1 && to < it.to - 0.05 } ?: break
            val pending = section.entries.firstOrNull { !it.ready && it.line.start > position - 1 && it.line.start >= to - 1 }
            if (pending != null) {
                to = maxOf(to, pending.line.start)
                break
            }
            to = section.to
        }
        val ready = position to to
        val last = reported
        if (to > position && (last == null || to > last.second || position < last.first)) {
            reported = ready
            listener.onReady(position, to)
        }
    }

    private fun backoff(failures: Int) = (limits.firstRetryMs shl failures.coerceAtMost(10)).coerceAtMost(limits.maxRetryMs)

    private companion object {
        const val CONTEXT = 8

        /** Art arda bu kadar bölümü geri çevrilen videoda istekler boşa harcanmaz. */
        const val GIVE_UP = 3
    }
}
