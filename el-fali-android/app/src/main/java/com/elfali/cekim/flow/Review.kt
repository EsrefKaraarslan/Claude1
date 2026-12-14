package com.elfali.cekim.flow

import com.elfali.cekim.quality.RoiStats
import com.elfali.cekim.quality.StepKind
import com.elfali.cekim.quality.StepRules

/** What to tell the user about a finished step before they accept it. */
object Review {
    const val SHAKE_RAD_S = 0.35f

    fun notes(c: StepCapture, firstLight: RoiStats?): List<String> {
        val out = mutableListOf<String>()
        val analysed = c.shots.mapNotNull { it.analysis }
        val withHand = analysed.filter { it.pose != null }
        if (withHand.isEmpty() && !c.step.kind.isSideView) {
            out += "Fotoğraflarda el bulunamadı. Tekrar çekmeniz iyi olur."
        }
        val best = c.best
        val a = best?.analysis
        if (a?.pose != null) {
            StepRules.evaluate(c.step.kind, c.step.hand, a.pose, a.roi)
                .filter { it.blocking }
                .forEach { out += "Fotoğrafta: ${it.message}" }
        }
        val gyros = c.shots.mapNotNull { it.gyroPeak }
        if (gyros.isNotEmpty() && gyros.all { it > SHAKE_RAD_S }) {
            out += "Telefon çekim sırasında oynadı; kareler bulanık olabilir."
        }
        if (!c.focusOk && c.step.kind != StepKind.PERCUSSION && c.step.kind != StepKind.THUMB_SIDE) {
            out += "Telefon odaklandığını bildirmedi. Fotoğrafa yakından bakın, net değilse tekrar çekin."
        }
        val roi = best?.analysis?.roi
        if (c.step.kind == StepKind.PALM_LIGHT2 && roi != null && firstLight != null &&
            roi.lightStrength > 3f && firstLight.lightStrength > 3f &&
            StepRules.lightDifferenceDeg(roi, firstLight) < 45f
        ) {
            out += "Işık ilk çekimle neredeyse aynı yönden geliyor. Işığa göre çeyrek tur dönüp tekrar çekmeyi deneyin."
        }
        val flex = c.flex
        if (flex != null && flex.samples.size < 10) {
            out += "Kayıt sırasında avuç yeterince görünmedi; esneklik ölçülemedi. Tekrar deneyin."
        }
        return out
    }
}
