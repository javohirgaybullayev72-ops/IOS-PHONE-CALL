package uz.ios26.dialer

import android.content.ContentValues
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun copyTo(ctx: Context, src: File, dst: Uri): Boolean = try {
    ctx.contentResolver.openOutputStream(dst)!!.use { out -> src.inputStream().use { it.copyTo(out) } }
    true
} catch (e: Exception) { false }

/** Diktofon / Yozuvlar papkasiga avtomatik saqlash */
private fun saveToRecorder(ctx: Context, src: File): Boolean {
    return try {
        val path = if (Build.VERSION.SDK_INT >= 31) "Recordings/Telefon" else "Music/Diktafon"
        val v = ContentValues().apply {
            put(MediaStore.Audio.Media.DISPLAY_NAME, src.name)
            put(MediaStore.Audio.Media.MIME_TYPE, "audio/mp4")
            put(MediaStore.Audio.Media.RELATIVE_PATH, path)
            put(MediaStore.Audio.Media.IS_PENDING, 1)
        }
        val col = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val uri = ctx.contentResolver.insert(col, v) ?: return false
        if (!copyTo(ctx, src, uri)) { ctx.contentResolver.delete(uri, null, null); return false }
        val done = ContentValues().apply { put(MediaStore.Audio.Media.IS_PENDING, 0) }
        ctx.contentResolver.update(uri, done, null, null)
        true
    } catch (e: Exception) { false }
}

