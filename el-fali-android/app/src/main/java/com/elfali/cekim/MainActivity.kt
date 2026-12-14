package com.elfali.cekim

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.elfali.cekim.camera.CameraEngine
import com.elfali.cekim.camera.MotionSensor
import com.elfali.cekim.camera.ShotAnalyzer
import com.elfali.cekim.lines.LineDetector
import com.elfali.cekim.flow.Screen
import com.elfali.cekim.flow.SessionViewModel
import com.elfali.cekim.ui.CaptureScreen
import com.elfali.cekim.ui.DoneScreen
import com.elfali.cekim.ui.ElCekimTheme
import com.elfali.cekim.ui.HomeScreen
import com.elfali.cekim.ui.ReviewScreen
import com.elfali.cekim.ui.StartScreen

class MainActivity : ComponentActivity() {
    private val vm: SessionViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { ElCekimTheme { App(vm) } }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if ((keyCode == KeyEvent.KEYCODE_VOLUME_DOWN || keyCode == KeyEvent.KEYCODE_VOLUME_UP) && vm.volumeShutter()) return true
        return super.onKeyDown(keyCode, event)
    }
}

@Composable
private fun App(vm: SessionViewModel) {
    val context = LocalContext.current
    val engine = remember { CameraEngine(context) }
    val analyzer = remember { ShotAnalyzer(context) }
    val lineDetector = remember { LineDetector(context) }
    val motion = remember { MotionSensor(context) }
    DisposableEffect(Unit) {
        onDispose {
            engine.close()
            analyzer.close()
            lineDetector.close()
        }
    }
    val launch: (Intent) -> Unit = {
        try { context.startActivity(it) } catch (_: ActivityNotFoundException) { vm.message = "Paylaşacak uygulama bulunamadı." }
    }
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(vm.message) {
        val m = vm.message ?: return@LaunchedEffect
        snackbar.showSnackbar(m)
        vm.message = null
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (vm.screen) {
                Screen.HOME -> HomeScreen(vm, launch)
                Screen.START -> {
                    BackHandler { vm.backToHome() }
                    StartScreen(onStart = vm::begin, onBack = vm::backToHome)
                }
                Screen.CAPTURE -> CaptureScreen(vm, engine, analyzer, motion)
                Screen.REVIEW -> ReviewScreen(vm, analyzer, lineDetector)
                Screen.DONE -> DoneScreen(vm, launch)
            }
        }
    }

    vm.busy?.let { text ->
        AlertDialog(
            onDismissRequest = {},
            confirmButton = {},
            text = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator()
                    Spacer(Modifier.width(16.dp))
                    Column { Text(text) }
                }
            },
        )
    }
}
