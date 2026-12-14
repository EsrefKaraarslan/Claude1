package com.elfali.cekim.flow

import com.elfali.cekim.camera.ShotAnalysis
import com.elfali.cekim.lines.LineResult
import com.elfali.cekim.quality.Hand
import com.elfali.cekim.quality.HandPose
import com.elfali.cekim.quality.Issue
import com.elfali.cekim.quality.RoiStats
import java.io.File

data class UserAnswers(
    val dominant: Hand,
    val age: Int?,
    val firmness: String?,
    val warmth: String?,
    val moisture: String?,
    val note: String?,
)

/** One saved photo with what was measured live at the shutter and afterwards on the file. */
data class ShotRecord(
    val file: File,
    val index: Int,
    val takenAtMs: Long,
    val manual: Boolean,
    val gyroPeak: Float?,
    val livePose: HandPose?,
    val liveRoi: RoiStats?,
    val analysis: ShotAnalysis?,
)

/** Thumb flexibility recording: per frame time, signed tip bend and thumb–index opening. */
data class FlexSample(val tMs: Long, val bendDeg: Float, val openingDeg: Float, val pose: HandPose)

data class FlexResult(val samples: List<FlexSample>) {
    /** Largest backward bend of the thumb tip, degrees (0 if it never bent back). */
    val maxBackBendDeg: Float get() = samples.maxOfOrNull { (-it.bendDeg).coerceAtLeast(0f) } ?: 0f
    val maxOpeningDeg: Float get() = samples.maxOfOrNull { it.openingDeg } ?: 0f
}

data class StepCapture(
    val step: StepDef,
    val shots: List<ShotRecord>,
    val issuesAtShutter: List<Issue>,
    val focusOk: Boolean,
    val auto: Boolean,
    val flex: FlexResult?,
    /** Automatic palm-line detection on [best], for palm steps (null until it has run, or not applicable). */
    val lines: LineResult? = null,
) {
    /** Sharpest shot that has a measured palm, else the first. */
    val best: ShotRecord? get() = shots.filter { it.analysis?.roi != null }.maxByOrNull { it.analysis!!.roi!!.sharpness } ?: shots.firstOrNull()
}

enum class StepStatus(val tag: String) { DONE("tamam"), SKIPPED("atlandi") }

data class StepResult(val step: StepDef, val status: StepStatus, val capture: StepCapture?, val finishedAtMs: Long)
