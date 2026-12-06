package uz.ios26.dialer

import android.media.MediaPlayer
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

@Composable
fun RecordingsScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val c = LocalIos.current
    val fmt = remember { SimpleDateFormat("dd.MM.yyyy  HH:mm", Locale.getDefault()) }
    var files by remember {
        mutableStateOf(Recorder.dir(ctx).listFiles()?.filter { it.isFile }?.sortedByDescending { it.lastModified() } ?: emptyList())
    }
    var playing by remember { mutableStateOf<File?>(null) }
    val holder = remember { arrayOfNulls<MediaPlayer>(1) }

    fun stopPlay() {
        try { holder[0]?.release() } catch (_: Exception) { }
        holder[0] = null
        playing = null
    }

    fun play(f: File) {
        stopPlay()
        try {
            val mp = MediaPlayer()
            mp.setDataSource(f.absolutePath)
            mp.prepare()
            mp.setOnCompletionListener { stopPlay() }
            mp.start()
            holder[0] = mp
            playing = f
        } catch (e: Exception) {
            Toast.makeText(ctx, "Yozuvni ijro etib bo'lmadi", Toast.LENGTH_SHORT).show()
        }
    }

    DisposableEffect(Unit) { onDispose { try { holder[0]?.release() } catch (_: Exception) { } } }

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
                        Text(fmt.format(Date(f.lastModified())) + "  ·  " + (f.length() / 1024) + " KB", fontSize = 13.sp, color = c.sub)
                    }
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
