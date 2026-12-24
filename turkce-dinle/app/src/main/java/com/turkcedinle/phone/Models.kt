package com.turkcedinle.phone

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import com.turkcedinle.BuildConfig
import com.turkcedinle.Settings
import com.turkcedinle.core.Part
import com.turkcedinle.marian.LanguagePack
import com.turkcedinle.marian.LanguagePacks
import kotlinx.coroutines.flow.MutableStateFlow
import java.io.File

/** Telefona inen modeller (konuşma tanıma ve çeviri): nerede dururlar, hazırlar mı. */
class Models(private val context: Context) {
    private val settings = Settings(context)

    val folder = File(context.noBackupFilesDir, FOLDER)
    val parts = Part.parse(BuildConfig.MODEL_PARTS)

    /** Dil paketleri. Türkçe olan kurulumda, ötekiler gerektikçe iner. */
    val packs = LanguagePacks(File(context.noBackupFilesDir, PACKS))

    /** Kurulumda inecek her şey. */
    val totalBytes = parts.sumOf { it.bytes } + LanguagePack.ENGLISH_TO_TURKISH.bytes

    val installed: Boolean
        get() = settings.threads > 0 && parts.all { File(folder, it.name).length() == it.bytes } &&
            packs.has(LanguagePack.ENGLISH_TO_TURKISH)

    /**
     * Konuşma tanıma tek başına 1 GB tutar; 4 GB'tan az belleği olan telefonda yer kalmayabilir.
     * Android 17, 4 GB'lık telefonda da arka plandaki uygulamaya en çok 1 GB veriyor.
     */
    fun memoryIsLow(): Boolean {
        val memory = ActivityManager.MemoryInfo()
        context.getSystemService(ActivityManager::class.java).getMemoryInfo(memory)
        return memory.totalMem < if (Build.VERSION.SDK_INT >= 37) ENOUGH_MEMORY_17 else ENOUGH_MEMORY
    }

    /** Kurulumun hâli; ekran bunu izler. */
    sealed interface Setup {
        data object Needed : Setup
        data class Downloading(val done: Long, val total: Long, val offline: Boolean) : Setup
        data object Tuning : Setup
        data object Ready : Setup
        data class Failed(val reason: Reason) : Setup
    }

    enum class Reason { NO_SPACE, DOWNLOAD, BROKEN }

    companion object {
        private const val FOLDER = "konusma-1"
        private const val PACKS = "ceviri-1"

        /** Bir saniyelik sesi işlemek bundan uzun sürüyorsa telefon hızlı konuşmaya yetişemeyebilir. */
        const val SLOW_LOAD = 0.75f

        /** 4 GB'lık telefonlar bunun biraz üstünü bildirir. */
        private const val ENOUGH_MEMORY = 3_300_000_000L

        /** Sınırın 2 GB'a çıktığı yer: source.android.com/docs/core/perf/memory-limiter */
        private const val ENOUGH_MEMORY_17 = 4_800L * 1024 * 1024

        val setup = MutableStateFlow<Setup>(Setup.Needed)
    }
}
