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
import com.turkcedinle.core.Problem
import com.turkcedinle.ui.AppTheme
import com.turkcedinle.ui.HomeScreen
import com.turkcedinle.ui.SetupScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val settings = Settings(this)

        setContent {
            AppTheme {
                var editingKey by rememberSaveable { mutableStateOf(settings.apiKey.isEmpty()) }
                if (editingKey) {
                    var checking by remember { mutableStateOf(false) }
                    var problem by remember { mutableStateOf<Problem?>(null) }
                    val scope = rememberCoroutineScope()
                    SetupScreen(
                        checking = checking,
                        problem = problem,
                        canCancel = settings.apiKey.isNotEmpty(),
                        onCancel = { editingKey = false },
                        onGetKey = { open(KEY_PAGE) },
                        onPaste = ::clipboardText,
                        onSave = { key ->
                            checking = true
                            problem = null
                            scope.launch {
                                val found = withContext(Dispatchers.IO) { KeyCheck(BuildConfig.HTTP_BASE).run(key) }
                                checking = false
                                problem = found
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
                    HomeScreen(
                        state = state,
                        duck = duck,
                        voice = voice,
                        canAddTile = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU,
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

    private fun clipboardText(): String? {
        val clip = getSystemService(ClipboardManager::class.java).primaryClip
        val text = clip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(this)?.toString()?.trim()
        if (text.isNullOrEmpty()) {
            Toast.makeText(this, R.string.clipboard_empty, Toast.LENGTH_LONG).show()
            return null
        }
        return text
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
