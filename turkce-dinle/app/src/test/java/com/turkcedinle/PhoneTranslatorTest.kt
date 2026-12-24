package com.turkcedinle

import com.turkcedinle.core.Ears
import com.turkcedinle.core.Interpreter
import com.turkcedinle.core.Mouth
import com.turkcedinle.core.Pace
import com.turkcedinle.core.PhoneTranslator
import com.turkcedinle.core.PhoneTranslator.Line
import com.turkcedinle.core.PhoneTranslator.Status
import com.turkcedinle.core.Problem
import com.turkcedinle.core.ProblemException
import com.turkcedinle.core.Speaker
import com.turkcedinle.core.Token
import com.turkcedinle.core.Translation
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicLong

class PhoneTranslatorTest {
    private val now = AtomicLong(100_000)
    private val statuses = CopyOnWriteArrayList<Status>()
    private val lines = CopyOnWriteArrayList<Line>()
    private val restarts = CopyOnWriteArrayList<Long>()
    private var translator: PhoneTranslator? = null

    /** Ses yerine metin taşır: her 100 ms'lik parçanın ilk örneği, o an söylenen kelimenin sırasıdır. */
    private inner class FakeEars(private val words: List<String>, private val slowMs: Long = 0) : Ears {
        private var atMs = 0L

        override fun hear(samples: ShortArray): List<Token> {
            if (slowMs > 0) Thread.sleep(slowMs)
            val startedMs = atMs
            atMs += samples.size / 16
            val index = samples.first().toInt()
            return if (index > 0) listOf(Token(" ${words[index - 1]}", startedMs)) else emptyList()
        }

        override fun restart(atMs: Long) {
            restarts += atMs
            this.atMs = atMs
        }

        override fun close() = Unit
    }

    private class FakeInterpreter(private val answer: (String) -> String?) : Interpreter {
        override fun translate(text: String) = answer(text)?.let { Translation(text, it) }
        override fun close() = Unit
    }

    private class FakeMouth : Mouth {
        override fun say(text: String, sink: (ByteArray) -> Unit): Long {
            sink(ByteArray(48))
            return 1_000
        }

        override fun close() = Unit
    }

    private class FakeSpeaker(@Volatile override var queuedMs: Int = 0) : Speaker {
        override fun play(pcm: ByteArray) = Unit
    }

    private fun start(
        ears: () -> Ears,
        speaker: Speaker = FakeSpeaker(),
        interpreter: () -> Interpreter = { FakeInterpreter { "tr:$it" } },
    ) = PhoneTranslator(
        openEars = ears,
        openInterpreter = interpreter,
        openMouth = { FakeMouth() },
        speaker = speaker,
        pace = Pace(),
        onStatus = { statuses += it },
        onLine = { lines += it },
        clock = now::get,
    ).also {
        translator = it
        it.start()
        waitFor { Status.Waiting in statuses || statuses.any { s -> s is Status.Failed } }
    }

    /** [word] 0 ise konuşma yok. */
    private fun PhoneTranslator.say(word: Int, silent: Boolean = false) {
        now.addAndGet(100)
        offer(ShortArray(1_600).also { it[0] = word.toShort() }, silent)
        Thread.sleep(2) // Dinleyen taraf yetişsin.
    }

    private fun waitFor(condition: () -> Boolean) {
        val until = System.nanoTime() + 5_000_000_000
        while (!condition() && System.nanoTime() < until) Thread.sleep(5)
        assertTrue("beklenen olmadı: $statuses $lines", condition())
    }

    @After
    fun close() {
        translator?.close()
    }

    @Test
    fun `cümle biter bitmez çevrilip söylenir`() {
        val words = "This is a test. And this".split(" ")
        val translator = start({ FakeEars(words) })
        words.indices.forEach { i ->
            translator.say(i + 1)
            translator.say(0)
        }
        waitFor { lines.isNotEmpty() }
        assertEquals("This is a test.", lines.single().original)
        assertEquals("tr:This is a test.", lines.single().turkish)
        assertTrue("gecikme ${lines.single().lagMs}", lines.single().lagMs in 600..1_500)
        assertEquals(listOf(Status.Preparing, Status.Waiting, Status.Live), statuses)
    }

