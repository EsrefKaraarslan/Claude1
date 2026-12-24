package com.turkcedinle

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.view.View
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebMessage
import android.webkit.WebMessagePort
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import org.json.JSONArray
import java.io.ByteArrayInputStream
import java.io.InputStream

/**
 * Uygulamanın içindeki YouTube oynatıcısı. Sayfa uygulamayla birlikte gelir, Türkçe ses
 * parçaları da uygulamadan verilir; internetten yalnızca YouTube'un kendi oynatıcısı yüklenir.
 * Hangi sözün ne zaman okunacağına sayfadaki director.js karar verir.
 */
@SuppressLint("SetJavaScriptEnabled")
class VideoPage(
    private val context: Context,
    /** Bir sözün sesi (WAV). Başka iş parçacıklarından çağrılır. */
    private val clip: (Int) -> ByteArray?,
    private val onEvent: (name: String, value: Any?) -> Unit,
    /** YouTube tam ekrana geçti; null, tam ekrandan çıkıldı. */
    private val onFullScreen: (View?) -> Unit,
) {
    // YouTube, gömülü oynatıcıyı açan uygulamayı bu adresten tanıyor.
    private val host = context.packageName
    private var port: WebMessagePort? = null
    private var fullScreen: WebChromeClient.CustomViewCallback? = null
    private val unsent = ArrayList<String>()

    val view = WebView(context).apply {
        setBackgroundColor(Color.BLACK)
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.mediaPlaybackRequiresUserGesture = false // Hazırlık bitince kendiliğinden başlasın.
        webViewClient = Client()
        webChromeClient = Chrome()
        loadUrl("https://$host/")
    }

    fun send(name: String, value: Any?) {
        val message = JSONArray().put(name).put(value).toString()
        port?.postMessage(WebMessage(message)) ?: unsent.add(message)
    }

    fun leaveFullScreen() {
        fullScreen?.onCustomViewHidden()
    }

    fun close() {
        port?.close()
        port = null
        view.destroy()
    }

    private fun connect() {
        if (port != null) return
        val (ours, theirs) = view.createWebMessageChannel()
        ours.setWebMessageCallback(object : WebMessagePort.WebMessageCallback() {
            override fun onMessage(port: WebMessagePort, message: WebMessage) {
                val event = JSONArray(message.data)
                onEvent(event.getString(0), event.opt(1))
            }
        })
        view.postWebMessage(WebMessage("port", arrayOf(theirs)), Uri.parse("https://$host"))
        port = ours
        unsent.forEach { ours.postMessage(WebMessage(it)) }
        unsent.clear()
    }

    private inner class Client : WebViewClient() {
        override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
            if (request.url.host != host) return null
            val path = request.url.path.orEmpty().trim('/')
            val sound = path.removePrefix("clip/").takeIf { it != path }?.toIntOrNull()?.let(clip)
            return when {
                sound != null -> answer("audio/wav", ByteArrayInputStream(sound))
                path == "" -> answer("text/html", context.assets.open("player/index.html"))
                path in SCRIPTS -> answer("text/javascript", context.assets.open("player/$path"))
                else -> WebResourceResponse("text/plain", "utf-8", 404, "Not Found", emptyMap(), ByteArrayInputStream(ByteArray(0)))
            }
        }

        private fun answer(type: String, body: InputStream) =
            WebResourceResponse(type, if (type.startsWith("text")) "utf-8" else null, body)

        override fun onPageFinished(view: WebView, url: String) = connect()

        // Oynatıcıdaki bağlantılar (kanal, "YouTube'da izle") uygulamanın dışında açılsın.
        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
            if (!request.isForMainFrame) return false
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, request.url).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (_: ActivityNotFoundException) {
                // Açacak uygulama yoksa yapılacak bir şey yok.
            }
            return true
        }

        override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
            port = null
            onEvent("gone", null)
            return true // Yoksa Android uygulamayı da kapatır.
        }
    }

    private inner class Chrome : WebChromeClient() {
        override fun onShowCustomView(view: View, callback: CustomViewCallback) {
            fullScreen = callback
            onFullScreen(view)
        }

        override fun onHideCustomView() {
            fullScreen = null
            onFullScreen(null)
        }
    }

    private companion object {
        val SCRIPTS = setOf("director.js", "page.js")
    }
}
