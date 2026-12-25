package com.turkcedinle

import com.turkcedinle.core.Dubbing
import com.turkcedinle.core.GoogleException
import com.turkcedinle.core.Line
import com.turkcedinle.core.Problem
import com.turkcedinle.core.Trouble
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DubbingTest {

    /** Her 5 saniyede bir söz olan video. Yazma ve okuma süreleri ayarlanabilir. */
    private class Rig(scope: TestScope, val length: Double = 1000.0, var writeMs: Long = 4_000, var readMs: Long = 1_500) :
        Dubbing.Writer, Dubbing.Reader, Dubbing.Listener {

        val parts = ArrayList<Dubbing.Part>()
        val requests get() = parts.map { it.from to it.to }
        val lines = LinkedHashMap<Int, Line>()
        val batches = ArrayList<List<Line>>()
        val spans = ArrayList<Pair<Double, Double>>()
        val troubles = ArrayList<Trouble?>()
        var writeFails = ArrayDeque<GoogleException>()
        var readFails = ArrayDeque<GoogleException>()
        /** Bu kadar söz yazıldıktan sonra bağlantı bir kez kopar. */
        var breakAfter = -1
        /** Bölüm bilerek atlanacaksa söz eksikliği hata sayılmaz. */
        var skips = false
        /** Google'ın bu andaki sözün çevrilmesine izin vermediği yer. */
        var forbidden = -1.0
        /** Verilirse bütün istekler bu sonuçla, söz yazmadan biter. */
        var reachedAlways: Double? = null
        /** Seslerin okumayı geri çevirdiği söz. */
        var unreadable = -1.0
        var speaker = { _: Double -> "m1" }
        val dubbing = Dubbing(scope.backgroundScope, this, this, this, dispatcher = StandardTestDispatcher(scope.testScheduler))

        override suspend fun write(part: Dubbing.Part, emit: suspend (Line) -> Unit): Double {
            parts += part
            val (from, to) = part.from to part.to
            delay(writeMs / 2)
            writeFails.removeFirstOrNull()?.let { throw it }
            reachedAlways?.let { return it }
            if (from >= length) throw GoogleException(Trouble(Problem.REJECTED))
            val starts = generateSequence(1.0) { it + 5 }.dropWhile { it < from }.takeWhile { it < minOf(to, length) }.toList()
            for (s in starts) {
                if (s == forbidden) throw GoogleException(Trouble(Problem.BLOCKED))
                if (breakAfter == 0) {
                    breakAfter = -1
                    throw GoogleException(Trouble(Problem.NETWORK))
                }
                breakAfter--
                delay(writeMs / 2 / starts.size)
                // Bölümün sonunda yarım kalan cümle yazılmaz.
                if (s + 4 > to && to < length) return s
                emit(Line(s, s + 4, speaker(s), "söz $s"))
            }
            return to
        }

        override suspend fun read(lines: List<Line>, give: (Line, ByteArray?) -> Unit) {
            batches += lines
            delay(readMs)
            readFails.removeFirstOrNull()?.let { throw it }
            if (lines.any { it.start == unreadable }) throw GoogleException(Trouble(Problem.BLOCKED))
            lines.forEach { give(it, ByteArray(48_000)) }
        }

        override fun onLine(id: Int, line: Line, pcm: ByteArray) {
            assertNull("aynı söz iki kez", lines.put(id, line))
        }

        override fun onReady(from: Double, to: Double) {
            // Hazır denen aralıktaki her sözün sesi verilmiş olmalı.
            val given = lines.values.map { it.start }.toSet()
            if (!skips) generateSequence(1.0) { it + 5 }.takeWhile { it < minOf(to, length) }.filter { it >= from }
                .forEach { assertTrue("$it hazır değil ama $from-$to hazır denildi", it in given) }
            spans += from to to
        }

        override fun onTrouble(trouble: Trouble?) {
            troubles += trouble
        }

        val readyTo get() = spans.lastOrNull()?.second ?: 0.0
    }

    @Test
    fun `ilk bölüm kısa istenir ve sözler daha yazı bitmeden okunur`() = runTest {
        val rig = Rig(this, writeMs = 20_000)
        rig.dubbing.start(0.0)
        advanceTimeBy(16_000)
        assertEquals(0.0 to 80.0, rig.requests.single())
        assertTrue(rig.lines.isNotEmpty())
        assertTrue("${rig.readyTo}", rig.readyTo >= 6)
    }

    @Test
    fun `hazırlık videonun önünde kalır, bölümler arasında söz atlanmaz`() = runTest {
        val rig = Rig(this)
        rig.dubbing.durationIs(rig.length)
        rig.dubbing.start(0.0)
        advanceTimeBy(15_000)
        assertTrue("başlarken ${rig.readyTo}", rig.readyTo > 20)
        var t = 0.0
        while (t < rig.length) {
            advanceTimeBy(500)
            t += 0.5
            rig.dubbing.at(t)
            runCurrent()
            assertTrue("$t anında hazır: ${rig.readyTo}", rig.readyTo > minOf(t + 20, rig.length - 0.6))
        }
        val starts = rig.lines.values.map { it.start }.sorted()
        assertEquals(generateSequence(1.0) { it + 5 }.takeWhile { it < rig.length }.toList(), starts)
        assertTrue("${rig.requests}", rig.requests.size <= 5)
        assertTrue("sonraki bölümlere öncesi de verilir", rig.parts.drop(1).all { it.before.isNotEmpty() })
        assertEquals("yalnız sonuncusunda video biter", rig.parts.map { it == rig.parts.last() }, rig.parts.map { it.last })
        assertEquals("ilki hemen gerekir", 0.0, rig.parts.first().ahead, 0.0)
        assertTrue("sonrakilere vakit vardır", rig.parts.drop(1).all { it.ahead > 30 })
    }

    @Test
    fun `atlayınca hazırlık yeni yere geçer, geri dönünce hazır olan yeniden istenmez`() = runTest {
        val rig = Rig(this)
        rig.dubbing.durationIs(rig.length)
        rig.dubbing.start(0.0)
        advanceTimeBy(30_000)
        rig.dubbing.at(600.0)
        advanceTimeBy(15_000)
        assertTrue(rig.requests.any { it.first == 600.0 })
        assertEquals(600.0, rig.spans.last().first, 0.01)
        assertTrue(rig.readyTo > 620)
        val before = rig.requests.size
        rig.dubbing.at(10.0)
        advanceTimeBy(1_000)
        assertEquals(10.0, rig.spans.last().first, 0.01)
        assertEquals(before, rig.requests.size)
    }

    @Test
    fun `yazma sürerken uzağa atlanırsa istek bırakılır`() = runTest {
        val rig = Rig(this, writeMs = 40_000)
        rig.dubbing.start(0.0)
        advanceTimeBy(1_000)
        rig.dubbing.at(500.0)
        advanceTimeBy(1_000)
        assertEquals(listOf(0.0, 500.0), rig.requests.map { it.first })
    }

    @Test
    fun `geçici sorunda yeniden denenir ve sorun geçince haber verilir`() = runTest {
        val rig = Rig(this)
        rig.writeFails += GoogleException(Trouble(Problem.QUOTA), 7_000)
        rig.readFails += GoogleException(Trouble(Problem.SERVER))
        rig.dubbing.start(0.0)
        advanceTimeBy(8_000)
        assertEquals(1, rig.requests.size)
        assertEquals(Problem.QUOTA, rig.troubles.single()?.problem)
        advanceTimeBy(15_000)
        assertNull(rig.troubles.last())
        assertTrue(rig.readyTo > 20)
        assertTrue(1.0 in rig.lines.values.map { it.start })
    }

    @Test
    fun `yazı yarıda kesilirse kaldığı yerden sürer, söz yinelenmez`() = runTest {
        val rig = Rig(this)
        rig.breakAfter = 4
        rig.dubbing.start(0.0)
        advanceTimeBy(30_000)
        assertEquals(listOf(0.0, 20.0), rig.requests.map { it.first }.take(2))
        val starts = rig.lines.values.map { it.start }.sorted()
        assertEquals(starts.distinct(), starts)
        assertEquals(listOf(1.0, 6.0, 11.0, 16.0, 21.0, 26.0), starts.take(6))
    }

    @Test
    fun `hiç ilerlemeyen bölüm atlanır`() = runTest {
        val rig = Rig(this)
        rig.reachedAlways = 0.0
        rig.skips = true
        rig.dubbing.durationIs(rig.length)
        rig.dubbing.start(0.0)
        advanceTimeBy(60_000)
        assertTrue("${rig.requests}", rig.requests.size > 1)
        assertTrue("${rig.requests}", rig.requests.zipWithNext().all { (a, b) -> b.first >= a.second })
    }

    @Test
    fun `çevrilmesine izin verilmeyen bölüm atlanır, sonrası çevrilir`() = runTest {
        val rig = Rig(this)
        repeat(2) { rig.writeFails += GoogleException(Trouble(Problem.BLOCKED)) }
        rig.skips = true
        rig.dubbing.durationIs(rig.length)
        rig.dubbing.start(0.0)
        advanceTimeBy(20_000)
        assertEquals(listOf(0.0 to 80.0, 0.0 to 60.0, 60.0 to 120.0), rig.requests.take(3))
        assertTrue(rig.troubles.any { it?.problem == Problem.BLOCKED })
        assertTrue(rig.readyTo > 60)
    }

    private fun TestScope.play(rig: Rig) {
        rig.dubbing.durationIs(rig.length)
        rig.dubbing.start(0.0)
        advanceTimeBy(15_000)
        for (t in 0..rig.length.toInt()) {
            advanceTimeBy(1_000)
            rig.dubbing.at(t.toDouble())
            runCurrent()
        }
    }

    @Test
    fun `uzun bölümün ortasındaki yasak yüzünden bütün bölüm yitirilmez`() = runTest {
        val rig = Rig(this)
        rig.forbidden = 201.0
        rig.skips = true
        play(rig)
        val all = generateSequence(1.0) { it + 5 }.takeWhile { it < rig.length }.toSet()
        val missing = (all - rig.lines.values.map { it.start }.toSet()).sorted()
        assertTrue("$missing", missing.first() == 201.0 && missing.last() < 261)
        assertTrue("${rig.requests}", rig.requests.size <= 9)
    }

    @Test
    fun `hiçbir yerine izin verilmeyen videoda istekler tüketilmez`() = runTest {
        val rig = Rig(this)
        repeat(50) { rig.writeFails += GoogleException(Trouble(Problem.BLOCKED)) }
        rig.skips = true
        play(rig)
        assertTrue("${rig.requests}", rig.requests.size <= 7)
        assertEquals(rig.length, rig.requests.maxOf { it.second }, 0.0)
    }

    @Test
    fun `videonun süresi bilinmeden ilk bölümden ötesi istenmez`() = runTest {
        val rig = Rig(this, length = 30.0)
        rig.dubbing.start(0.0)
        advanceTimeBy(30_000)
        assertTrue("${rig.readyTo}", rig.readyTo >= 30)
        rig.dubbing.at(0.0)
        rig.dubbing.durationIs(30.0)
        advanceTimeBy(30_000)
        assertEquals(listOf(0.0 to 80.0), rig.requests)
        assertTrue(rig.troubles.all { it == null })
    }

    @Test
    fun `süre öğrenilince hazırlık sürer`() = runTest {
        val rig = Rig(this)
        rig.dubbing.start(0.0)
        advanceTimeBy(30_000)
        assertEquals(1, rig.requests.size)
        rig.dubbing.durationIs(rig.length)
        advanceTimeBy(1_000)
        assertEquals("ikincisi uzun", 300.0, rig.requests[1].let { it.second - it.first }, 0.01)
    }

    @Test
    fun `sözler toplu okutulur, video yaklaştıkça azıyla yetinilir`() = runTest {
        val rig = Rig(this)
        play(rig)
        assertTrue("${rig.batches.map { it.first().start to it.last().end }}", rig.batches.size <= rig.length / 100 + 4)
        assertTrue("ilki hemen hazır olsun", rig.batches.first().let { it.last().end - it.first().start } <= 30)
        assertTrue(rig.batches.all { it.last().end - it.first().start <= 100 })
        assertEquals(rig.lines.size, rig.batches.sumOf { it.size })
    }

    @Test
    fun `kısa videonun bütün sözleri tek istekte okutulur`() = runTest {
        val rig = Rig(this, length = 55.0)
        rig.dubbing.durationIs(55.0)
        rig.dubbing.start(0.0)
        advanceTimeBy(20_000)
        assertEquals(1, rig.batches.size)
        assertEquals(55.0, rig.readyTo, 0.01)
    }

    @Test
    fun `yazı ağır ağır gelirse eldeki söz bekletilmez`() = runTest {
        val rig = Rig(this, writeMs = 100_000)
        rig.dubbing.start(0.0)
        advanceTimeBy(56_000)
        assertEquals(listOf("söz 1.0"), rig.batches.first().map { it.text })
        assertTrue("${rig.readyTo}", rig.readyTo >= 5)
    }

    @Test
    fun `aynı istekte ikiden çok kişi olmaz`() = runTest {
        val rig = Rig(this)
        rig.speaker = { listOf("m1", "f1", "m1", "f1", "m2")[(it / 5).toInt() % 5] }
        play(rig)
        assertTrue(rig.batches.all { batch -> batch.map { it.speaker }.distinct().size <= 2 })
        assertTrue("iki kişi birlikte okutulur", rig.batches.any { batch -> batch.size == 4 })
    }

    @Test
    fun `okuma sorunu geçince haber verilir, kalıcıysa okuma durur`() = runTest {
        val rig = Rig(this)
        rig.dubbing.durationIs(rig.length)
        rig.readFails += GoogleException(Trouble(Problem.QUOTA), 26_000)
        rig.dubbing.start(0.0)
        advanceTimeBy(60_000)
        assertNull(rig.troubles.last())
        assertTrue(1.0 in rig.lines.values.map { it.start })
        repeat(9) { rig.readFails += GoogleException(Trouble(Problem.QUOTA_TODAY)) }
        rig.dubbing.at(500.0)
        advanceTimeBy(60_000)
        assertEquals(Problem.QUOTA_TODAY, rig.troubles.last()?.problem)
        val before = rig.batches.size
        rig.dubbing.at(800.0)
        advanceTimeBy(60_000)
        assertEquals(before, rig.batches.size)
    }

    @Test
    fun `okunması geri çevrilen söz bulunup yalnız o atlanır`() = runTest {
        val rig = Rig(this, length = 400.0)
        rig.unreadable = 201.0
        rig.skips = true
        play(rig)
        val all = generateSequence(1.0) { it + 5 }.takeWhile { it < rig.length }.toList()
        assertEquals(all - 201.0, rig.lines.values.map { it.start }.sorted())
        assertTrue("${rig.batches.map { it.size }}", rig.batches.size <= 20)
        assertTrue(rig.troubles.all { it == null })
        assertEquals(rig.length, rig.readyTo, 0.01)
    }

    @Test
    fun `kalıcı sorunda durur`() = runTest {
        val rig = Rig(this)
        rig.writeFails += GoogleException(Trouble(Problem.KEY_INVALID))
        rig.dubbing.start(0.0)
        advanceTimeBy(120_000)
        assertEquals(1, rig.requests.size)
        assertEquals(Problem.KEY_INVALID, rig.troubles.last()?.problem)
    }

    @Test
    fun `videonun sonuna gelince yeni istek yapılmaz`() = runTest {
        val rig = Rig(this, length = 50.0)
        rig.dubbing.durationIs(50.0)
        rig.dubbing.start(0.0)
        advanceTimeBy(60_000)
        assertEquals(listOf(0.0 to 50.0), rig.requests)
        assertEquals(50.0, rig.readyTo, 0.01)
    }
}
