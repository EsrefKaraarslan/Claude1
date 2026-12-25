package com.turkcedinle.core

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore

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
    /** Yazılması istenen bölüm. */
    class Part(
        val from: Double,
        val to: Double,
        /** Az önceki sözler. */
        val before: List<Line> = emptyList(),
        /** Bölümle birlikte video da bitiyor. */
        val last: Boolean = false,
        /** Videonun bu bölüme varmasına kaç saniye var? */
        val ahead: Double = 0.0,
    )

    interface Writer {
        /**
         * Bölümde söylenenleri yazar, her sözü yazdıkça [emit] ile verir. Yazının ulaştığı an döner;
         * bu, bölümün sonundan önce de olabilir. Yarım kalan son cümle yazılmaz.
         */
        suspend fun write(part: Part, emit: suspend (Line) -> Unit): Double
    }

    interface Reader {
        /**
         * Art arda gelen sözleri okur, her birini hazır oldukça [give] ile verir: 24 kHz, 16 bit,
         * tek kanal ses ya da okunamayan bir sözse null.
         */
        suspend fun read(lines: List<Line>, give: (Line, ByteArray?) -> Unit)
    }

    interface Listener {
        fun onLine(id: Int, line: Line, pcm: ByteArray)

        /** [from]–[to] arasındaki bütün sözler verildi. */
        fun onReady(from: Double, to: Double)

        /** null: sorun geçti. */
        fun onTrouble(trouble: Trouble?)
    }

    class Limits(
        /** Baştaki bölümü hızlı olan yazar; sonrakini yazacak iyi olana vakit bırakacak kadar uzundur. */
        val firstSection: Double = 80.0,
        /** Ücretsiz kullanımda günlük istek sayısı sınırlı olduğu için sonrakiler uzundur. */
        val section: Double = 300.0,
        /** Google'ın geri çevirdiği bölüm bu uzunlukta parçalarla yeniden istenir. */
        val carefulSection: Double = 60.0,
        /** Yazı ve ses, oynayan yerin en çok bu kadar önünden başlar. */
        val writeAhead: Double = 240.0,
        val readAhead: Double = 100.0,
        /** Tek istekte okutulan sözlerin toplam süresi. Üç dakikalık okumayı Google yarıda kesebiliyor. */
        val shortestBatch: Double = 30.0,
        val longestBatch: Double = 100.0,
        val readers: Int = 3,
        /** Tek istekte okutulabilecek kişi sayısı. */
        val speakers: Int = Speech.MAX_SPEAKERS,
        /** Bu süre içinde yeni söz yazılmazsa eldekiler okutulur. */
        val settleMs: Long = 700,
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
    private var readJob: Job? = null
    private var readFailures = 0

    /** Tek istekte okutulacak en çok söz. Geri çevrilen istek yarısıyla yinelenir. */
    private var mostLines = MANY
    private var writeTrouble: Trouble? = null
    private var readTrouble: Trouble? = null

    /** Yazar durdu; yeni sözler gelene kadar beklemeye değmez. */
    private var settled = true
    private var settling: Job? = null
    private val moved = Channel<Unit>(Channel.CONFLATED)
    private val unread = Channel<Unit>(Channel.CONFLATED)

    fun start(at: Double) {
        scope.launch {
            position = at
            writeJob = launch { writeOn() }
            readJob = launch { readOn() }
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

    /** Yazmadaki sorunun geçmesi okumadaki sorunun iletisini silmez. */
    private fun trouble(write: Trouble? = writeTrouble, read: Trouble? = readTrouble) {
        writeTrouble = write
        readTrouble = read
        listener.onTrouble(if (write?.problem?.fatal == true) write else read ?: write)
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
            val size = when {
                from < carefulUntil -> limits.carefulSection
                ahead < limits.firstSection / 2 -> limits.firstSection
                else -> limits.section
            }
            val next = sections.filter { it.from > from }.minOfOrNull { it.from } ?: Double.MAX_VALUE
            val section = Section(from, minOf(from + size, next, duration))
            sections += section
            writing = section
            try {
                val part = Part(from, section.until, linesBefore(from), section.until == duration, ahead)
                val reached = writer.write(part) { add(section, it) }
                section.to = maxOf(section.to, minOf(reached, section.until))
                if (section.to < section.from + 1) section.to = section.until // Yoksa aynı yer sonsuza dek istenir.
                failures = 0
                blocks = 0
                trouble(write = null)
            } catch (e: GoogleException) {
                val blocked = e.trouble.problem == Problem.BLOCKED
                if (blocked && ++blocks < GIVE_UP && size > limits.carefulSection) {
                    carefulUntil = section.until // Yalnız takıldığı yer atlansın diye kalanı kısa kısa istenir.
                    continue
                }
                trouble(write = e.trouble)
                when {
                    e.trouble.problem.fatal -> return
                    blocked -> section.to = if (blocks < GIVE_UP) section.until else maxOf(section.until, carefulUntil)
                    else -> delay(e.retryAfterMs ?: backoff(failures++))
                }
            } finally {
                writing = null
                if (section.to <= section.from) sections -= section
                settle()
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
        settled = false
        settling?.cancel()
        settling = scope.launch {
            delay(limits.settleMs)
            settle()
        }
        unread.trySend(Unit)
    }

    private fun settle() {
        settled = true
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
        val free = Semaphore(limits.readers)
        while (true) {
            free.acquire()
            var batch = nextBatch()
            while (batch == null) {
                unread.receive()
                batch = nextBatch()
            }
            batch.forEach { it.reading = true }
            scope.launch {
                read(batch)
                batch.forEach { it.reading = false }
                free.release()
                unread.trySend(Unit)
            }
        }
    }

    private suspend fun read(batch: List<Entry>) {
        try {
            reader.read(batch.map { it.line }) { line, pcm ->
                val entry = batch.first { it.line == line }
                entry.ready = true
                if (pcm != null) listener.onLine(entry.id, line, pcm)
                report()
            }
            batch.forEach { it.ready = true }
            report()
            readFailures = 0
            mostLines = (mostLines * 2).coerceAtMost(MANY)
            if (readTrouble != null) trouble(read = null)
        } catch (e: GoogleException) {
            if (e.trouble.problem == Problem.BLOCKED) {
                // Yarılana yarılana yalnız geri çevrilen söz kalır; o atlanır, video beklemez.
                val left = batch.filter { !it.ready }
                mostLines = (left.size / 2).coerceAtLeast(1)
                left.singleOrNull()?.ready = true
                report()
                return
            }
            trouble(read = e.trouble)
            if (e.trouble.problem.fatal) readJob?.cancel() else delay(e.retryAfterMs ?: backoff(readFailures++))
        }
    }

    /**
     * Tek istekte okutulacak sözler. Ücretsiz kullanımda okuma istekleri çok sınırlı olduğu için
     * sözler biriktirilir; video yaklaştıkça daha azıyla yetinilir.
     */
    private fun nextBatch(): List<Entry>? {
        val rest = sections.flatMap { it.entries }.filter { it.line.start > position - 1 }.sortedBy { it.line.start }
            .dropWhile { it.ready || it.reading }
        val first = rest.firstOrNull()?.line ?: return null
        val lead = first.start - position
        if (lead > limits.readAhead) return null
        val done = unwrittenAfter(first.start) >= duration - 0.5
        // En yavaş ses bile okuduğunun yarısı kadar sürede hazırlanıyor; bu uzunlukta video ona yetişemez.
        // Kısa videonun ya da videonun sonunun tamamı tek seferde okutulur.
        val short = duration - first.start <= limits.shortestBatch * 2
        val length = (lead * 1.7).coerceIn(limits.shortestBatch * if (short) 2 else 1, limits.longestBatch)
        val batch = ArrayList<Entry>()
        val speakers = HashSet<String>()
        for (entry in rest) {
            val line = entry.line
            val fits = !entry.ready && !entry.reading && (line.end - first.start <= length || batch.isEmpty())
            if (!fits || batch.size == mostLines) break
            if (speakers.size == limits.speakers && line.speaker !in speakers) break
            batch += entry
            speakers += line.speaker
        }
        val span = batch.last().line.end - first.start
        return batch.takeIf { done || batch.size < rest.size || settled && lead < 12 + span / 3 }
    }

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
        const val MANY = 100

        /** Art arda bu kadar bölümü geri çevrilen videoda istekler boşa harcanmaz. */
        const val GIVE_UP = 3
    }
}
