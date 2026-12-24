package com.turkcedinle

import com.turkcedinle.core.VideoLink
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VideoLinkTest {

    private fun id(text: String) = VideoLink.find(text)?.id
    private fun start(text: String) = VideoLink.find(text)?.start

    @Test
    fun `her tür YouTube linki tanınır`() {
        for (link in listOf(
            "https://youtu.be/arj7oStGLkU?si=AbC_123-xyz",
            "https://www.youtube.com/watch?v=arj7oStGLkU",
            "https://m.youtube.com/watch?app=desktop&v=arj7oStGLkU&list=PL123",
            "youtube.com/watch?v=arj7oStGLkU#t=30",
            "https://youtube.com/shorts/arj7oStGLkU?si=abc",
            "https://www.youtube.com/live/arj7oStGLkU?feature=share",
            "https://www.youtube.com/embed/arj7oStGLkU",
            "https://music.youtube.com/watch?v=arj7oStGLkU&si=x",
            "HTTPS://YOUTU.BE/arj7oStGLkU",
        )) assertEquals(link, "arj7oStGLkU", id(link))
    }

    @Test
    fun `dikey videolar ayırt edilir`() {
        assertEquals(true, VideoLink.find("https://youtube.com/shorts/arj7oStGLkU?si=abc")?.tall)
        assertEquals(false, VideoLink.find("https://youtu.be/arj7oStGLkU?si=abc")?.tall)
    }

    @Test
    fun `yazının içindeki link bulunur`() {
        assertEquals("arj7oStGLkU", id("Şu videoya bak: https://youtu.be/arj7oStGLkU çok iyi"))
        assertEquals("a-b_c-d_e-f", id("\"Başlık\"\nhttps://youtu.be/a-b_c-d_e-f"))
    }

    @Test
    fun `video olmayan yazılar tanınmaz`() {
        for (text in listOf(
            "", "merhaba", "https://www.google.com", "https://www.youtube.com/@kanal",
            "https://www.youtube.com/playlist?list=PLabcdefghijk", "https://youtu.be/kisa",
            "https://www.youtube.com/watch?v=arj7oStGLkUfazla",
        )) assertNull(text, VideoLink.find(text))
    }

    @Test
    fun `başlangıç zamanı okunur`() {
        assertEquals(0, start("https://youtu.be/arj7oStGLkU?si=abc"))
        assertEquals(90, start("https://youtu.be/arj7oStGLkU?si=abc&t=90"))
        assertEquals(90, start("https://youtu.be/arj7oStGLkU?t=90s"))
        assertEquals(3723, start("https://www.youtube.com/watch?v=arj7oStGLkU&t=1h2m3s"))
        assertEquals(120, start("https://www.youtube.com/watch?v=arj7oStGLkU&t=2m"))
        assertEquals(45, start("https://www.youtube.com/watch?t=45&v=arj7oStGLkU"))
        assertEquals(12, start("https://www.youtube.com/embed/arj7oStGLkU?start=12"))
    }
}
