package com.turkcedinle

import android.app.StatusBarManager
import android.content.ActivityNotFoundException
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Intent
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.turkcedinle.core.KeyCheck
import com.turkcedinle.core.Trouble
import com.turkcedinle.core.VideoLink
import com.turkcedinle.ui.AppTheme
import com.turkcedinle.ui.HomeScreen
import com.turkcedinle.ui.SetupScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.concurrent.thread

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val settings = Settings(this)
        // 2.0 sürümünün telefona indirdiği dosyalar (700 MB) artık kullanılmıyor.
        thread { listOf("konusma-1", "ceviri-1").forEach { File(noBackupFilesDir, it).deleteRecursively() } }

        setContent {
            AppTheme {
                var editingKey by rememberSaveable { mutableStateOf(settings.apiKey.isEmpty()) }
                if (editingKey) {
                    var checking by remember { mutableStateOf(false) }
                    var trouble by remember { mutableStateOf<Trouble?>(null) }
                    val scope = rememberCoroutineScope()
                    SetupScreen(
                        checking = checking,
                        trouble = trouble,
                        canCancel = settings.apiKey.isNotEmpty(),
                        onCancel = { editingKey = false },
                        onGetKey = { open(KEY_PAGE) },
                        onPaste = ::clipboardText,
                        onSave = { key ->
                            checking = true
                            trouble = null
                            scope.launch {
                                val found = withContext(Dispatchers.IO) { KeyCheck(BuildConfig.HTTP_BASE).run(key) }
                                checking = false
                                trouble = found
                                if (found == null) {
                                    settings.apiKey = key
                                    editingKey = false
                                }
                            }
                        },
                    )
                } else {
                    val state by LiveState.flow.collectAsStateWithLifecycle()
                    var duck by remember { mutableStateOf(settings.duck) }
                    var voice by remember { mutableStateOf(settings.voice) }
                    var linkMissing by remember { mutableStateOf(false) }
                    HomeScreen(
                        state = state,
                        duck = duck,
                        voice = voice,
                        canAddTile = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU,
                        linkMissing = linkMissing,
                        onOpenLink = {
                            val text = copiedText().orEmpty()
                            linkMissing = VideoLink.find(text) == null
                            if (!linkMissing) startActivity(WatchActivity.intent(this, text))
                        },
                        onToggle = {
                            if (state.running) ListenService.stop(this)
                            else startActivity(StartActivity.intent(this, openYoutube = true))
                        },
                        onDuck = { duck = it; settings.duck = it },
                        onVoice = { voice = it; settings.voice = it },
                        onAddTile = ::addTile,
                        onChangeKey = { editingKey = true },
                    )
                }
            }
        }
    }

    private fun copiedText(): String? {
        val clip = getSystemService(ClipboardManager::class.java).primaryClip
        return clip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(this)?.toString()?.trim()?.ifEmpty { null }
    }

    private fun clipboardText(): String? = copiedText().also {
        if (it == null) Toast.makeText(this, R.string.clipboard_empty, Toast.LENGTH_LONG).show()
    }

    private fun open(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, url, Toast.LENGTH_LONG).show()
        }
    }

    private fun addTile() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        getSystemService(StatusBarManager::class.java).requestAddTileService(
            ComponentName(this, ListenTile::class.java),
            getString(R.string.app_name),
            Icon.createWithResource(this, R.drawable.ic_tile),
            mainExecutor,
        ) { }
    }

    private companion object {
        const val KEY_PAGE = "https://aistudio.google.com/apikey"
    }
}
