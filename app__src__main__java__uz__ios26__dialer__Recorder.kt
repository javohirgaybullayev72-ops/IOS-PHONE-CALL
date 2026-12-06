package uz.ios26.dialer

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import androidx.compose.runtime.mutableStateOf
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Recorder {
    private var rec: MediaRecorder? = null
    private var file: File? = null
    val active = mutableStateOf(false)

    /** true bo'lsa suhbatdoshning ovozi ham yozilyapti, false bo'lsa faqat mikrofon (karnay kerak) */
    var fullCall = false
        private set

    fun dir(ctx: Context): File =
        (ctx.getExternalFilesDir("Yozuvlar") ?: File(ctx.filesDir, "Yozuvlar")).also { it.mkdirs() }

    fun start(ctx: Context, label: String): Boolean {
        if (active.value) return true
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val clean = label.filter { it.isLetterOrDigit() || it == '+' }.take(20).ifEmpty { "raqam" }
        val f = File(dir(ctx), "${stamp}_$clean.m4a")

        // 1) to'liq suhbat (ba'zi telefonlarda ishlaydi), 2) mikrofon
        val sources = intArrayOf(MediaRecorder.AudioSource.VOICE_CALL, MediaRecorder.AudioSource.MIC)
        for (src in sources) {
            var r: MediaRecorder? = null
            try {
                r = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(ctx) else @Suppress("DEPRECATION") MediaRecorder()
                r.setAudioSource(src)
                r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                r.setAudioEncodingBitRate(96000)
                r.setAudioSamplingRate(44100)
                r.setOutputFile(f.absolutePath)
                r.prepare()
                r.start()
                rec = r
                file = f
                fullCall = src == MediaRecorder.AudioSource.VOICE_CALL
                active.value = true
                return true
            } catch (e: Exception) {
                try { r?.release() } catch (_: Exception) { }
                f.delete()
            }
        }
        return false
    }

    fun stop() {
        val r = rec ?: return
        try {
            r.stop()
        } catch (e: Exception) {
            file?.delete() // juda qisqa yozuv
        }
        try { r.release() } catch (_: Exception) { }
        rec = null
        file = null
        active.value = false
    }
}
