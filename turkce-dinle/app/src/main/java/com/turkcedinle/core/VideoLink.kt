package com.turkcedinle.core

/** Paylaşılan ya da yapıştırılan yazının içindeki YouTube videosu. [start] saniye, [tall] dikey video (Shorts). */
data class VideoLink(val id: String, val start: Int = 0, val tall: Boolean = false) {
    companion object {
        private val VIDEO = Regex(
            """(?:youtu\.be/|youtube(?:-nocookie)?\.com/(?:(?:shorts|live|embed|v)/|watch\?(?:[^\s#]*&)?v=))""" +
                """([A-Za-z0-9_-]{11})(?![A-Za-z0-9_-])([^\s]*)""",
            RegexOption.IGNORE_CASE,
        )
        private val TIME = Regex("""[?&#](?:t|start)=(?:(\d{1,3})h)?(?:(\d{1,4})m(?!s))?(?:(\d{1,6})s?)?(?=$|[&#])""")

        fun find(text: String): VideoLink? {
            val match = VIDEO.find(text) ?: return null
            // "t=" adresin v= bölümünden önce de gelebilir.
            val url = text.substring(match.range.first, match.range.last + 1)
            val time = TIME.find(url)?.groupValues?.drop(1)?.map { it.toIntOrNull() ?: 0 } ?: listOf(0, 0, 0)
            return VideoLink(
                id = match.groupValues[1],
                start = time[0] * 3600 + time[1] * 60 + time[2],
                tall = url.contains("/shorts/", ignoreCase = true),
            )
        }
    }
}
