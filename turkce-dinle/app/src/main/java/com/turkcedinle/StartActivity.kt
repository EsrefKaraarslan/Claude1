package com.turkcedinle

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionConfig
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import androidx.core.content.ContextCompat
import com.turkcedinle.phone.Models

/**
 * Görünmez ekran: izinleri sorar, dinlemeyi başlatır ve kapanır. Hem uygulamadaki
 * Başlat düğmesi hem de hızlı ayar düğmesi bunu kullanır, böylece ikincisinde
 * YouTube'dan çıkmak gerekmez.
 */
class StartActivity : ComponentActivity() {

    private val askPermissions = registerForActivityResult(RequestMultiplePermissions()) {
        if (hasAudioPermission()) {
            askCapture()
        } else {
            // Android ikinci retten sonra bir daha sormuyor; izin ancak ayarlardan açılabilir.
            if (!shouldShowRequestPermissionRationale(Manifest.permission.RECORD_AUDIO)) openAppSettings()
            giveUp(R.string.need_audio_permission)
        }
    }

    private val askCapture = registerForActivityResult(StartActivityForResult()) { result ->
        val consent = result.data
        if (result.resultCode != RESULT_OK || consent == null) {
            giveUp(R.string.need_capture_permission)
            return@registerForActivityResult
        }
        ListenService.start(this, consent)
        if (intent.getBooleanExtra(EXTRA_OPEN_YOUTUBE, false)) {
            packageManager.getLaunchIntentForPackage(YOUTUBE)?.let(::startActivity)
        }
        finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) return // Ekran döndü; sorular zaten açık.
        if (!Models(this).installed) {
            startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            finish()
            return
        }
        val wanted = buildList {
            add(Manifest.permission.RECORD_AUDIO)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) add(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (hasAudioPermission()) askCapture() else askPermissions.launch(wanted.toTypedArray())
    }

    private fun hasAudioPermission() =
        ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    private fun askCapture() {
        val manager = getSystemService(MediaProjectionManager::class.java)
        val request = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            // "Tek uygulama" seçeneğini kaldırır; yanlış seçilirse ses gelmeyebilir.
            manager.createScreenCaptureIntent(MediaProjectionConfig.createConfigForDefaultDisplay())
        } else {
            manager.createScreenCaptureIntent()
        }
        askCapture.launch(request)
    }

    private fun openAppSettings() = startActivity(
        Intent(ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)),
    )

    private fun giveUp(message: Int) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
        finish()
    }

    companion object {
        private const val YOUTUBE = "com.google.android.youtube"
        private const val EXTRA_OPEN_YOUTUBE = "openYoutube"

        fun intent(context: Context, openYoutube: Boolean): Intent =
            Intent(context, StartActivity::class.java)
                .putExtra(EXTRA_OPEN_YOUTUBE, openYoutube)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}