@Composable
fun RecordingsScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val c = LocalIos.current
    val fmt = remember { SimpleDateFormat("dd.MM.yyyy  HH:mm", Locale.getDefault()) }
    var files by remember {
        mutableStateOf(Recorder.dir(ctx).listFiles()?.filter { it.isFile && it.extension == "m4a" }?.sortedByDescending { it.lastModified() } ?: emptyList())
    }
    var playing by remember { mutableStateOf<File?>(null) }
    var testing by remember { mutableStateOf(false) }
    fun reload() {
        files = Recorder.dir(ctx).listFiles()?.filter { it.isFile && it.extension == "m4a" }?.sortedByDescending { it.lastModified() } ?: emptyList()
    }
    val holder = remember { arrayOfNulls<MediaPlayer>(1) }
    var toSave by remember { mutableStateOf<File?>(null) }
    var picking by remember { mutableStateOf<File?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("audio/mp4")) { uri ->
        val src = picking
        picking = null
        if (uri != null && src != null) {
            val ok = copyTo(ctx, src, uri)
            Toast.makeText(ctx, if (ok) "Saqlandi" else "Saqlab bo'lmadi", Toast.LENGTH_SHORT).show()
        }
    }

    fun stopPlay() {
        try { holder[0]?.release() } catch (_: Exception) { }
        holder[0] = null
        playing = null
    }

    fun play(f: File) {
        stopPlay()
        try {
            // qo'ng'iroqdan keyin audio rejimi "suhbat"da qolib ketishi mumkin - oddiy rejimga qaytaramiz
            val am = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            am.mode = AudioManager.MODE_NORMAL
            am.isSpeakerphoneOn = true
            val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            if (am.getStreamVolume(AudioManager.STREAM_MUSIC) < max / 2) am.setStreamVolume(AudioManager.STREAM_MUSIC, (max * 0.7).toInt(), 0)
            val mp = MediaPlayer()
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            mp.setDataSource(f.absolutePath)
            mp.setVolume(1f, 1f)
            mp.prepare()
            mp.setOnCompletionListener { stopPlay() }
            mp.start()
            holder[0] = mp
            playing = f
        } catch (e: Exception) {
            stopPlay()
            Toast.makeText(ctx, "Yozuvni ijro etib bo'lmadi (fayl bo'sh bo'lishi mumkin)", Toast.LENGTH_LONG).show()
        }
    }

    DisposableEffect(Unit) { onDispose { try { holder[0]?.release() } catch (_: Exception) { } } }

    toSave?.let { f ->
        AlertDialog(
            onDismissRequest = { toSave = null },
            title = { Text("Yuklab olish") },
            text = { Text("Yozuv qayerga saqlansin?") },
            confirmButton = {
                TextButton(onClick = {
                    toSave = null
                    val ok = saveToRecorder(ctx, f)
                    Toast.makeText(
                        ctx,
                        if (ok) "Saqlandi. Fayllar > " + (if (Build.VERSION.SDK_INT >= 31) "Recordings/Telefon" else "Music/Diktafon") else "Saqlab bo'lmadi",
                        Toast.LENGTH_LONG
                    ).show()
                }) { Text("Diktafonga") }
            },
            dismissButton = {
                TextButton(onClick = {
                    toSave = null
                    picking = f
                    picker.launch(f.name)
                }) { Text("Fayllarga (o'zim tanlayman)") }
            }
        )
    }

    Column(Modifier.fillMaxSize().screenBg().statusBarsPadding().navigationBarsPadding()) {
        Row(
            Modifier.clickable { stopPlay(); onBack() }.padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.ArrowBack, null, tint = Blue, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(6.dp))
            Text("Orqaga", color = Blue, fontSize = 17.sp)
        }
        Title("Yozuvlar", "Fayllar: Android/data/uz.ios26.dialer/files/Yozuvlar")
        Text(
            if (testing) "Yozilmoqda... 5 soniya gapiring" else "Sinov: 5 soniya yozib eshitish (qo'ng'iroqsiz)",
            color = Blue, fontSize = 16.sp,
            modifier = Modifier.padding(horizontal = 22.dp, vertical = 8.dp).clickable(enabled = !testing) {
                stopPlay()
                if (Recorder.start(ctx, "sinov")) {
                    testing = true
                    Handler(Looper.getMainLooper()).postDelayed({
                        Recorder.stop()
                        testing = false
                        reload()
                        files.firstOrNull()?.let { play(it) }
                    }, 5000)
                } else {
                    Toast.makeText(ctx, "Mikrofon ochilmadi (ruxsatni tekshiring)", Toast.LENGTH_LONG).show()
                }
            }
        )
        if (files.isEmpty()) {
            Text("Hozircha yozuv yo'q", color = c.sub, modifier = Modifier.padding(32.dp))
        }
        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
            items(files, key = { it.name }) { f ->
                val label = f.nameWithoutExtension.split("_", limit = 3).getOrNull(2) ?: ""
                val isPlaying = playing == f
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier.size(48.dp).liquid(CircleShape, tint = if (isPlaying) Red else Blue)
                            .clickable { if (isPlaying) stopPlay() else play(f) },
                        Alignment.Center
                    ) {
                        Icon(
                            if (isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow, null,
                            tint = Color.White, modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(label.ifEmpty { "Yozuv" }, fontSize = 17.sp, color = c.text, fontWeight = FontWeight.Medium, maxLines = 1)
                        val pk = ctx.getSharedPreferences("peaks", android.content.Context.MODE_PRIVATE).getInt(f.name, -1)
                        val pkTxt = when { pk < 0 -> ""; pk <= 2 -> "  ·  JIM (ovoz yozilmagan)"; else -> "  ·  ovoz bor ($pk)" }
                        Text(fmt.format(Date(f.lastModified())) + "  ·  " + (f.length() / 1024) + " KB" + pkTxt, fontSize = 13.sp, color = c.sub)
                    }
                    Icon(
                        Icons.Filled.Download, null, tint = Blue,
                        modifier = Modifier.size(40.dp).clickable { toSave = f }.padding(8.dp)
                    )
                    Icon(
                        Icons.Filled.Delete, null, tint = Red,
                        modifier = Modifier.size(40.dp).clickable {
                            if (playing == f) stopPlay()
                            f.delete()
                            files = files.filter { it != f }
                        }.padding(8.dp)
                    )
                }
            }
        }
    }
}
