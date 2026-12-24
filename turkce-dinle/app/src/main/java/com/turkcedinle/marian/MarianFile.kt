package com.turkcedinle.marian

import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel

/**
 * Mozilla'nın (Firefox'un çeviri özelliğinin) model dosyasını okur. Çevirinin bilgisi,
 * adları "encoder_l1_self_Wq" gibi olan çizelgelerdedir; çoğu 8 bitlik sayılardan oluşur.
 */
class MarianFile(file: File) {
    /** [data]: [rows] x [columns] sayı ve 8 bitlikse ardından ölçeği. */
    private class Table(val eightBit: Boolean, val rows: Int, val columns: Int, val data: ByteBuffer)

    private val tables = HashMap<String, Table>()
    private val settings: String

    init {
        val input = RandomAccessFile(file, "r").use {
            it.channel.map(FileChannel.MapMode.READ_ONLY, 0, it.length())
        }.order(ByteOrder.LITTLE_ENDIAN)
        require(input.long == 1L) { "model dosyası tanınmadı" }
        // Her çizelge için: adının uzunluğu, sayı türü, boyut sayısı, bayt sayısı.
        val headers = List(input.long.toInt()) { List(4) { input.long.toInt() } }
        val names = headers.map { ByteArray(it[0]).also(input::get).decodeToString().trimEnd('\u0000') }
        val shapes = headers.map { header -> List(header[2]) { input.int } }
        val padding = input.long.toInt()
        input.position(input.position() + padding)
        var text = ""
        for ((i, header) in headers.withIndex()) {
            val data = input.slice().order(ByteOrder.LITTLE_ENDIAN)
            data.limit(header[3])
            input.position(input.position() + header[3])
            if (names[i] == "special:model.yml") {
                text = ByteArray(header[3]).also(data::get).decodeToString()
            } else {
                tables[names[i]] = Table(header[1] == INT8, shapes[i].first(), shapes[i].last(), data)
            }
        }
        settings = text
    }

    val heads: Int = setting("transformer-heads")
    val encoderLayers: Int = setting("enc-depth")
    val decoderLayers: Int = setting("dec-depth")

    /** Sözlükteki parça sayısı. */
    val vocabulary: Int = tables.getValue(EMBEDDINGS).rows

    /** Bir parçayı anlatan sayıların adedi. */
    val width: Int = tables.getValue(EMBEDDINGS).columns

    private fun setting(name: String): Int =
        Regex("^$name: (\\d+)", RegexOption.MULTILINE).find(settings)?.groupValues?.get(1)?.toInt()
            ?: error("model ayarı yok: $name")

    /** Bir matrisin sırayla yazılmış hâli ve ölçeği: gerçek değer = sayı * [scale]. */
    class Matrix(val rows: Int, val columns: Int, val scale: Float, val values: () -> ByteArray)

    /** Girdinin çarpılacağı matris. Dosyada sütun sütun durur, burada satır satır verilir. */
    fun weights(name: String): Matrix {
        val table = tables.getValue(name)
        return Matrix(table.rows, table.columns, table.scale()) { table.flipped(table.columns, table.rows) }
    }

    /** Sözlükteki parçaların anlamları; dosyada zaten satır satır durur. */
    fun embeddings(): Matrix {
        val table = tables.getValue(EMBEDDINGS)
        return Matrix(table.rows, table.columns, table.scale()) { table.plain() }
    }

    /** Anlamdan parçaya dönmek için aynı matrisin devriği. */
    fun flippedEmbeddings(): Matrix {
        val table = tables.getValue(EMBEDDINGS)
        return Matrix(table.columns, table.rows, table.scale()) { table.flipped(table.rows, table.columns) }
    }

    /** Tek satırlık gerçek sayılar. */
    fun vector(name: String): FloatArray {
        val table = tables.getValue(name)
        require(!table.eightBit) { name }
        return FloatArray(table.rows * table.columns).also { table.data.asReadOnlyBuffer().order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer().get(it) }
    }

    private fun Table.scale(): Float {
        require(eightBit) { "8 bitlik değil" }
        return 1 / data.getFloat(rows * columns)
    }

    private fun Table.plain() = ByteArray(rows * columns).also { data.duplicate().get(it) }

    /** Dosyadaki [down] x [across] sayıyı satırla sütunu değiştirerek verir. */
    private fun Table.flipped(down: Int, across: Int): ByteArray {
        val from = plain()
        val to = ByteArray(from.size)
        for (y in 0 until down) {
            val row = y * across
            for (x in 0 until across) to[x * down + y] = from[row + x]
        }
        return to
    }

    private companion object {
        const val EMBEDDINGS = "Wemb"
        const val INT8 = 0x4101
    }
}