    @Test
    fun `ses kesilince yarım kalan söz de söylenir ve dinleme durur`() {
        val translator = start({ FakeEars(listOf("Good", "night")) })
        translator.say(1)
        translator.say(2)
        repeat(26) { translator.say(0, silent = true) }
        waitFor { lines.isNotEmpty() && statuses.last() == Status.Waiting }
        assertEquals("Good night", lines.single().original)

        // Ses yeniden başlayınca tanıma, sesin biraz öncesinden baştan başlar.
        val resumedMs = now.get()
        translator.say(1)
        waitFor { restarts.size == 2 }
        assertEquals(resumedMs - 400, restarts.last())
    }

    @Test
    fun `Türkçesi yarım kalan parça söylenmez, devamıyla birlikte yeniden çevrilir`() {
        // Türkçede yüklem sonda olduğu için ilk parçanın çevirisi tek başına anlamsız.
        val turkish = mapOf(
            "the way to do that" to "bunu yapmanın yolu",
            "the way to do that is to maximize freedom" to "bunu yapmanın yolu özgürlüğü artırmaktır",
        )
        val words = "the way to do that is to maximize freedom".split(" ")
        val asked = CopyOnWriteArrayList<String>()
        val translator = start(
            { FakeEars(words) },
            interpreter = { FakeInterpreter { text -> asked += text; turkish[text] ?: "beklenmeyen: $text" } },
        )
        for (i in words.indices) {
            if (i == 5) repeat(10) { translator.say(0) } // "that" ile "is" arasında soluklanıyor.
            translator.say(i + 1)
            repeat(2) { translator.say(0) }
        }
        repeat(12) { translator.say(0) }
        waitFor { lines.isNotEmpty() }
        assertEquals(turkish.keys.toList(), asked)
        assertEquals("bunu yapmanın yolu özgürlüğü artırmaktır", lines.single().turkish)
    }

    @Test
    fun `yarım kalan parçanın devamı gelmezse fazla beklemeden söylenir`() {
        val words = "the way to do that".split(" ")
        val translator = start({ FakeEars(words) }, interpreter = { FakeInterpreter { "bunu yapmanın yolu" } })
        words.indices.forEach { i -> translator.say(i + 1); repeat(2) { translator.say(0) } }
        repeat(15) { translator.say(0) }
        Thread.sleep(50)
        assertEquals("devamı bekleniyor", emptyList<Line>(), lines)
        repeat(6) { translator.say(0) }
        waitFor { lines.isNotEmpty() }
        assertEquals("the way to do that", lines.single().original)
    }

    @Test
    fun `telefon geride kaldıysa yarım parça, devamı yoldayken söylenmez`() {
        val turkish = mapOf(
            "making machines for difficult jobs" to "zor işler için makineler yapmak",
            "making machines for difficult jobs is not easy" to "zor işler için makineler yapmak kolay değildir",
        )
        val words = "making machines for difficult jobs is not easy".split(" ")
        val translator = start(
            { FakeEars(words, slowMs = 25) },
            interpreter = { FakeInterpreter { turkish[it] ?: "beklenmeyen: $it" } },
        )
        for (i in words.indices) {
            if (i == 5) repeat(10) { translator.say(0) } // "jobs" ile "is" arasında soluklanıyor.
            translator.say(i + 1)
            repeat(2) { translator.say(0) }
        }
        repeat(12) { translator.say(0) }
        now.addAndGet(5_000) // Saat ilerledi ama sesin çoğu daha dinlenmedi.
        waitFor { lines.isNotEmpty() }
        assertEquals("zor işler için makineler yapmak kolay değildir", lines.first().turkish)
    }

