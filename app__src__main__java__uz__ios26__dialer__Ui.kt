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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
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
import kotlin.math.abs

val Green = Color(0xFF30D158)
val Red = Color(0xFFFF453A)
val Blue = Color(0xFF0A84FF)

data class IosColors(
    val top: Color, val bottom: Color,
    val blob1: Color, val blob2: Color, val blob3: Color,
    val text: Color, val sub: Color, val sheet: Color, val dark: Boolean
)

private val DarkC = IosColors(
    Color(0xFF0A0F1E), Color(0xFF05060A),
    Color(0x773B82F6), Color(0x66A855F7), Color(0x5514B8A6),
    Color.White, Color.White.copy(alpha = .62f), Color(0xFF22262E), true
)
private val LightC = IosColors(
    Color(0xFFE9EFFB), Color(0xFFF8F9FD),
    Color(0x663B82F6), Color(0x55FF7AB6), Color(0x5534D399),
    Color(0xFF111418), Color.Black.copy(alpha = .55f), Color.White, false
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

/** iOS 26 "Liquid Glass" fon: rangli yorug'lik dog'lari */
@Composable
fun Modifier.screenBg(): Modifier {
    val c = LocalIos.current
    return this.background(Brush.verticalGradient(listOf(c.top, c.bottom))).drawBehind {
        val w = size.width
        val h = size.height
        val p1 = Offset(w * .1f, h * .12f)
        val p2 = Offset(w * .95f, h * .45f)
        val p3 = Offset(w * .3f, h * .95f)
        drawCircle(Brush.radialGradient(listOf(c.blob1, Color.Transparent), p1, w * .9f), w * .9f, p1)
        drawCircle(Brush.radialGradient(listOf(c.blob2, Color.Transparent), p2, w * .8f), w * .8f, p2)
        drawCircle(Brush.radialGradient(listOf(c.blob3, Color.Transparent), p3, w * .9f), w * .9f, p3)
    }
}

/** Liquid Glass material: shaffof to'ldirish, yuqori yorug'lik va yaltiroq chekka */
@Composable
fun Modifier.liquid(shape: Shape, tint: Color = Color.Unspecified, strong: Boolean = false): Modifier {
    val c = LocalIos.current
    val fill = when {
        tint != Color.Unspecified ->
            Brush.verticalGradient(listOf(tint.copy(alpha = .95f), tint.copy(alpha = .72f)))
        c.dark ->
            Brush.verticalGradient(listOf(Color.White.copy(alpha = if (strong) .24f else .15f), Color.White.copy(alpha = .06f)))
        else ->
            Brush.verticalGradient(listOf(Color.White.copy(alpha = if (strong) .92f else .62f), Color.White.copy(alpha = .35f)))
    }
    val hi = Color.White.copy(alpha = if (c.dark) .7f else 1f)
    val lo = if (c.dark) Color.White.copy(alpha = .1f) else Color.Black.copy(alpha = .1f)
    return this.clip(shape).background(fill)
        .drawBehind {
            drawRect(
                Brush.radialGradient(
                    listOf(Color.White.copy(alpha = .3f), Color.Transparent),
                    Offset(size.width * .25f, 0f), size.width * .7f
                )
            )
        }
        .border(1.1.dp, Brush.linearGradient(listOf(hi, lo, hi.copy(alpha = .4f))), shape)
}

private val AVATARS = listOf(
    Color(0xFF6E7BF2) to Color(0xFF4A56C8),
    Color(0xFFFF8A65) to Color(0xFFE0553A),
    Color(0xFF4DD0A8) to Color(0xFF1E9C78),
    Color(0xFFB57BFF) to Color(0xFF8446D6),
    Color(0xFFFFC857) to Color(0xFFE09A1F),
    Color(0xFF5CC8FF) to Color(0xFF2A93D6)
)

@Composable
fun Avatar(name: String, size: Dp) {
    val ini = name.split(" ").filter { it.isNotBlank() }.take(2)
        .joinToString("") { it.first().uppercase() }.ifEmpty { "#" }
    val (a, b) = AVATARS[abs(name.hashCode()) % AVATARS.size]
    Box(
        Modifier.size(size).clip(CircleShape).background(Brush.verticalGradient(listOf(a, b))),
        Alignment.Center
    ) { Text(ini, color = Color.White, fontSize = (size.value * 0.38f).sp, fontWeight = FontWeight.Medium) }
}

private val KEYS = listOf(
    "1" to "", "2" to "ABC", "3" to "DEF", "4" to "GHI", "5" to "JKL", "6" to "MNO",
    "7" to "PQRS", "8" to "TUV", "9" to "WXYZ", "*" to "", "0" to "+", "#" to ""
)

@Composable
fun KeyGrid(size: Dp = 72.dp, onKey: (Char) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        KEYS.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                row.forEach { (k, l) -> Key(k, l, size, onKey) }
            }
        }
    }
}

@Composable
private fun Key(k: String, l: String, size: Dp, onKey: (Char) -> Unit) {
    val c = LocalIos.current
    val haptic = LocalHapticFeedback.current
    val cur by rememberUpdatedState(onKey)
    var pressed by remember { mutableStateOf(false) }
    Box(
        Modifier.size(size).liquid(CircleShape)
            .background(if (pressed) Color.White.copy(alpha = .35f) else Color.Transparent)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        if (k != "0") cur(k[0]) // barmoq tegishi bilanoq raqam chiqadi
                        tryAwaitRelease()
                        pressed = false
                    },
                    onTap = { if (k == "0") cur('0') },
                    onLongPress = { if (k == "0") cur('+') }
                )
            },
        Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(k, fontSize = 30.sp, color = c.text, fontWeight = FontWeight.Light)
            if (l.isNotEmpty()) Text(l, fontSize = 9.sp, color = c.sub, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun TabBar(sel: Int, onSel: (Int) -> Unit, modifier: Modifier = Modifier) {
    val tabs: List<Pair<String, ImageVector>> = listOf(
        "Sevimli" to Icons.Filled.Star,
        "So'nggi" to Icons.Filled.Schedule,
        "Kontakt" to Icons.Filled.Person,
        "Raqam" to Icons.Filled.Dialpad
    )
    val c = LocalIos.current
    Row(
        modifier.padding(horizontal = 20.dp).navigationBarsPadding().padding(bottom = 10.dp)
            .fillMaxWidth().height(70.dp)
            .liquid(RoundedCornerShape(35.dp), strong = true).padding(5.dp)
    ) {
        tabs.forEachIndexed { i, (label, icon) ->
            val on = i == sel
            Column(
                Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(30.dp))
                    .background(if (on) Blue.copy(alpha = .2f) else Color.Transparent)
                    .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { onSel(i) },
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(icon, null, tint = if (on) Blue else c.sub, modifier = Modifier.size(24.dp))
                Text(label, fontSize = 11.sp, color = if (on) Blue else c.sub, maxLines = 1, fontWeight = FontWeight.Medium)
            }
        }
    }
}
