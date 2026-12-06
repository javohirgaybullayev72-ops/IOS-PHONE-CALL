package uz.ios26.dialer

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Voicemail
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val Green = Color(0xFF34C759)
val Red = Color(0xFFFF3B30)
val Blue = Color(0xFF0A84FF)

data class IosColors(
    val top: Color, val bottom: Color, val glass: Color, val border: Color,
    val text: Color, val sub: Color, val key: Color, val keyDown: Color,
    val sheet: Color, val bar: Color, val dark: Boolean
)

private val DarkC = IosColors(
    Color(0xFF0B0B0F), Color(0xFF000000), Color.White.copy(alpha = .12f), Color.White.copy(alpha = .2f),
    Color.White, Color.White.copy(alpha = .6f), Color.White.copy(alpha = .14f), Color.White.copy(alpha = .38f),
    Color(0xFF2C2C2E), Color(0xF01C1C1E), true
)
private val LightC = IosColors(
    Color(0xFFF2F2F7), Color.White, Color.White.copy(alpha = .8f), Color.Black.copy(alpha = .07f),
    Color.Black, Color.Black.copy(alpha = .55f), Color(0xFFE5E5EA), Color(0xFFC7C7CC),
    Color.White, Color(0xF2FFFFFF), false
)

val LocalIos = staticCompositionLocalOf { DarkC }

@Composable
fun IosTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme() // telefon rangiga qarab oq/qora
    val c = if (dark) DarkC else LightC
    CompositionLocalProvider(LocalIos provides c) {
        MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme(), content = content)
    }
}

@Composable
fun Modifier.glass(shape: Shape, fill: Color = LocalIos.current.glass): Modifier {
    val c = LocalIos.current
    return this.clip(shape).background(fill).border(0.8.dp, c.border, shape)
}

@Composable
fun Modifier.screenBg(): Modifier {
    val c = LocalIos.current
    return this.background(Brush.verticalGradient(listOf(c.top, c.bottom)))
}

@Composable
fun Avatar(name: String, size: Dp) {
    val ini = name.split(" ").filter { it.isNotBlank() }.take(2)
        .joinToString("") { it.first().uppercase() }.ifEmpty { "#" }
    Box(
        Modifier.size(size).clip(CircleShape)
            .background(Brush.verticalGradient(listOf(Color(0xFFA5ABB8), Color(0xFF7C8290)))),
        Alignment.Center
    ) { Text(ini, color = Color.White, fontSize = (size.value * 0.38f).sp, fontWeight = FontWeight.Medium) }
}

private val KEYS = listOf(
    "1" to "", "2" to "ABC", "3" to "DEF", "4" to "GHI", "5" to "JKL", "6" to "MNO",
    "7" to "PQRS", "8" to "TUV", "9" to "WXYZ", "*" to "", "0" to "+", "#" to ""
)

@Composable
fun KeyGrid(size: Dp = 78.dp, onKey: (Char) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        KEYS.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                row.forEach { (k, l) -> Key(k, l, size, onKey) }
            }
        }
    }
}

@Composable
private fun Key(k: String, l: String, size: Dp, onKey: (Char) -> Unit) {
    val c = LocalIos.current
    val haptic = LocalHapticFeedback.current
    var pressed by remember { mutableStateOf(false) }
    Box(
        Modifier.size(size).clip(CircleShape)
            .background(if (pressed) c.keyDown else c.key)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        tryAwaitRelease()
                        pressed = false
                    },
                    onTap = { onKey(k[0]) },
                    onLongPress = { if (k == "0") onKey('+') }
                )
            },
        Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(k, fontSize = 32.sp, color = c.text, fontWeight = FontWeight.Light)
            if (l.isNotEmpty()) Text(l, fontSize = 10.sp, color = c.text, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun TabBar(sel: Int, onSel: (Int) -> Unit, modifier: Modifier = Modifier) {
    val c = LocalIos.current
    val tabs: List<Pair<String, ImageVector>> = listOf(
        "Sevimli" to Icons.Filled.Star,
        "So'nggi" to Icons.Filled.Schedule,
        "Kontakt" to Icons.Filled.Person,
        "Raqam" to Icons.Filled.Dialpad,
        "Pochta" to Icons.Filled.Voicemail
    )
    Row(
        modifier.padding(horizontal = 16.dp).navigationBarsPadding().padding(bottom = 8.dp)
            .fillMaxWidth().height(68.dp)
            .glass(RoundedCornerShape(34.dp), c.bar).padding(5.dp)
    ) {
        tabs.forEachIndexed { i, (label, icon) ->
            val on = i == sel
            Column(
                Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(30.dp))
                    .background(if (on) c.key else Color.Transparent)
                    .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { onSel(i) },
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(icon, null, tint = if (on) Blue else c.sub, modifier = Modifier.size(24.dp))
                Text(label, fontSize = 10.sp, color = if (on) Blue else c.sub, maxLines = 1)
            }
        }
    }
}
