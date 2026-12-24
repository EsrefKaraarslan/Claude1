package com.turkcedinle

import com.turkcedinle.core.PauseFinder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

class PauseFinderTest {
    private val finder = PauseFinder()
    private var atMs = 5_000L

    /** [ms] boyunca [level] yüksekliğinde ses verir. */
    private fun sound(ms: Int, level: Int) {
        repeat(ms / 100) {
            finder.add(ShortArray(1_600) { i -> (level * sin(2 * PI * 200 * i / 16_000)).toInt().toShort() }, atMs)
            atMs += 100
        }
    }

    @Test
    fun `iki söz arasındaki sessizlik bulunur`() {
        sound(1_000, 8_000)
        sound(500, 100)
        assertEquals(6_000L, finder.quietSinceMs)
        sound(1_000, 8_000)
        assertEquals(null, finder.quietSinceMs)
        // Tanıyıcı son kelimeyi sessizliğin içinde, sıradakini sessizlik bittikten sonra verir.
        assertEquals(500, finder.between(6_150, 6_600))
        assertEquals("sessizlik iki kelimenin arasında değil", 0, finder.between(6_700, 7_300))
    }

    @Test
    fun `arkada müzik varken sessizlik uydurulmaz`() {
        sound(1_000, 8_000)
        sound(500, 2_000)
        sound(1_000, 8_000)
        assertEquals(0, finder.between(5_900, 6_600))
    }

    @Test
    fun `videonun sesi kısılınca konuşma sessizlik sanılmaz`() {
        sound(2_000, 10_000)
        sound(3_000, 2_000)
        assertEquals(null, finder.quietSinceMs)
        assertEquals(0, finder.between(6_000, atMs))
    }

    @Test
    fun `tam sessizlikte başlayınca da çalışır`() {
        sound(500, 0)
        assertEquals(5_000L, finder.quietSinceMs)
        sound(200, 6_000)
        assertTrue(finder.between(4_000, 5_600) in 480..520)
    }
}
