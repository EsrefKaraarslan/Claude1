package com.turkcedinle

import com.turkcedinle.core.Downloader
import com.turkcedinle.core.Part
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import okhttp3.mockwebserver.SocketPolicy
import okio.Buffer
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.concurrent.thread
import kotlin.random.Random

class DownloaderTest {
    @get:Rule
    val temp = TemporaryFolder()

    private val server = MockWebServer()
    private val content = Random(1).nextBytes(2_000_000)
    private val ranges = CopyOnWriteArrayList<String>()
    private val progress = CopyOnWriteArrayList<Downloader.Progress>()
    private lateinit var folder: File

    @Before
    fun open() {
        folder = File(temp.root, "model")
        server.start()
    }

    @After
    fun close() = server.shutdown()

    private fun sha256(bytes: ByteArray) =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    private fun downloader(sha256: String = sha256(content)) = Downloader(
        server.url("").toString().trimEnd('/'),
        listOf(Part("a.bin", content.size.toLong(), sha256)),
        folder,
        onProgress = { progress += it },
        retryMs = 20,
    )

    /** İstenen yerden başlayan yanıt. */
    private fun answer(request: RecordedRequest): MockResponse {
        val range = request.getHeader("Range")
        ranges += range ?: "baştan"
        val from = range?.removePrefix("bytes=")?.removeSuffix("-")?.toInt() ?: 0
        return MockResponse()
            .setResponseCode(if (range == null) 200 else 206)
            .setBody(Buffer().write(content, from, content.size - from))
    }

    private fun serve(respond: (RecordedRequest) -> MockResponse) {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest) = respond(request)
        }
    }

    @Test
    fun `bağlantı kopunca kaldığı yerden sürer`() {
        serve {
            if (ranges.isEmpty()) answer(it).setSocketPolicy(SocketPolicy.DISCONNECT_DURING_RESPONSE_BODY) else answer(it)
        }
        downloader().run()
        assertArrayEquals(content, File(folder, "a.bin").readBytes())
        assertEquals(2, ranges.size)
        assertEquals("baştan", ranges[0])
        assertTrue("ikinci istek ${ranges[1]}", ranges[1].removePrefix("bytes=").removeSuffix("-").toInt() > 100_000)
        assertTrue(progress.any { it.offline })
        assertEquals(content.size.toLong(), progress.last().done)
    }

    @Test
    fun `duraklatılınca hemen durur, sonra kaldığı yerden sürer`() {
        serve { answer(it).throttleBody(200_000, 100, java.util.concurrent.TimeUnit.MILLISECONDS) }
        val first = downloader()
        var stopped = false
        val worker = thread { assertThrows(InterruptedException::class.java) { first.run() }; stopped = true }
        while (first.done() < 600_000) Thread.sleep(10)
        first.stop()
        worker.join(2_000)
        assertTrue(stopped)
        val kept = first.done()

        downloader().run()
        assertEquals("bytes=$kept-", ranges.last())
        assertArrayEquals(content, File(folder, "a.bin").readBytes())
    }

    @Test
    fun `bozuk dosya kullanılmaz`() {
        serve(::answer)
        assertThrows(Downloader.Refused::class.java) { downloader(sha256 = "00").run() }
        assertEquals("bir kez daha denenir", 2, ranges.size)
        assertFalse(File(folder, "a.bin").exists())
        assertEquals(0L, downloader().done())
    }

    @Test
    fun `dosya kaldırılmışsa durmadan denemez`() {
        serve { MockResponse().setResponseCode(404) }
        assertThrows(Downloader.Refused::class.java) { downloader().run() }
        assertEquals(1, server.requestCount)
    }
}
