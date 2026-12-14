package com.elfali.cekim.camera

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.elfali.cekim.quality.HandPose
import com.elfali.cekim.quality.P3
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.core.Delegate
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult
import java.io.Closeable

/**
 * MediaPipe hand landmarks, on the phone. [mode] is VIDEO for the live camera frames and IMAGE for
 * saved photos. Not thread-safe: use one instance from one thread at a time.
 */
class HandTracker(context: Context, private val mode: RunningMode) : Closeable {

    private val landmarker: HandLandmarker? = try {
        val base = BaseOptions.builder()
            .setModelAssetPath("hand_landmarker.task")
            .setDelegate(Delegate.CPU)
            .build()
        val opts = HandLandmarker.HandLandmarkerOptions.builder()
            .setBaseOptions(base)
            .setRunningMode(mode)
            .setNumHands(1)
            .setMinHandDetectionConfidence(0.5f)
            .setMinHandPresenceConfidence(0.5f)
            .setMinTrackingConfidence(0.5f)
            .build()
        HandLandmarker.createFromOptions(context.applicationContext, opts)
    } catch (e: Exception) {
        Log.e(TAG, "Hand landmarker could not start", e)
        null
    }

    val available: Boolean get() = landmarker != null
    private var lastVideoTs = -1L

    /** [bitmap] must be upright. Timestamps must grow. */
    fun detectVideo(bitmap: Bitmap, timestampMs: Long): HandPose? {
        val lm = landmarker ?: return null
        val ts = if (timestampMs <= lastVideoTs) lastVideoTs + 1 else timestampMs
        lastVideoTs = ts
        return try {
            toPose(lm.detectForVideo(BitmapImageBuilder(bitmap).build(), ts), bitmap.width, bitmap.height)
        } catch (e: Exception) {
            Log.w(TAG, "detectForVideo failed", e)
            null
        }
    }

    /** [bitmap] must be upright. */
    fun detectImage(bitmap: Bitmap): HandPose? {
        val lm = landmarker ?: return null
        return try {
            toPose(lm.detect(BitmapImageBuilder(bitmap).build()), bitmap.width, bitmap.height)
        } catch (e: Exception) {
            Log.w(TAG, "detect failed", e)
            null
        }
    }

    private fun toPose(r: HandLandmarkerResult, w: Int, h: Int): HandPose? {
        val img = r.landmarks().firstOrNull() ?: return null
        val world = r.worldLandmarks().firstOrNull() ?: return null
        if (img.size != 21 || world.size != 21) return null
        val cat = r.handedness().firstOrNull()?.firstOrNull()
        return HandPose(
            image = img.map { P3(it.x(), it.y(), it.z()) },
            world = world.map { P3(it.x(), it.y(), it.z()) },
            frameW = w,
            frameH = h,
            mpLabel = cat?.categoryName(),
            mpScore = cat?.score() ?: 0f,
        )
    }

    override fun close() {
        try { landmarker?.close() } catch (_: Exception) {}
    }

    companion object { private const val TAG = "HandTracker" }
}
