package com.turkcedinle.core

import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

/** Anahtarı YouTube'a geçmeden önce dener; sorun yoksa null döner. */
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
                if (response.isSuccessful) null
                else ProblemMapper.fromHttp(response.code, response.body?.string().orEmpty())
            }
        } catch (_: IOException) {
            Trouble(Problem.NETWORK)
        }
    }
}
