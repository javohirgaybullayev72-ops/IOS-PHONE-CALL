package uz.ios26.dialer

import android.Manifest
import android.app.KeyguardManager
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import android.telecom.Call
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call as CallIcon
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

class InCallActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        try {
            getSystemService(KeyguardManager::class.java).requestDismissKeyguard(this, null)
        } catch (e: Exception) { }
        setContent { IosTheme { InCallRoot { finish() } } }
        handle(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    private fun handle(i: Intent?) {
        if (i?.getBooleanExtra(EXTRA_ANSWER, false) == true) {
            i.removeExtra(EXTRA_ANSWER)
            if (CallManager.state.value == Call.STATE_RINGING) CallManager.answer()
        }
    }

    companion object { const val EXTRA_ANSWER = "answer" }
}

@Composable
fun InCallRoot(onEnd: () -> Unit) {
    val ctx = LocalContext.current
    val call by CallManager.call
    val state by CallManager.state
    var had by remember { mutableStateOf(false) }
    var contacts by remember { mutableStateOf(emptyList<Contact>()) }

    LaunchedEffect(Unit) { contacts = withContext(Dispatchers.IO) { Repo.contacts(ctx) } }
    LaunchedEffect(call) {
        if (call != null) had = true else { delay(if (had) 500 else 0); onEnd() }
    }
    val num = call?.details?.handle?.schemeSpecificPart ?: ""
    val name = Repo.nameOf(contacts, num) ?: num.ifBlank { "Noma'lum raqam" }

    Box(Modifier.fillMaxSize().screenBg().statusBarsPadding().navigationBarsPadding()) {
        if (state == Call.STATE_RINGING) IncomingScreen(name, num) else ActiveScreen(name, state)
    }
}

@Composable
fun BigAvatar(name: String) {
    Box(Modifier.size(132.dp).liquid(CircleShape, strong = true), Alignment.Center) {
        Avatar(name, 112.dp)
    }
}

@Composable
fun IncomingScreen(name: String, num: String) {
    val c = LocalIos.current
    Column(
        Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(56.dp))
        BigAvatar(name)
        Spacer(Modifier.height(22.dp))
        Text(name, fontSize = 36.sp, fontWeight = FontWeight.Medium, color = c.text, textAlign = TextAlign.Center)
        Spacer(Modifier.height(4.dp))
        Text(if (name == num) "mobil" else "mobil  $num", fontSize = 17.sp, color = c.sub)
        Spacer(Modifier.weight(1f))
        SlideToAnswer { CallManager.answer() }
        Spacer(Modifier.height(16.dp))
        // Surish tugmasi ostidagi qizil "Bekor qilish"
        Box(
            Modifier.fillMaxWidth().height(60.dp).liquid(CircleShape, tint = Red)
                .clickable { CallManager.reject() },
            Alignment.Center
        ) { Text("Bekor qilish", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold) }
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
fun SlideToAnswer(onAnswer: () -> Unit) {
    val c = LocalIos.current
    val density = LocalDensity.current
    var trackW by remember { mutableStateOf(0f) }
    val outerPx = with(density) { 76.dp.toPx() }
    val off = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val maxOff = (trackW - outerPx).coerceAtLeast(1f)

    val inf = rememberInfiniteTransition(label = "shimmer")
    val shift by inf.animateFloat(
        0f, 1f, infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Restart), label = "x"
    )
    val w = trackW.coerceAtLeast(1f)
    val brush = Brush.linearGradient(
        listOf(c.sub, c.text, c.sub),
        start = Offset(shift * w * 2f - w, 0f),
        end = Offset(shift * w * 2f, 0f)
    )

    Box(
        Modifier.fillMaxWidth().height(76.dp).liquid(CircleShape)
            .onSizeChanged { trackW = it.width.toFloat() }
    ) {
        Text(
            "javob berish uchun suring",
            style = TextStyle(brush = brush, fontSize = 17.sp, fontWeight = FontWeight.Medium),
            modifier = Modifier.align(Alignment.Center)
                .graphicsAlpha(1f - (off.value / maxOff).coerceIn(0f, 1f))
        )
        Box(
            Modifier.offset { IntOffset(off.value.roundToInt(), 0) }
                .padding(5.dp).size(66.dp).liquid(CircleShape, tint = Color.White)
                .pointerInput(maxOff) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            scope.launch {
                                if (off.value > maxOff * 0.8f) onAnswer() else off.animateTo(0f, spring())
                            }
                        },
                        onDragCancel = { scope.launch { off.animateTo(0f, spring()) } }
                    ) { change, dx ->
                        change.consume()
                        scope.launch { off.snapTo((off.value + dx).coerceIn(0f, maxOff)) }
                    }
                },
            Alignment.Center
        ) { Icon(Icons.Filled.CallIcon, null, tint = Green, modifier = Modifier.size(30.dp)) }
    }
}

private fun Modifier.graphicsAlpha(a: Float): Modifier =
    this.then(Modifier.graphicsLayer { alpha = a })

