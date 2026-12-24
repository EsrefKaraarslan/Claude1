package com.turkcedinle

import android.app.StatusBarManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Intent
import android.graphics.drawable.Icon
import android.net.ConnectivityManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.turkcedinle.phone.Models
import com.turkcedinle.phone.SystemMouth
import com.turkcedinle.ui.AppTheme
import com.turkcedinle.ui.HomeScreen
import com.turkcedinle.ui.SetupScreen

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val settings = Settings(this)
        val model = Models(this)

        setContent {
            AppTheme {
                val setup by Models.setup.collectAsStateWithLifecycle()
                val installed = remember(setup) { model.installed }
                if (!installed) {
                    SetupScreen(
                        setup = setup,
                        totalBytes = model.totalBytes,
                        started = remember(setup) { model.folder.list().orEmpty().isNotEmpty() },
                        metered = getSystemService(ConnectivityManager::class.java).run { activeNetwork != null && isActiveNetworkMetered },
                        lowMemory = remember { model.memoryIsLow() },
                        onDownload = { PrepareService.start(this) },
                        onPause = { PrepareService.stop(this) },
                    )
                } else {
                    val state by LiveState.flow.collectAsStateWithLifecycle()
                    var duck by remember { mutableStateOf(settings.duck) }
                    HomeScreen(
                        state = state,
                        duck = duck,
                        slowPhone = settings.load > Models.SLOW_LOAD,
                        canAddTile = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU,
                        onToggle = {
                            if (state.running) ListenService.stop(this)
                            else startActivity(StartActivity.intent(this, openYoutube = true))
                        },
                        onDuck = { duck = it; settings.duck = it },
                        onAddTile = ::addTile,
                        onVoiceSettings = { open(Intent(TTS_SETTINGS)) },
                        onInstallVoice = ::installVoice,
                    )
                }
            }
        }
    }

    /** Google'ın ses motoru varsa Türkçe sesin indirileceği yeri, yoksa mağazadaki sayfasını açar. */
    private fun installVoice() {
        val voices = Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA).setPackage(SystemMouth.GOOGLE)
        if (packageManager.resolveActivity(voices, 0) != null) open(voices)
        else open(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=${SystemMouth.GOOGLE}")))
    }

    private fun open(intent: Intent) {
        try {
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, R.string.cannot_open, Toast.LENGTH_LONG).show()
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
        const val TTS_SETTINGS = "com.android.settings.TTS_SETTINGS"
    }
}
