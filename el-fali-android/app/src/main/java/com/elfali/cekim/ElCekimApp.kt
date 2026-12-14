package com.elfali.cekim

import android.app.Application
import android.os.Build
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Keeps the last crash in a file so the user can send it from the home screen. */
class ElCekimApp : Application() {
    override fun onCreate() {
        super.onCreate()
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            try {
                val sw = StringWriter()
                error.printStackTrace(PrintWriter(sw))
                crashFile(this).writeText(
                    "El Çekim ${packageManager.getPackageInfo(packageName, 0).versionName}\n" +
                        "${Build.MANUFACTURER} ${Build.MODEL}, Android API ${Build.VERSION.SDK_INT}\n" +
                        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date()) + " · ${thread.name}\n\n" + sw,
                )
            } catch (_: Throwable) {
                // Never let the crash logger itself get in the way.
            }
            previous?.uncaughtException(thread, error)
        }
    }

    companion object {
        fun crashFile(app: Application) = File(app.filesDir, "son_hata.txt")
    }
}
