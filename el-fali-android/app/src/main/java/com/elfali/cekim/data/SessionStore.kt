package com.elfali.cekim.data

import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class SessionSummary(
    val id: String,
    val dir: File,
    val label: String,
    val photos: Int,
    val bytes: Long,
    val dominant: String?,
    val doneSteps: Int,
    val finished: Boolean,
)

/**
 * Sessions live in the app's own storage (removed with the app, no permission needed). Nothing leaves the
 * phone unless the user shares a zip or saves it to Downloads.
 */
class SessionStore(context: Context) {
    private val app = context.applicationContext
    val root: File = File(app.getExternalFilesDir(null) ?: app.filesDir, "oturumlar").apply { mkdirs() }
    private val shareDir = File(app.cacheDir, "paylasim")

    fun newSessionDir(now: Long = System.currentTimeMillis()): File {
        var id = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date(now))
        var dir = File(root, id)
        var n = 2
        while (dir.exists()) { dir = File(root, "$id-$n"); n++ }
        id = dir.name
        dir.mkdirs()
        return dir
    }

    fun writeMetadata(dir: File, json: JSONObject) {
        val tmp = File(dir, "metadata.json.tmp")
        tmp.writeText(json.toString(1))
        tmp.renameTo(File(dir, "metadata.json"))
    }

    private fun readMetadata(dir: File): JSONObject? =
        runCatching { JSONObject(File(dir, "metadata.json").readText()) }.getOrNull()

    fun list(): List<SessionSummary> = (root.listFiles { f -> f.isDirectory } ?: emptyArray())
        .sortedByDescending { it.name }
        .map { dir ->
            val meta = readMetadata(dir)
            val steps = meta?.optJSONArray("adimlar")
            var done = 0
            if (steps != null) for (i in 0 until steps.length()) if (steps.getJSONObject(i).optString("durum") == "tamam") done++
            val files = dir.listFiles() ?: emptyArray()
            SessionSummary(
                id = dir.name,
                dir = dir,
                label = label(dir.name),
                photos = files.count { it.name.endsWith(".jpg") },
                bytes = files.sumOf { it.length() },
                dominant = meta?.optJSONObject("kullanici")?.optString("baskin_el"),
                doneSteps = done,
                finished = meta?.optBoolean("bitti") ?: false,
            )
        }

    private fun label(id: String): String = runCatching {
        val d = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).parse(id.take(15))!!
        SimpleDateFormat("d MMMM yyyy, HH:mm", Locale.forLanguageTag("tr")).format(d)
    }.getOrDefault(id)

    fun delete(dir: File) {
        if (dir.parentFile == root) dir.deleteRecursively()
    }

    /**
     * Files to send. [light]: only the sharpest frames (three of the main palm shot, one of every other step),
     * as metadata.json records them; otherwise every frame.
     */
    fun filesFor(dir: File, light: Boolean): List<File> {
        val all = (dir.listFiles() ?: emptyArray()).filter { it.isFile && !it.name.endsWith(".tmp") }
        if (!light) return all.sortedBy { it.name }
        val keep = mutableSetOf("metadata.json")
        val steps = readMetadata(dir)?.optJSONArray("adimlar")
        if (steps == null) return all.sortedBy { it.name }
        for (i in 0 until steps.length()) {
            val st = steps.getJSONObject(i)
            val shots = st.optJSONArray("kareler") ?: continue
            val ranked = (0 until shots.length()).map { shots.getJSONObject(it) }.sortedByDescending {
                it.optJSONObject("foto")?.optJSONObject("avuc")?.optDouble("netlik", 0.0) ?: 0.0
            }
            val n = if (st.optString("tur") == "palm") 3 else 1
            ranked.take(n).forEach { keep += it.optString("dosya") }
        }
        return all.filter { it.name in keep }.sortedBy { it.name }
    }

    fun sizeOf(files: List<File>) = files.sumOf { it.length() }

    fun zip(dir: File, light: Boolean): File {
        shareDir.mkdirs()
        shareDir.listFiles()?.forEach { it.delete() }
        val out = File(shareDir, "el-cekim-${dir.name}${if (light) "-hafif" else ""}.zip")
        ZipOutputStream(out.outputStream().buffered()).use { zos ->
            zos.setLevel(1)
            for (f in filesFor(dir, light)) {
                zos.putNextEntry(ZipEntry("${dir.name}/${f.name}").apply { time = f.lastModified() })
                f.inputStream().use { it.copyTo(zos) }
                zos.closeEntry()
            }
        }
        return out
    }

    fun shareIntent(zip: File): Intent {
        val uri = FileProvider.getUriForFile(app, "${app.packageName}.dosyalar", zip)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "application/zip"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, zip.name)
            clipData = ClipData.newRawUri(zip.name, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(send, "El fotoğraflarını gönder")
    }

    val canSaveToDownloads: Boolean get() = Build.VERSION.SDK_INT >= 29

    /** Copies the zip to Downloads/ElCekim. Android 10 and later. */
    fun saveToDownloads(zip: File): Boolean {
        if (Build.VERSION.SDK_INT < 29) return false
        val resolver = app.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, zip.name)
            put(MediaStore.Downloads.MIME_TYPE, "application/zip")
            put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/ElCekim")
            put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return false
        return try {
            resolver.openOutputStream(uri)?.use { out -> zip.inputStream().use { it.copyTo(out) } } ?: return false
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            true
        } catch (e: Exception) {
            resolver.delete(uri, null, null)
            false
        }
    }
}
