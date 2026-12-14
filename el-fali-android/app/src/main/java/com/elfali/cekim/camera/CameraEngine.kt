package com.elfali.cekim.camera

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraMetadata
import android.hardware.camera2.CaptureRequest
import android.os.SystemClock
import android.util.Log
import android.util.Size
import androidx.camera.camera2.interop.camera2Interop
import androidx.camera.camera2.interop.cameraCharacteristics
import androidx.camera.camera2.interop.cameraId
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.elfali.cekim.quality.HandGeometry
import com.elfali.cekim.quality.HandPose
import com.elfali.cekim.quality.RoiStats
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeout
import java.io.Closeable
import java.io.File
import java.util.concurrent.Executors
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** What the live analysis saw in one camera frame (upright, about 640×480). */
data class LiveFrame(
    val tMs: Long,
    val pose: HandPose?,
    val roi: RoiStats?,
    val width: Int,
    val height: Int,
    val trackerAvailable: Boolean,
)

suspend fun <T> ListenableFuture<T>.await(): T = suspendCancellableCoroutine { c ->
    addListener({
        try { c.resume(get()) } catch (e: Exception) { c.resumeWithException(e.cause ?: e) }
    }, Runnable::run)
}

/**
 * Rear camera with three streams: preview, a small analysis stream for MediaPipe, and full-quality stills.
 * Noise reduction and edge sharpening are turned down where the phone allows it: both smear or fake fine creases.
 */
class CameraEngine(context: Context) : Closeable {
    private val app = context.applicationContext
    private val analysisExecutor = Executors.newSingleThreadExecutor()
    private var tracker: HandTracker? = null

    private val _frames = MutableStateFlow<LiveFrame?>(null)
    val frames: StateFlow<LiveFrame?> = _frames

    private val _maxZoom = MutableStateFlow(1f)
    val maxZoom: StateFlow<Float> = _maxZoom
    private val _zoom = MutableStateFlow(1f)
    val zoom: StateFlow<Float> = _zoom

    private var provider: ProcessCameraProvider? = null
    private var camera: Camera? = null
    private var capture: ImageCapture? = null
    private var analysis: ImageAnalysis? = null
    private var previewView: PreviewView? = null
    private var boundOwner: LifecycleOwner? = null

    /** Camera facts for the session's metadata. */
    val info = linkedMapOf<String, Any?>()

    fun bind(owner: LifecycleOwner, view: PreviewView, onError: (String) -> Unit) {
        previewView = view
        val future = ProcessCameraProvider.getInstance(app)
        future.addListener({
            try {
                val p = future.get()
                provider = p
                bindUseCases(p, owner, view)
            } catch (e: Exception) {
                Log.e(TAG, "Camera bind failed", e)
                onError("Kamera açılamadı: ${e.message}")
            }
        }, ContextCompat.getMainExecutor(app))
    }

