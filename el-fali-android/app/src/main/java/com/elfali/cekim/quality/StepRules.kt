package com.elfali.cekim.quality

enum class StepKind {
    PALM, PALM_LIGHT2, PERCUSSION, THUMB_SIDE, BACK, NATURAL, FLEX;

    val isSideView get() = this == PERCUSSION || this == THUMB_SIDE
}

/** A problem with the current frame. Blocking issues stop the automatic shutter; the others are hints. */
data class Issue(val code: String, val message: String, val blocking: Boolean = true)

object StepRules {
    const val TILT_MAX = 30f
    const val TILT_HINT = 18f
    const val SIDE_TILT_MIN = 50f
    const val STRAIGHT = 0.88f
    const val MIN_MARGIN = 0.015f
    const val MEAN_MIN = 70f
    const val MEAN_MAX = 225f
    const val CLIP_MAX = 0.02f
    /** Light gradients weaker than this (grey levels per palm radius) have no usable direction. */
    const val LIGHT_MIN_STRENGTH = 3f
    const val LIGHT_MIN_TURN = 45f

    fun minFill(kind: StepKind) = when (kind) {
        StepKind.PALM, StepKind.PALM_LIGHT2, StepKind.FLEX -> 0.65f
        StepKind.BACK -> 0.55f
        StepKind.NATURAL -> 0.50f
        StepKind.PERCUSSION, StepKind.THUMB_SIDE -> 0.45f
    }

    /**
     * Issues in priority order: the first one is what the user should fix next.
     * [referenceLight]: palm light of the first palm shot, so the second-light shot can insist on a new direction.
     */
    fun evaluate(kind: StepKind, expected: Hand, pose: HandPose?, roi: RoiStats?, referenceLight: RoiStats? = null): List<Issue> {
        val out = mutableListOf<Issue>()
        if (pose == null) {
            out += if (kind.isSideView) Issue("el_yok", "El algılanmadı. Yandan bakışta bu olabilir: el kadrajda ve netse \"Elle çek\"e basın.")
            else Issue("el_yok", "El görünmüyor. ${expected.tr} elinizi kadraja getirin.")
            return out
        }

        val facing = HandGeometry.palmFacing(pose, expected)
        when (kind) {
            StepKind.PALM, StepKind.PALM_LIGHT2, StepKind.FLEX, StepKind.NATURAL ->
                if (!facing) out += Issue("avuc_degil", "Avuç içi görünmüyor ya da öbür el: ${expected.tr} elinizin AVUCUNU gösterin.")
            StepKind.BACK ->
                if (facing) out += Issue("sirt_degil", "El sırtı görünmüyor: ${expected.tr} elinizi çevirin, el sırtı kameraya baksın.")
            else -> {}
        }

        val cov = HandGeometry.coverage(pose, MIN_MARGIN)
        if (cov.cut.isNotEmpty()) {
            val parts = cov.cut.joinToString(", ") { it.tr }
            out += Issue("kesik", "Kadrajdan taşıyor: $parts. Telefonu biraz uzaklaştırın ya da eli ortalayın.")
        } else if (cov.fill < minFill(kind)) {
            out += Issue("kucuk", "El küçük kalıyor: telefonu biraz yaklaştırın.")
        }

        val tilt = HandGeometry.tiltDeg(pose)
        when (kind) {
            StepKind.PALM, StepKind.PALM_LIGHT2, StepKind.BACK ->
                if (tilt > TILT_MAX) out += Issue("egik", "El eğik duruyor: avucu telefona paralel tutun.")
                else if (tilt > TILT_HINT) out += Issue("egik_hafif", "Avucu telefona biraz daha paralel tutun.", blocking = false)
            StepKind.PERCUSSION ->
                if (tilt < SIDE_TILT_MIN) out += Issue("yan_degil", "Elinizi yan çevirin: serçe parmak tarafı kameraya baksın.")
            StepKind.THUMB_SIDE ->
                if (tilt < SIDE_TILT_MIN) out += Issue("yan_degil", "Elinizi yan çevirin: başparmak tarafı kameraya baksın.")
            else -> {}
        }

        if (kind == StepKind.PALM || kind == StepKind.PALM_LIGHT2 || kind == StepKind.BACK) {
            if (HandGeometry.straightFingerCount(pose, STRAIGHT) < 3) out += Issue("parmak", "Parmaklarınızı düz uzatın.")
        }

        if (roi != null && !kind.isSideView) {
            if (roi.mean < MEAN_MIN) out += Issue("karanlik", "Işık az: daha aydınlık bir yere geçin (flaş kullanmayın).")
            else if (roi.mean > MEAN_MAX || roi.clippedHigh > CLIP_MAX) out += Issue("parlama", "Avuçta parlama var: doğrudan güneş ya da lamba ışığından kaçının.")
        }
        if (kind == StepKind.PALM_LIGHT2 && roi != null && referenceLight != null &&
            roi.lightStrength >= LIGHT_MIN_STRENGTH && referenceLight.lightStrength >= LIGHT_MIN_STRENGTH &&
            lightDifferenceDeg(roi, referenceLight) < LIGHT_MIN_TURN
        ) {
            out += Issue("isik_ayni", "Işık hâlâ ilk çekimdeki yönden geliyor: ışığa göre kendinizi çeyrek tur çevirin.")
        }
        return out
    }

    fun blocking(issues: List<Issue>) = issues.any { it.blocking }

    /** Smallest angle between two light directions, degrees (0..180). */
    fun lightDifferenceDeg(a: RoiStats, b: RoiStats): Float {
        val d = Math.abs(a.lightAngleDeg - b.lightAngleDeg) % 360f
        return if (d > 180f) 360f - d else d
    }
}
