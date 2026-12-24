package com.turkcedinle.marian

import com.turkcedinle.core.Downloader
import java.io.File
import java.util.zip.GZIPInputStream

/** İnen dil paketlerini telefonun çalıştıracağı biçimde [root]'ta saklar. */
class LanguagePacks(private val root: File) {
    fun folder(pack: LanguagePack) = File(root, "${pack.from}-${pack.to}")

    /** Klasör ancak her şeyi tamamlanınca bu adı alır. */
    fun has(pack: LanguagePack): Boolean = folder(pack).isDirectory

    /** Paketi indirecek olan; yarım kalan indirme kaldığı yerden sürer. */
    fun downloader(pack: LanguagePack, onProgress: (Downloader.Progress) -> Unit) =
        Downloader(pack.url, pack.parts, downloads(pack), onProgress)

    /** İnen dosyaları açar, dönüştürür ve paketi kullanıma koyar. */
    fun install(pack: LanguagePack) {
        val downloads = downloads(pack)
        val fresh = File(root, "${pack.from}-${pack.to}.hazirlanan")
        fresh.deleteRecursively()
        fresh.mkdirs()
        unzip(File(downloads, pack.vocabulary.name), File(fresh, Marian.VOCABULARY))
        val model = File(downloads, "model.bin")
        unzip(File(downloads, pack.model.name), model)
        MarianConverter(MarianFile(model)).convert(fresh)
        Marian(fresh).use { check(it.translate(".").length < 50) { "paket çalışmıyor" } }
        check(fresh.renameTo(folder(pack))) { "paket yerine konamadı" }
        downloads.deleteRecursively()
    }

    fun open(pack: LanguagePack) = Marian(folder(pack))

    private fun downloads(pack: LanguagePack) = File(root, "${pack.from}-${pack.to}.inen")

    private fun unzip(from: File, to: File) {
        GZIPInputStream(from.inputStream().buffered()).use { input -> to.outputStream().use(input::copyTo) }
    }
}