    private fun bindUseCases(p: ProcessCameraProvider, owner: LifecycleOwner, view: PreviewView) {
        val selector = CameraSelector.DEFAULT_BACK_CAMERA
        val camInfo = p.availableCameraInfos.firstOrNull { selector.filter(listOf(it)).isNotEmpty() }
        val chars: CameraCharacteristics? = camInfo?.let { runCatching { it.cameraCharacteristics }.getOrNull() }

        val nrModes = chars?.get(CameraCharacteristics.NOISE_REDUCTION_AVAILABLE_NOISE_REDUCTION_MODES)
        val edgeModes = chars?.get(CameraCharacteristics.EDGE_AVAILABLE_EDGE_MODES)
        val nr = when {
            nrModes == null -> null
            CameraMetadata.NOISE_REDUCTION_MODE_MINIMAL in nrModes -> CameraMetadata.NOISE_REDUCTION_MODE_MINIMAL
            CameraMetadata.NOISE_REDUCTION_MODE_OFF in nrModes -> CameraMetadata.NOISE_REDUCTION_MODE_OFF
            else -> null
        }
        val edge = if (edgeModes != null && CameraMetadata.EDGE_MODE_OFF in edgeModes) CameraMetadata.EDGE_MODE_OFF else null

        val ratio43 = AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY
        val preview = Preview.Builder()
            .setResolutionSelector(ResolutionSelector.Builder().setAspectRatioStrategy(ratio43).build())
            .build()
            .also { it.setSurfaceProvider(view.surfaceProvider) }

        val captureBuilder = ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
            .setFlashMode(ImageCapture.FLASH_MODE_OFF)
            .setJpegQuality(95)
            .setResolutionSelector(
                ResolutionSelector.Builder()
                    .setAspectRatioStrategy(ratio43)
                    .setResolutionStrategy(ResolutionStrategy.HIGHEST_AVAILABLE_STRATEGY)
                    .build(),
            )
        captureBuilder.camera2Interop {
            if (nr != null) setStillCaptureRequestOption(CaptureRequest.NOISE_REDUCTION_MODE, nr)
            if (edge != null) setStillCaptureRequestOption(CaptureRequest.EDGE_MODE, edge)
        }
        val imageCapture = captureBuilder.build()

        val imageAnalysis = ImageAnalysis.Builder()
            .setResolutionSelector(
                ResolutionSelector.Builder()
                    .setAspectRatioStrategy(ratio43)
                    .setResolutionStrategy(
                        ResolutionStrategy(Size(640, 480), ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER),
                    )
                    .build(),
            )
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
            .build()
        imageAnalysis.setAnalyzer(analysisExecutor) { proxy ->
            try {
                analyze(proxy.toBitmap(), proxy.imageInfo.rotationDegrees)
            } catch (e: Exception) {
                Log.w(TAG, "analysis failed", e)
            } finally {
                proxy.close()
            }
        }

        p.unbindAll()
        val cam = p.bindToLifecycle(owner, selector, preview, imageAnalysis, imageCapture)
        camera = cam
        capture = imageCapture
        analysis = imageAnalysis

        // Zoom limits can arrive only after the camera has opened.
        boundOwner = owner
        cam.cameraInfo.zoomState.observe(owner) { zs ->
            if (zs != null && zs.maxZoomRatio != _maxZoom.value) {
                _maxZoom.value = zs.maxZoomRatio
                info["azami_zoom"] = zs.maxZoomRatio
            }
        }
        cam.cameraControl.setZoomRatio(_zoom.value.coerceAtMost(cam.cameraInfo.zoomState.value?.maxZoomRatio ?: 1f))

        info.clear()
        info["kamera_id"] = camInfo?.cameraId
        info["sensor_yonu"] = chars?.get(CameraCharacteristics.SENSOR_ORIENTATION)
        info["odak_uzakliklari_mm"] = chars?.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)?.toList()
        info["sensor_boyutu_mm"] = chars?.get(CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE)?.let { listOf(it.width, it.height) }
        info["sensor_piksel"] = chars?.get(CameraCharacteristics.SENSOR_INFO_PIXEL_ARRAY_SIZE)?.let { listOf(it.width, it.height) }
        info["en_yakin_odak_diopter"] = chars?.get(CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE)
        info["gurultu_azaltma"] = when (nr) {
            CameraMetadata.NOISE_REDUCTION_MODE_MINIMAL -> "minimal"
            CameraMetadata.NOISE_REDUCTION_MODE_OFF -> "kapali"
            else -> "telefonun varsayilani"
        }
        info["kenar_keskinlestirme"] = if (edge != null) "kapali" else "telefonun varsayilani"
        info["jpeg_kalitesi"] = 95
        info["cekim_cozunurlugu"] = imageCapture.resolutionInfo?.resolution?.let { listOf(it.width, it.height) }
        info["analiz_cozunurlugu"] = imageAnalysis.resolutionInfo?.resolution?.let { listOf(it.width, it.height) }
        info["azami_zoom"] = cam.cameraInfo.zoomState.value?.maxZoomRatio
    }

    private fun analyze(src: Bitmap, rotation: Int) {
        val upright = if (rotation != 0) {
            Bitmap.createBitmap(src, 0, 0, src.width, src.height, Matrix().apply { postRotate(rotation.toFloat()) }, false)
        } else src
        val t = tracker ?: HandTracker(app, com.google.mediapipe.tasks.vision.core.RunningMode.VIDEO).also { tracker = it }
        val now = SystemClock.uptimeMillis()
        val pose = t.detectVideo(upright, now)
        val roi = pose?.let { upright.roiStats(HandGeometry.palmPolygon(it)) }
        _frames.value = LiveFrame(now, pose, roi, upright.width, upright.height, t.available)
    }

    fun setZoom(ratio: Float) {
        val r = ratio.coerceIn(1f, _maxZoom.value.coerceAtLeast(1f))
        _zoom.value = r
        camera?.cameraControl?.setZoomRatio(r)
    }

    /** Focus and meter on a point of the upright frame (0..1). Returns whether the phone reported focus. */
    suspend fun focusAt(u: Float, v: Float): Boolean {
        val view = previewView ?: return false
        val cam = camera ?: return false
        if (view.width == 0 || view.height == 0) return false
        val point = view.meteringPointFactory.createPoint(u * view.width, v * view.height)
        val action = FocusMeteringAction.Builder(point, FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE)
            .disableAutoCancel()
            .build()
        return try {
            withTimeout(3000) { cam.cameraControl.startFocusAndMetering(action).await().isFocusSuccessful }
        } catch (e: Exception) {
            Log.w(TAG, "focus failed", e)
            false
        }
    }

    fun cancelFocus() {
        camera?.cameraControl?.cancelFocusAndMetering()
    }

    suspend fun takePicture(file: File) {
        val ic = capture ?: throw IllegalStateException("Kamera hazır değil")
        suspendCancellableCoroutine { c ->
            ic.takePicture(
                ImageCapture.OutputFileOptions.Builder(file).build(),
                ContextCompat.getMainExecutor(app),
                object : ImageCapture.OnImageSavedCallback {
                    override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) { c.resume(Unit) }
                    override fun onError(exception: ImageCaptureException) { c.resumeWithException(exception) }
                },
            )
        }
    }

    fun unbind() {
        boundOwner?.let { o -> camera?.cameraInfo?.zoomState?.removeObservers(o) }
        boundOwner = null
        provider?.unbindAll()
        camera = null
        capture = null
        analysis?.clearAnalyzer()
        analysis = null
        previewView = null
        _frames.value = null
    }

    override fun close() {
        unbind()
        analysisExecutor.execute {
            tracker?.close()
            tracker = null
        }
        analysisExecutor.shutdown()
    }

    companion object { private const val TAG = "CameraEngine" }
}
