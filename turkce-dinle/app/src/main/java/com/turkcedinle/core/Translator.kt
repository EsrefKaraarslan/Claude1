package com.turkcedinle.core

import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import java.util.concurrent.Executors
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.TimeUnit

/**
 * Yakalanan sesi Google'a gönderir, gelen Türkçe sesi [onAudio]'ya verir.
 *
 * - Bağlantı ancak ses duyulunca açılır; video duraklatılınca bir süre sonra kapanır.
 * - Bağlantı kurulurken gelen ses atılmaz, bekletilip gönderilir.
 * - Kopan bağlantı artan aralıklarla yeniden denenir. Google oturumları en fazla
 *   60 dakika açık tutuyor; süre dolmadan haber verince yeni oturuma geçilir.
 *
 * Bütün durum tek bir iş parçacığında değişir, bu yüzden kilit gerekmez.
 */
class Translator(
    private val wsBase: String,
    private val apiKey: String,
    private val voice: String?,
    private val onAudio: (ByteArray) -> Unit,
    private val onStatus: (Status) -> Unit,
    /** İlk bağlantıda kurulur, çünkü kurulumu yavaş telefonlarda ekranı dondurabiliyor. */
    private val http: Lazy<OkHttpClient> = lazy { defaultHttp() },
    private val timing: Timing = Timing(),
) {
    sealed interface Status {
        /** Çalan ses bekleniyor. */
        data object Waiting : Status
        data object Connecting : Status
        data object Live : Status
        data class Retrying(val trouble: Trouble) : Status
        data class Failed(val trouble: Trouble) : Status
    }

    class Timing(
        /** Bu kadar sessizlikten sonra ses göndermeyi bırak. */
        val pauseAfterChunks: Int = 150,
        /** Bu kadar sessizlikten sonra bağlantıyı kapat (Google 120 saniyede kapatıyor). */
        val closeAfterChunks: Int = 900,
        val firstRetryMs: Long = 500,
        val maxRetryMs: Long = 20_000,
        val quotaRetryMs: Long = 30_000,
    )

    private val exec = Executors.newSingleThreadScheduledExecutor { r ->
        Thread(r, "translator").apply { isDaemon = true }
    }

    private var active: Connection? = null
    private var draining: Connection? = null
    private val pending = ArrayDeque<ByteArray>()
    private var silentChunks = 0
    private var streamEnded = false
    private var attempts = 0
    private var retrying = false
    private var finished = false
    private var status: Status = Status.Waiting

    /** 100 ms'lik bir ses parçası ekler. [silent], parçada duyulur ses olmadığını söyler. */
    fun offer(chunk: ByteArray, silent: Boolean) = post { handleChunk(chunk, silent) }

    fun close() {
        post {
            finished = true
            active?.socket?.close(NORMAL, null)
            draining?.socket?.close(NORMAL, null)
            active = null
            draining = null
            pending.clear()
        }
        exec.shutdown()
    }

    private fun handleChunk(chunk: ByteArray, silent: Boolean) {
        if (finished) return
        silentChunks = if (silent) silentChunks + 1 else 0
        val connection = active

        if (connection == null) {
            remember(chunk, if (retrying) RETRY_BUFFER else PRE_ROLL)
            if (!silent && !retrying) connect()
            return
        }
        if (!connection.ready) {
            remember(chunk, CONNECT_BUFFER)
            return
        }
        when {
            silentChunks >= timing.closeAfterChunks -> {
                connection.socket.close(NORMAL, null)
                active = null
                streamEnded = false
                publish(Status.Waiting)
            }

            silentChunks >= timing.pauseAfterChunks -> {
                if (!streamEnded) {
                    connection.socket.send(Protocol.STREAM_END)
                    streamEnded = true
                    publish(Status.Waiting)
                }
                remember(chunk, PRE_ROLL)
            }

            else -> {
                if (streamEnded) {
                    streamEnded = false
                    publish(Status.Live)
                    flushPending(connection)
                }
                send(connection, chunk)
            }
        }
    }

    private fun remember(chunk: ByteArray, limit: Int) {
        pending.addLast(chunk)
        while (pending.size > limit) pending.removeFirst()
    }

    private fun flushPending(connection: Connection) {
        while (pending.isNotEmpty()) send(connection, pending.removeFirst())
    }

    private fun send(connection: Connection, chunk: ByteArray) {
        // İnternet yetişemiyorsa ses birikir ve çeviri giderek geride kalır. Baştan bağlan.
        if (connection.socket.queueSize() > MAX_UNSENT_BYTES) {
            connection.socket.cancel()
            lost(connection, Trouble(Problem.NETWORK))
            return
        }
        connection.socket.send(Protocol.audio(chunk))
        if (++connection.sent == STABLE_CHUNKS) attempts = 0
    }

    private fun connect() {
        retrying = false
        streamEnded = false
        publish(if (attempts == 0) Status.Connecting else status)
        val request = Request.Builder()
            .url(Protocol.socketUrl(wsBase))
            .header("x-goog-api-key", apiKey)
            .build()
        val connection = Connection()
        active = connection
        connection.socket = http.value.newWebSocket(request, connection)
    }

    private fun handleMessage(connection: Connection, raw: String) {
        if (finished) return
        val message = runCatching { Protocol.parse(raw) }.getOrNull() ?: return

        if (message.ready && connection === active) {
            connection.ready = true
            publish(Status.Live)
            flushPending(connection)
        }
        if (message.audio.isNotEmpty()) {
            if (connection === active) {
                // Yeni oturum konuşmaya başladı; eskisinin sesi araya karışmasın.
                draining?.socket?.close(NORMAL, null)
                draining = null
            }
            if (connection === active || connection === draining) message.audio.forEach(onAudio)
        }
        if (message.goAway && connection === active) {
            connection.socket.send(Protocol.STREAM_END) // Yarım kalan cümleyi bitirsin.
            draining = connection
            active = null
            connect()
        }
    }

    /** Bağlantı koptu. [reported] null ise bir sorun yok, ses gelince yeniden bağlanılır. */
    private fun lost(connection: Connection, reported: Trouble?, reply: String = "") {
        if (connection === draining) draining = null
        if (finished || connection !== active) return
        active = null
        // Daha yeni kurulmuşken "normal" kapanan bağlantı da sorundur; hemen yeniden denenmez.
        val trouble = reported ?: if (connection.sent < STABLE_CHUNKS) Trouble(Problem.SERVER, reply) else null
        when {
            trouble == null -> publish(Status.Waiting)

            trouble.problem.fatal -> {
                finished = true
                pending.clear()
                publish(Status.Failed(trouble))
            }

            else -> {
                val delay = if (trouble.problem == Problem.QUOTA) {
                    timing.quotaRetryMs
                } else {
                    (timing.firstRetryMs shl attempts.coerceAtMost(10)).coerceAtMost(timing.maxRetryMs)
                }
                attempts++
                retrying = true
                publish(Status.Retrying(trouble))
                exec.schedule({ guarded { if (!finished && retrying && active == null) connect() } }, delay, TimeUnit.MILLISECONDS)
            }
        }
    }

    private fun publish(next: Status) {
        if (next == status) return
        status = next
        onStatus(next)
    }

    private fun post(block: () -> Unit) {
        try {
            exec.execute { guarded(block) }
        } catch (_: RejectedExecutionException) {
            // Kapatıldıktan sonra gelen geç mesajlar önemsiz.
        }
    }

    private fun guarded(block: () -> Unit) {
        try {
            block()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private inner class Connection : WebSocketListener() {
        lateinit var socket: WebSocket
        var ready = false
        var sent = 0

        override fun onOpen(webSocket: WebSocket, response: Response) {
            webSocket.send(Protocol.setup(voice))
        }

        // Google JSON mesajlarını ikili çerçevede de gönderebiliyor.
        override fun onMessage(webSocket: WebSocket, bytes: ByteString) = onMessage(webSocket, bytes.utf8())

        override fun onMessage(webSocket: WebSocket, text: String) = post { handleMessage(this, text) }

        override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
            webSocket.close(NORMAL, null)
            post { lost(this, ProblemMapper.fromClose(code, reason), ProblemMapper.reply(code, reason)) }
        }

        override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
            val trouble = if (response == null || response.code == 101) {
                Trouble(Problem.NETWORK)
            } else {
                ProblemMapper.fromHttp(response.code, runCatching { response.body?.string() }.getOrNull().orEmpty())
            }
            post { lost(this, trouble) }
        }
    }

    companion object {
        private const val NORMAL = 1000
        private const val PRE_ROLL = 5 // 0,5 sn: ilk kelimenin başı kaybolmasın
        private const val RETRY_BUFFER = 30 // 3 sn
        private const val CONNECT_BUFFER = 50 // 5 sn
        private const val MAX_UNSENT_BYTES = 600_000L // yaklaşık 14 sn ses
        private const val STABLE_CHUNKS = 50 // 5 sn sorunsuz gönderim

        fun defaultHttp(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(0, TimeUnit.MILLISECONDS)
            .pingInterval(20, TimeUnit.SECONDS)
            .build()
    }
}