@Composable
fun ActiveScreen(name: String, state: Int) {
    val c = LocalIos.current
    val muted by CallManager.muted
    val speaker by CallManager.speaker
    val recording by Recorder.active
    val ctx = LocalContext.current
    var hold by remember { mutableStateOf(false) }
    var pad by remember { mutableStateOf(false) }
    val startRec = {
        // karnay yoqiladi: mikrofon ikkala tomonning ovozini ham eshitadi
        CallManager.speaker(true)
        if (Recorder.start(ctx, name)) {
            Toast.makeText(ctx, "Yozish boshlandi (karnay yoqildi)", Toast.LENGTH_LONG).show()
        } else {
            Toast.makeText(ctx, "Yozib bo'lmadi", Toast.LENGTH_LONG).show()
        }
    }
    val micPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) startRec()
        else Toast.makeText(ctx, "Mikrofon ruxsati berilmadi. Sozlamalar > Ilovalar > Telefon > Ruxsatlar", Toast.LENGTH_LONG).show()
    }
    val secs by produceState(0L, state) {
        while (true) {
            val t = CallManager.call.value?.details?.connectTimeMillis ?: 0L
            value = if (t > 0) (System.currentTimeMillis() - t) / 1000 else 0L
            delay(500)
        }
    }
    val status = when (state) {
        Call.STATE_DIALING, Call.STATE_CONNECTING, Call.STATE_PULLING_CALL -> "qo'ng'iroq qilinmoqda..."
        Call.STATE_HOLDING -> "ushlab turilgan"
        Call.STATE_DISCONNECTING, Call.STATE_DISCONNECTED -> "qo'ng'iroq tugadi"
        else -> "%02d:%02d".format(secs / 60, secs % 60)
    }
    Column(
        Modifier.fillMaxSize().padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(24.dp))
        Text(name, fontSize = 34.sp, fontWeight = FontWeight.Medium, color = c.text, textAlign = TextAlign.Center)
        Text(status, fontSize = 18.sp, color = c.sub)
        Spacer(Modifier.weight(1f))
        if (pad) {
            KeyGrid(64.dp) { CallManager.dtmf(it) }
            Spacer(Modifier.height(10.dp))
            Text("Yashirish", color = Blue, fontSize = 17.sp, modifier = Modifier.clickable { pad = false }.padding(10.dp))
            Spacer(Modifier.height(18.dp))
            Box(
                Modifier.size(76.dp).liquid(CircleShape, tint = Red).clickable { CallManager.hangup() },
                Alignment.Center
            ) { Icon(Icons.Filled.CallEnd, null, tint = Color.White, modifier = Modifier.size(34.dp)) }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                CircleBtn(Icons.Filled.VolumeUp, "karnay", speaker) { CallManager.speaker(!speaker) }
                CircleBtn(
                    Icons.Filled.FiberManualRecord,
                    if (recording) "yozilmoqda" else "yozish",
                    recording
                ) {
                    if (recording) {
                        Recorder.stop()
                        if (Recorder.lastSilent) Toast.makeText(ctx, "Yozuv saqlandi, lekin ovoz yozilmadi: telefon qo'ng'iroq paytida mikrofonni bermadi. Telefonni jim joyda tuting va qayta urinib ko'ring", Toast.LENGTH_LONG).show()
                        else Toast.makeText(ctx, "Yozuv saqlandi", Toast.LENGTH_SHORT).show()
                    } else if (ctx.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                        micPerm.launch(Manifest.permission.RECORD_AUDIO)
                    } else {
                        startRec()
                    }
                }
                CircleBtn(if (muted) Icons.Filled.MicOff else Icons.Filled.Mic, "ovozsiz", muted) { CallManager.mute(!muted) }
            }
            Spacer(Modifier.height(22.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(22.dp), verticalAlignment = Alignment.Top) {
                CircleBtn(if (hold) Icons.Filled.PlayArrow else Icons.Filled.Pause, "kutish", hold) {
                    hold = !hold; CallManager.hold(hold)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier.size(76.dp).liquid(CircleShape, tint = Red).clickable { CallManager.hangup() },
                        Alignment.Center
                    ) { Icon(Icons.Filled.CallEnd, null, tint = Color.White, modifier = Modifier.size(34.dp)) }
                    Spacer(Modifier.height(6.dp))
                    Text("tugatish", fontSize = 13.sp, color = c.sub)
                }
                CircleBtn(Icons.Filled.Dialpad, "klaviatura", false) { pad = true }
            }
        }
        Spacer(Modifier.height(14.dp))
    }
}

@Composable
fun CircleBtn(icon: ImageVector, label: String, active: Boolean, onClick: () -> Unit) {
    val c = LocalIos.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(76.dp)
                .liquid(CircleShape, tint = if (active) Color.White else Color.Unspecified)
                .clickable(onClick = onClick),
            Alignment.Center
        ) {
            Icon(icon, null, tint = if (active) Color.Black else c.text, modifier = Modifier.size(30.dp))
        }
        Spacer(Modifier.height(6.dp))
        Text(label, fontSize = 13.sp, color = c.sub)
    }
}
