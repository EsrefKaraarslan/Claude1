package com.turkcedinle.core

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.produceIn
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

/** Google isteği yerine getirmedi. [retryAfterMs], Google'ın söylediği bekleme süresi. */
class GoogleException(val trouble: Trouble, val retryAfterMs: Long? = null) : IOException(trouble.reply)

/** İlk parça [firstMs], sonrakiler [nextMs] içinde gelmezse beklemeyi bırakır; istek de kesilir. */
fun <T> Flow<T>.within(firstMs: Long, nextMs: Long): Flow<T> = flow {
    coroutineScope {
        val parts = produceIn(this)
        var wait = firstMs
        while (true) {
            val part = withTimeoutOrNull(wait) { parts.receiveCatching() }
                ?: throw GoogleException(Trouble(Problem.SERVER, "yanıt gecikti"))
            if (part.isClosed) break
            emit(part.getOrThrow())
            wait = nextMs
        }
    }
}

/** Google'ın "Interactions" hizmetine istek gönderir ve yanıtı geldikçe okur. */
class Google(
    private val base: String,
    private val apiKey: String,
    private val http: OkHttpClient = defaultHttp(),
) {
    /** Yanıtın parçaları (metin ya da ses). Toplanması bırakılırsa istek de iptal edilir. */
    fun stream(body: JSONObject): Flow<JSONObject> = callbackFlow {
        val request = Request.Builder()
            .url("$base/v1beta/interactions")
            .header("x-goog-api-key", apiKey)
            .post(body.put("stream", true).put("store", false).toString().toRequestBody(JSON))
            .build()
        val call = http.newCall(request)
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                close(GoogleException(Trouble(Problem.NETWORK)))
            }

            override fun onResponse(call: Call, response: Response) {
                try {
                    response.use { read(it) { delta -> trySend(delta) } }
                    close()
                } catch (e: GoogleException) {
                    close(e)
                } catch (_: Exception) {
                    close(GoogleException(Trouble(Problem.NETWORK)))
                }
            }
        })
        awaitClose { call.cancel() }
    }.buffer(Channel.UNLIMITED)

    private fun read(response: Response, onDelta: (JSONObject) -> Unit) {
        val source = response.body!!.source()
        if (!response.isSuccessful) throw failure(response.code, source.readUtf8())
        while (true) {
            val line = source.readUtf8Line() ?: return
            if (!line.startsWith("data:")) continue
            val data = line.substring(5).trim()
            if (data == "[DONE]") return
            val event = JSONObject(data)
            when (event.optString("event_type")) {
                "step.delta" -> onDelta(event.getJSONObject("delta"))
                "error" -> throw failure(200, data)
            }
        }
    }

    private fun failure(code: Int, body: String): GoogleException {
        val wait = RETRY_IN.find(body)?.groupValues?.get(1)?.toDoubleOrNull()
        return GoogleException(ProblemMapper.fromHttp(code, body), wait?.let { (it * 1000).toLong() + 500 })
    }

    companion object {
        private val JSON = "application/json".toMediaType()
        private val RETRY_IN = Regex("""retry in ([\d.]+)s""", RegexOption.IGNORE_CASE)

        fun defaultHttp(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build()
    }
}
