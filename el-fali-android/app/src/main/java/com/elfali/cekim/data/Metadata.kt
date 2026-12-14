package com.elfali.cekim.data

import android.os.Build
import com.elfali.cekim.flow.FlexResult
import com.elfali.cekim.flow.ShotRecord
import com.elfali.cekim.flow.StepDef
import com.elfali.cekim.flow.StepResult
import com.elfali.cekim.flow.UserAnswers
import com.elfali.cekim.lines.LineResult
import com.elfali.cekim.quality.HandGeometry
import com.elfali.cekim.quality.HandPose
import com.elfali.cekim.quality.P3
import com.elfali.cekim.quality.RoiStats
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** Builds the session's metadata.json. Keys are Turkish, ASCII only, so any tool can read them. */
object Metadata {
    const val FORMAT = "el-cekim/1"

    private val iso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.US).apply { timeZone = TimeZone.getDefault() }
    fun time(ms: Long): String = iso.format(Date(ms))

    private fun r(v: Float, d: Int = 4): Double = if (v.isNaN() || v.isInfinite()) 0.0 else Math.round(v.toDouble() * Math.pow(10.0, d.toDouble())) / Math.pow(10.0, d.toDouble())

    private fun points(ps: List<P3>, d: Int) = JSONArray().apply { ps.forEach { put(JSONArray().put(r(it.x, d)).put(r(it.y, d)).put(r(it.z, d))) } }

    private fun any(v: Any?): Any? = when (v) {
        null -> JSONObject.NULL
        is Float -> r(v)
        is FloatArray -> JSONArray().apply { v.forEach { put(r(it)) } }
        is List<*> -> JSONArray().apply { v.forEach { put(any(it)) } }
        else -> v
    }

    fun roi(s: RoiStats?, sample: Int? = null): Any = if (s == null) JSONObject.NULL else JSONObject().apply {
        put("piksel", s.pixels)
        put("ortalama_parlaklik", r(s.mean, 2))
        put("patlak_oran", r(s.clippedHigh))
        put("kapkara_oran", r(s.clippedLow))
        put("netlik", r(s.sharpness, 2))
        put("isik_x", r(s.lightX, 3))
        put("isik_y", r(s.lightY, 3))
        put("isik_acisi_derece", r(s.lightAngleDeg, 1))
        put("isik_gucu", r(s.lightStrength, 3))
        if (sample != null) put("ornekleme", sample)
    }

    fun pose(p: HandPose?): Any = if (p == null) JSONObject.NULL else JSONObject().apply {
        put("goruntu_genislik", p.frameW)
        put("goruntu_yukseklik", p.frameH)
        put("noktalar", points(p.image, 5))
        put("dunya_noktalari_m", points(p.world, 5))
        put("mediapipe_el", p.mpLabel ?: JSONObject.NULL)
        put("mediapipe_skor", r(p.mpScore, 3))
        put("egim_derece", r(HandGeometry.tiltDeg(p), 1))
        put("parmak_duzlugu", JSONArray().apply { (0..3).forEach { put(r(HandGeometry.straightness(p, it), 3)) } })
        put("parmak_aralik_acilari", JSONArray().apply { HandGeometry.fingerGapsDeg(p).forEach { put(r(it, 1)) } })
        put("kadraj_doluluk", r(HandGeometry.coverage(p).fill, 3))
        put("kesik_bolgeler", JSONArray().apply { HandGeometry.coverage(p).cut.forEach { put(it.name.lowercase()) } })
    }

    fun shot(s: ShotRecord): JSONObject = JSONObject().apply {
        put("dosya", s.file.name)
        put("sira", s.index)
        put("zaman", time(s.takenAtMs))
        put("elle_cekildi", s.manual)
        put("jiroskop_tepe_rad_s", s.gyroPeak?.let { r(it, 3) } ?: JSONObject.NULL)
        put("canli", JSONObject().apply {
            put("el", pose(s.livePose))
            put("avuc", roi(s.liveRoi))
        })
        val a = s.analysis
        put("foto", if (a == null) JSONObject.NULL else JSONObject().apply {
            put("genislik", a.storedW)
            put("yukseklik", a.storedH)
            put("exif_donus_derece", a.rotation)
            put("el", pose(a.pose))
            put("avuc", roi(a.roi, a.roiSample))
        })
    }

    /** Automatic line detection. Points are 0..1 of the upright photo, like the landmarks. */
    fun lines(l: LineResult, file: String?): JSONObject = JSONObject().apply {
        put("dosya", file ?: JSONObject.NULL)
        put("model", l.model)
        put("sure_ms", l.millis)
        put("px_mm", r(l.pxPerMm, 3))
        put("aynalandi", l.mirrored)
        put("not", "Otomatik tespit; hatali olabilir. Noktalar cizgi boyunca sirali.")
        put("liste", JSONArray().apply {
            l.lines.forEach { line ->
                put(JSONObject().apply {
                    put("ad", line.name.tag)
                    put("uzunluk_mm", r(line.lengthMm, 1))
                    put("ortalama_guven", r(line.meanStrength, 3))
                    put("parca_sayisi", line.pieces)
                    val step = maxOf(1, line.points.size / 120)
                    put("noktalar", JSONArray().apply {
                        line.points.filterIndexed { i, _ -> i % step == 0 || i == line.points.size - 1 }.forEach {
                            put(JSONArray().put(r(it.x / l.imageW, 5)).put(r(it.y / l.imageH, 5)))
                        }
                    })
                })
            }
        })
    }

    fun flex(f: FlexResult): JSONObject = JSONObject().apply {
        put("basparmak_geri_esneme_azami_derece", r(f.maxBackBendDeg, 1))
        put("basparmak_isaret_acikligi_azami_derece", r(f.maxOpeningDeg, 1))
        put("ornekler", JSONArray().apply {
            f.samples.forEach {
                put(JSONObject().apply {
                    put("t_ms", it.tMs)
                    put("ucu_bukulme_derece", r(it.bendDeg, 1))
                    put("aciklik_derece", r(it.openingDeg, 1))
                    put("noktalar", points(it.pose.image, 4))
                    put("dunya_noktalari_m", points(it.pose.world, 4))
                })
            }
        })
    }

    fun build(
        sessionId: String,
        createdAt: Long,
        answers: UserAnswers,
        plan: List<StepDef>,
        results: Map<String, StepResult>,
        camera: Map<String, Any?>,
        zoom: Float,
        finished: Boolean,
        appVersion: String,
    ): JSONObject = JSONObject().apply {
        put("bicim", FORMAT)
        put("uygulama_surumu", appVersion)
        put("oturum", sessionId)
        put("baslangic", time(createdAt))
        put("guncelleme", time(System.currentTimeMillis()))
        put("bitti", finished)
        put("cihaz", JSONObject().apply {
            put("uretici", Build.MANUFACTURER)
            put("model", Build.MODEL)
            put("android_api", Build.VERSION.SDK_INT)
        })
        put("kamera", JSONObject().apply {
            camera.forEach { (k, v) -> put(k, any(v)) }
            put("zoom", r(zoom, 2))
        })
        put("kullanici", JSONObject().apply {
            put("baskin_el", answers.dominant.fileTag)
            put("yas", answers.age ?: JSONObject.NULL)
            put("el_sertligi", answers.firmness ?: JSONObject.NULL)
            put("el_sicakligi", answers.warmth ?: JSONObject.NULL)
            put("el_nemi", answers.moisture ?: JSONObject.NULL)
            put("not", answers.note ?: JSONObject.NULL)
        })
        put(
            "koordinat_notu",
            "noktalar: dik (ekranda gorundugu gibi) goruntuye gore 0..1, x saga y asagi. dunya_noktalari_m: MediaPipe metre. " +
                "JPEG pikselleri kayitli haliyle; dik hale getirmek icin EXIF yonune gore dondurun. " +
                "isik_x/isik_y: avuc uzerindeki parlaklik egimi, dik goruntude isigin geldigi yone bakar.",
        )
        put("adimlar", JSONArray().apply {
            plan.forEach { step ->
                val res = results[step.id]
                put(JSONObject().apply {
                    put("id", step.id)
                    put("el", step.hand.fileTag)
                    put("tur", step.kind.name.lowercase())
                    put("baslik", step.title)
                    put("durum", res?.status?.tag ?: "bekliyor")
                    if (res != null) put("bitis", time(res.finishedAtMs))
                    val c = res?.capture
                    if (c != null) {
                        put("otomatik_deklansor", c.auto)
                        put("odak_bildirildi", c.focusOk)
                        put("deklansordeki_uyarilar", JSONArray().apply { c.issuesAtShutter.forEach { put(it.code) } })
                        put("en_net_kare", c.best?.file?.name ?: JSONObject.NULL)
                        put("kareler", JSONArray().apply { c.shots.forEach { put(shot(it)) } })
                        c.flex?.let { put("esneklik", flex(it)) }
                        c.lines?.let { put("cizgiler", lines(it, c.best?.file?.name)) }
                    }
                })
            }
        })
    }
}
