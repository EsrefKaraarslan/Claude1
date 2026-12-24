package com.turkcedinle.core

/** Çeviriyi durduran sorunlar. */
enum class Problem {
    /** Konuşma tanıma dosyaları yok ya da bozuk. */
    MODEL_MISSING,

    /** Telefonda Türkçe konuşan bir ses motoru yok. */
    NO_TURKISH_VOICE,

    /** Videonun dili için gereken çeviri paketi indirilemedi. */
    LANGUAGE_PACK,
    AUDIO,
    LONG_SILENCE,
    UNEXPECTED,
}

class ProblemException(val problem: Problem, cause: Throwable? = null) : Exception(problem.name, cause)