    @Test
    fun `Türkçe konuşma çevrilmez`() {
        val words = "Bu zaten Türkçe. This is not. End".split(" ")
        val translator = start(
            { FakeEars(words) },
            interpreter = { FakeInterpreter { text -> if ("Türkçe" in text) null else "çeviri" } },
        )
        words.indices.forEach { translator.say(it + 1); translator.say(0); translator.say(0) }
        waitFor { lines.isNotEmpty() }
        assertEquals("This is not.", lines.single().original)
    }

    @Test
    fun `sırada çok Türkçe varken beklenir, bekleyen yarım cümleler birleşir, eskiyen atlanır`() {
        val words = "First one is old. Second part comes now, third part here. End".split(" ")
        val speaker = FakeSpeaker(queuedMs = 5_000)
        val translator = start({ FakeEars(words) }, speaker)
        words.take(4).indices.forEach { translator.say(it + 1); translator.say(0) }
        now.addAndGet(15_000)
        words.indices.drop(4).forEach { i -> translator.say(i + 1); repeat(3) { translator.say(0) } }
        Thread.sleep(150)
        assertEquals(emptyList<Line>(), lines)
        speaker.queuedMs = 0
        waitFor { lines.isNotEmpty() }
        assertEquals("Second part comes now, third part here.", lines.single().original)
    }

    @Test
    fun `henüz işlenmemiş ses duraklama sayılmaz`() {
        // Tanıyıcı sesi 1 saniyelik adımlarla işliyor. Kelimeler 0,3 saniyede bir söyleniyor.
        val words = "we are going to talk about the river and the sea today my friends".split(" ")
        val translator = start({
            object : Ears {
                private val inner = FakeEars(words)
                private val waiting = ArrayList<Token>()
                private var chunks = 0

                override fun hear(samples: ShortArray): List<Token>? {
                    waiting += inner.hear(samples)
                    return if (++chunks % 10 == 0) waiting.toList().also { waiting.clear() } else null
                }

                override fun restart(atMs: Long) {
                    waiting.clear()
                    chunks = 0
                    inner.restart(atMs)
                }

                override fun close() = Unit
            }
        })
        words.indices.forEach { i -> translator.say(i + 1); translator.say(0); translator.say(0) }
        repeat(36) { translator.say(0) }
        waitFor { lines.isNotEmpty() }
        assertEquals(words.joinToString(" "), lines.single().original)
    }

    @Test
    fun `ses akışında kopukluk olursa kelimelerin zamanı kaymaz`() {
        val words = "One two three. Four five six.".split(" ")
        val translator = start({ FakeEars(words) })
        words.take(3).indices.forEach { translator.say(it + 1); translator.say(0) }
        waitFor { lines.size == 1 }
        now.addAndGet(20_000)
        words.indices.drop(3).forEach { translator.say(it + 1); translator.say(0) }
        waitFor { lines.size == 2 }
        assertTrue("gecikme ${lines[1].lagMs}", lines[1].lagMs < 1_500)
    }

    @Test
    fun `telefon yetişemezse güncel söze atlar ve haber verir`() {
        val words = List(400) { "w$it" }
        val translator = start({ FakeEars(words, slowMs = 20) })
        translator.say(1)
        waitFor { Status.Live in statuses }
        for (i in 2..200) translator.say(i)
        waitFor { Status.TooSlow in statuses }
        waitFor { restarts.size >= 2 }
        assertTrue("eskiden başladı", restarts.last() > restarts.first() + 5_000)
    }

    @Test
    fun `sorunun nedeni bildirilir`() {
        start({ FakeEars(emptyList()) }, interpreter = { throw ProblemException(Problem.LANGUAGE_PACK) })
        waitFor { statuses.last() == Status.Failed(Problem.LANGUAGE_PACK) }
        translator?.close()

        statuses.clear()
        start({ error("model bozuk") })
        waitFor { statuses.last() == Status.Failed(Problem.UNEXPECTED) }
    }
}
