package com.turkcedinle

/**
 * Telefonda ses çaldığı hâlde bize hep sessizlik geliyorsa, çalan uygulama sesinin
 * alınmasına izin vermiyordur. Kullanıcı boşuna beklemesin diye bunu fark eder.
 */
class BlockedDetector(private val limitChunks: Int = 80) {
    private var suspicious = 0

    /** Her 100 ms'de bir çağrılır. */
    fun update(silent: Boolean, othersPlaying: Boolean): Boolean {
        suspicious = if (silent && othersPlaying) suspicious + 1 else 0
        return suspicious >= limitChunks
    }
}
