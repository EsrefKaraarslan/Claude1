package com.turkcedinle.core

import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Videonun adını ve kanalını YouTube'a sorar. Hazırlık bunlarla, oynatıcının açılması
 * beklenmeden başlar.
 */
class VideoInfo(private val base: String = "https://www.youtube.com") {
    private val http = OkHttpClient.Builder().callTimeout(3, TimeUnit.SECONDS).build()

    /** "Ad — kanal". Öğrenilemezse boş. */
    fun about(id: String): String = runCatching {
        val url = "$base/oembed".toHttpUrl().newBuilder()
            .addQueryParameter("url", "https://www.youtube.com/watch?v=$id")
            .addQueryParameter("format", "json")
            .build()
        http.newCall(Request.Builder().url(url).build()).execute().use { response ->
            if (!response.isSuccessful) return ""
            val video = JSONObject(response.body!!.string())
            listOf(video.optString("title"), video.optString("author_name")).filter { it.isNotEmpty() }.joinToString(" — ")
        }
    }.getOrDefault("")
}
