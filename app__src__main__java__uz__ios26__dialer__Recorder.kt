package uz.ios26.dialer

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.mutableStateOf
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Recorder {
    private var rec: MediaRecorder? = null
    private var file: File? = null
    private var app: Context? = null
    private var idx = -1
    private var peak = 0
    private var ticks = 0
    private val handler = Handler(Looper.getMainLooper())
    val active = mutableStateOf(false)

    /** true bo'lsa suhbatdoshning ovozi ham yozilyapti, false bo'lsa faqat mikrofon (karnay kerak) */
    var fullCall = false
        private set

    /** Oxirgi yozuvda ovoz umuman bo'lmadi (telefon mikrofonni bermadi) */
    var lastSilent = false
        private set

    // Telefon ba'zan manbani "ochib" beradi-yu, jim yozadi. Shuning uchun jim chiqsa keyingisiga o'tamiz.
    private val sources = intArrayOf(
        MediaRecorder.AudioSource.MIC,
        MediaRecorder.AudioSource.VOICE_RECOGNITION
    )

    fun dir(ctx: Context): File =
        (ctx.getExternalFilesDir("Yozuvlar") ?: File(ctx.filesDir, "Yozuvlar")).also { it.mkdirs() }

    /** from-indeksidan boshlab birinchi ishlaydigan manbani ochadi */
    private fun open(ctx: Context, from: Int, f: File): Boolean {
        for (i in from until sources.size) {
            var r: MediaRecorder? = null
            try {
                r = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(ctx) else @Suppress("DEPRECATION") MediaRecorder()
                r.setAudioSource(sources[i])
                r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                r.setAudioEncodingBitRate(128000)
                r.setAudioSamplingRate(44100)
                r.setOutputFile(f.absolutePath)
                r.prepare()
                r.start()
                rec = r
                idx = i
                fullCall = false
                peak = 0
                ticks = 0
                return true
            } catch (e: Exception) {
                try { r?.release() } catch (_: Exception) { }
            }
        }
        return false
    }

    private fun closeCurrent() {
        val r = rec ?: return
        try { r.stop() } catch (_: Exception) { }
        try { r.release() } catch (_: Exception) { }
        rec = null
    }

    private val monitor = object : Runnable {
        override fun run() {
            val r = rec ?: return
            try { peak = maxOf(peak, r.maxAmplitude) } catch (_: Exception) { }
            ticks++
            handler.postDelayed(this, 250)
        }
    }

    fun start(ctx: Context, label: String): Boolean {
        if (active.value) return true
        val c = ctx.applicationContext
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val clean = label.filter { it.isLetterOrDigit() || it == '+' }.take(20).ifEmpty { "raqam" }
        val f = File(dir(c), "${stamp}_$clean.m4a")
        lastSilent = false
        if (!open(c, 0, f)) { f.delete(); return false }
        app = c
        file = f
        active.value = true
        handler.postDelayed(monitor, 250)
        return true
    }

    fun stop() {
        handler.removeCallbacks(monitor)
        val r = rec
        if (r != null) {
            try { peak = maxOf(peak, r.maxAmplitude) } catch (_: Exception) { }
            try {
                r.stop()
            } catch (e: Exception) {
                file?.delete() // juda qisqa yozuv
            }
            try { r.release() } catch (_: Exception) { }
            lastSilent = peak <= 2
            try { app?.getSharedPreferences("peaks", Context.MODE_PRIVATE)?.edit()?.putInt(file?.name ?: "", peak)?.apply() } catch (_: Exception) { }
        }
        rec = null
        file = null
        active.value = false
    }
}
