package com.elfali.cekim.flow

import com.elfali.cekim.quality.Hand
import com.elfali.cekim.quality.StepKind

/** One guided shot of one hand. */
data class StepDef(
    val hand: Hand,
    val kind: StepKind,
    val title: String,
    val instruction: String,
    val why: String,
    val shots: Int,
    val optional: Boolean,
) {
    /** Used in file names and metadata, e.g. "sag_avuc". */
    val id: String get() = "${hand.fileTag}_${kindTag(kind)}"

    companion object {
        fun kindTag(k: StepKind) = when (k) {
            StepKind.PALM -> "avuc"
            StepKind.PALM_LIGHT2 -> "avuc_isik2"
            StepKind.PERCUSSION -> "dis_kenar"
            StepKind.THUMB_SIDE -> "basparmak_yani"
            StepKind.BACK -> "sirt"
            StepKind.NATURAL -> "dogal"
            StepKind.FLEX -> "esneklik"
        }
    }
}

object Steps {
    /** Dominant hand first: it carries the most weight in a reading. */
    fun forSession(dominant: Hand): List<StepDef> = forHand(dominant) + forHand(dominant.other)

    fun forHand(h: Hand): List<StepDef> {
        val el = "${h.tr} el"
        return listOf(
            StepDef(
                h, StepKind.PALM, "$el · Avuç içi",
                "${h.tr} elinizin avucunu kameraya düz tutun. Parmaklar düz ve hafif aralık olsun; " +
                    "parmak uçları, başparmak ve bilekteki çizgiler kadraja girsin. Telefonu avucunuza paralel tutun.",
                "Bütün çizgiler bu kareden okunur. Birkaç kare art arda çekilir, sonra birleştirilir.",
                shots = 5, optional = false,
            ),
            StepDef(
                h, StepKind.PALM_LIGHT2, "$el · Avuç içi, ikinci ışık",
                "Aynı çekim, ışık bu kez başka yönden gelsin: Işığa göre kendinizi çeyrek tur (90°) çevirin. " +
                    "Avuç yine düz ve kameraya paralel.",
                "Işığın geldiği yön değişince farklı çizgiler belirginleşir. İki ışıkla çekilen kareler ince çizgileri ayırmaya yarar.",
                shots = 3, optional = true,
            ),
            StepDef(
                h, StepKind.PERCUSSION, "$el · Dış kenar",
                "Elinizi yan çevirin: Serçe parmak tarafı (avucun dış kenarı) kameraya baksın. Parmaklar düz.",
                "Kalp çizgisinin ve kenardaki kısa çizgilerin (evlilik çizgileri) kenara nasıl döndüğü buradan görülür.",
                shots = 3, optional = true,
            ),
            StepDef(
                h, StepKind.THUMB_SIDE, "$el · Başparmak tarafı",
                "Elinizi öbür yana çevirin: Başparmak tarafı kameraya baksın.",
                "Başparmağın boğumları, açısı ve hayat çizgisinin başladığı yer buradan görülür.",
                shots = 2, optional = true,
            ),
            StepDef(
                h, StepKind.BACK, "$el · El sırtı",
                "Elinizi çevirin: El sırtı kameraya baksın, parmaklar düz ve hafif aralık.",
                "Tırnakların biçimi, parmak boğumları ve parmak uzunlukları için.",
                shots = 2, optional = true,
            ),
            StepDef(
                h, StepKind.NATURAL, "$el · Doğal duruş",
                "Avucunuz kameraya dönük, ama parmakları düzeltmeye çalışmayın: Elinizi silkeleyin ve kendiliğinden açıldığı gibi tutun.",
                "Parmakların kendiliğinden ne kadar aralandığı da okunan bir işarettir.",
                shots = 2, optional = true,
            ),
            StepDef(
                h, StepKind.FLEX, "$el · Başparmak esnekliği",
                "Avucunuz kameraya dönükken \"Başla\"ya basın ve başparmağınızın ucunu geriye doğru zorlamadan olabildiğince esnetin. 4 saniye tutun.",
                "Başparmağın geriye esneyip esnemediği karakter okumasında kullanılır.",
                shots = 2, optional = true,
            ),
        )
    }
}
