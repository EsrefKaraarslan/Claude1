package com.turkcedinle.core

import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Anahtarı YouTube'a geçmeden önce dener; sorun yoksa null döner. Kota ya da sunucu hatası
 * gibi anahtarla ilgisi olmayan yanıtlar kaydı engellemez, onları canlı bağlantı çözer.
 */
class KeyCheck(
    private val httpBase: String,
    private val http: OkHttpClient = OkHttpClient.Builder().callTimeout(15, TimeUnit.SECONDS).build(),
) {
    fun run(apiKey: String): Trouble? {
        val request = try {
            Request.Builder()
                .url("$httpBase/v1beta/models/${Protocol.MODEL}")
                .header("x-goog-api-key", apiKey)
                .build()
        } catch (_: IllegalArgumentException) {
            return Trouble(Problem.KEY_INVALID) // Panodan anahtar yerine başka bir metin yapıştırılmış.
        }
        return try {
            http.newCall(request).execute().use { response ->
                if (response.isSuccessful) return null
                ProblemMapper.fromHttp(response.code, response.body?.string().orEmpty())
                    .takeIf { it.problem in ABOUT_KEY }
            }
        } catch (_: IOException) {
            Trouble(Problem.NETWORK)
        }
    }

    private companion object {
        val ABOUT_KEY =
            setOf(Problem.KEY_INVALID, Problem.KEY_NOT_ACTIVE_YET, Problem.VERIFICATION_NEEDED, Problem.REGION, Problem.DENIED)
    }
}
