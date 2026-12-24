package com.turkcedinle.core

import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

/** İnecek dosyalardan biri. */
data class Part(val name: String, val bytes: Long, val sha256: String) {
    companion object {
        /** "ad|boyut|özet" satırlarını okur. */
        fun parse(lines: String): List<Part> = lines.trim().lines().map {
            val (name, bytes, sha256) = it.trim().split("|")
            Part(name, bytes.toLong(), sha256)
        }
    }
}

/**
 * Büyük dosyaları indirir. Bağlantı koparsa ya da uygulama kapanırsa kaldığı yerden
 * sürer. Her dosya özetiyle denetlenir; bozuk inen dosya kullanılmaz.
 */
class Downloader(
    private val base: String,
    private val parts: List<Part>,
    private val folder: File,
    private val onProgress: (Progress) -> Unit,
    private val http: OkHttpClient = defaultHttp(),
    private val retryMs: Long = 5_000,
) {
    /** [offline]: bağlantı koptu, yeniden deneniyor. */
    data class Progress(val done: Long, val total: Long, val offline: Boolean = false)

    /** Yeniden denemekle düzelmeyecek hata. */
    class Refused(message: String) : IOException(message)

    private val total = parts.sumOf { it.bytes }

    @Volatile
    private var stopped = false

    @Volatile
    private var call: Call? = null
    private val damaged = HashSet<String>()

    /** İndirmeyi hemen keser; [run] bunun üzerine [InterruptedException] verir. */
    fun stop() {
        stopped = true
        call?.cancel()
    }

    /** Hepsi inene kadar döner. */
    fun run() {
        folder.mkdirs()
        while (true) {
            try {
                parts.forEach(::fetch)
                return
            } catch (e: Refused) {
                throw e
            } catch (e: IOException) {
                if (stopped) throw InterruptedException()
                if (folder.usableSpace < FREE_MARGIN) throw e // Bağlantı değil, yer bitti.
                onProgress(Progress(done(), total, offline = true))
                waitForRetry()
            }
        }
    }

    private fun waitForRetry() {
        val until = System.nanoTime() + retryMs * 1_000_000
        while (System.nanoTime() < until) {
            if (stopped) throw InterruptedException()
            Thread.sleep(retryMs.coerceAtMost(100))
        }
    }

    private fun fetch(part: Part) {
        val target = File(folder, part.name)
        if (target.length() == part.bytes) return
        val partial = File(folder, "${part.name}.yarim")
        if (partial.length() > part.bytes) partial.delete()
        if (partial.length() < part.bytes) receive(part, partial)
        if (sha256(partial) != part.sha256) {
            partial.delete()
            // Bir kez daha denenir; yine bozuksa sorun bağlantıda değil, dosyadadır.
            if (!damaged.add(part.name)) throw Refused("${part.name} bozuk iniyor")
            throw IOException("${part.name} bozuk indi")
        }
        if (!partial.renameTo(target)) throw Refused("${part.name} yerine konamadı")
    }

    private fun receive(part: Part, partial: File) {
        val from = partial.length()
        val request = Request.Builder().url("$base/${part.name}").apply {
            if (from > 0) header("Range", "bytes=$from-")
        }.build()
        val call = http.newCall(request).also { call = it }
        if (stopped) throw InterruptedException()
        call.execute().use { response ->
            if (response.code in 400..499 && response.code !in RETRYABLE) {
                throw Refused("${part.name}: ${response.code}")
            }
            if (!response.isSuccessful) throw IOException("${response.code}")
            val resumed = response.code == 206
            var at = if (resumed) from else 0
            val body = response.body ?: throw IOException("boş yanıt")
            FileOutputStream(partial, resumed).use { out ->
                val source = body.byteStream()
                val buffer = ByteArray(1 shl 16)
                val before = done() - partial.length()
                var reported = 0L
                while (at < part.bytes) {
                    val n = source.read(buffer)
                    if (n < 0) throw IOException("yarıda kesildi")
                    out.write(buffer, 0, n)
                    at += n
                    if (at - reported >= REPORT_EVERY || at >= part.bytes) {
                        reported = at
                        onProgress(Progress(before + at, total))
                    }
                }
            }
        }
    }

    /** Şimdiye dek inen bayt sayısı. */
    fun done(): Long = parts.sumOf {
        val target = File(folder, it.name)
        if (target.exists()) target.length() else File(folder, "${it.name}.yarim").length()
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(1 shl 18)
            while (true) {
                val n = input.read(buffer)
                if (n < 0) break
                digest.update(buffer, 0, n)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    companion object {
        const val FREE_MARGIN = 20_000_000L
        private const val REPORT_EVERY = 500_000L
        private val RETRYABLE = setOf(408, 416, 429)

        fun defaultHttp(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()
    }
}
