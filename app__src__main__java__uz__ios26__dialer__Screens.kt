package uz.ios26.dialer

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.CallLog
import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Voicemail
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun placeCall(ctx: Context, n: String) {
    if (n.isBlank()) return
    try {
        ctx.startActivity(
            Intent(Intent.ACTION_CALL, Uri.fromParts("tel", n, null)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    } catch (e: SecurityException) {
        Toast.makeText(ctx, "Qo'ng'iroq uchun ruxsat kerak", Toast.LENGTH_SHORT).show()
    }
}

fun callVoicemail(ctx: Context) {
    try {
        ctx.startActivity(
            Intent(Intent.ACTION_CALL, Uri.fromParts("voicemail", "", null)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    } catch (e: Exception) {
        Toast.makeText(ctx, "Ovozli pochta mavjud emas", Toast.LENGTH_SHORT).show()
    }
}

@Composable
fun Title(text: String, sub: String? = null) {
    val c = LocalIos.current
    Column(Modifier.padding(start = 22.dp, top = 14.dp, bottom = 8.dp)) {
        Text(text, fontSize = 34.sp, fontWeight = FontWeight.Bold, color = c.text)
        if (sub != null) Text(sub, fontSize = 12.sp, color = c.sub)
    }
}

/* ---------------- Klaviatura ---------------- */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DialerScreen(
    number: String,
    onKey: (Char) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    contacts: List<Contact>
) {
    val ctx = LocalContext.current
    val c = LocalIos.current
    val d = digits(number)
    val matches = if (d.length >= 2) contacts.filter { digits(it.number).contains(d) } else emptyList()
    var showMatches by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxSize().padding(bottom = 96.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.weight(1f))
        Text(
            number, fontSize = if (number.length > 12) 30.sp else 38.sp, color = c.text,
            fontWeight = FontWeight.Light, maxLines = 1, textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 24.dp)
        )
        Box(Modifier.height(44.dp), Alignment.Center) {
            if (matches.isNotEmpty()) {
                Row(
                    Modifier.widthIn(max = 320.dp).liquid(RoundedCornerShape(22.dp))
                        .clickable { showMatches = true }.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        matches.first().name + if (matches.size > 1) "  +" + (matches.size - 1) else "",
                        fontSize = 16.sp, color = c.text, maxLines = 1, modifier = Modifier.weight(1f, fill = false)
                    )
                    Icon(Icons.Filled.KeyboardArrowRight, null, tint = c.sub, modifier = Modifier.size(24.dp))
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        KeyGrid(72.dp, onKey)
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.size(72.dp))
            Box(
                Modifier.size(72.dp).liquid(CircleShape, tint = Green).clickable { placeCall(ctx, number) },
                Alignment.Center
            ) { Icon(Icons.Filled.Call, null, tint = Color.White, modifier = Modifier.size(32.dp)) }
            Box(
                Modifier.size(72.dp).clip(CircleShape)
                    .combinedClickable(onClick = onBackspace, onLongClick = onClear),
                Alignment.Center
            ) {
                if (number.isNotEmpty()) Icon(Icons.Filled.Backspace, null, tint = c.sub, modifier = Modifier.size(26.dp))
            }
        }
        Spacer(Modifier.weight(0.3f))
    }
    if (showMatches && matches.isNotEmpty()) {
        Dialog(onDismissRequest = { showMatches = false }) {
            Surface(shape = RoundedCornerShape(28.dp), color = c.sheet) {
                Column(Modifier.fillMaxWidth().padding(vertical = 14.dp)) {
                    Text(
                        matches.size.toString() + " ta kontakt", fontSize = 15.sp, color = c.sub,
                        fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 22.dp, bottom = 6.dp)
                    )
                    LazyColumn(Modifier.heightIn(max = 380.dp)) {
                        items(matches) { ct ->
                            ContactRow(ct.name, ct.number) {
                                showMatches = false
                                placeCall(ctx, ct.number)
                            }
                        }
                    }
                }
            }
        }
    }
}

/* ---------------- Kontaktlar ---------------- */
@Composable
fun GlassSearch(q: String, onChange: (String) -> Unit) {
    val c = LocalIos.current
    Row(
        Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth().height(46.dp)
            .liquid(RoundedCornerShape(23.dp)).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.Search, null, tint = c.sub, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Box(Modifier.weight(1f)) {
            if (q.isEmpty()) Text("Qidirish", color = c.sub, fontSize = 17.sp)
            BasicTextField(
                q, onChange, singleLine = true,
                textStyle = TextStyle(color = c.text, fontSize = 17.sp),
                cursorBrush = SolidColor(Blue), modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun ContactRow(name: String, sub: String, onClick: () -> Unit) {
    val c = LocalIos.current
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 22.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Avatar(name, 46.dp)
        Spacer(Modifier.width(14.dp))
        Column {
            Text(name, fontSize = 17.sp, color = c.text, fontWeight = FontWeight.Medium, maxLines = 1)
            Text(sub, fontSize = 13.sp, color = c.sub, maxLines = 1)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ContactsScreen(contacts: List<Contact>, onOpen: (Contact) -> Unit) {
    val c = LocalIos.current
    var q by remember { mutableStateOf("") }
    val list = contacts.filter { q.isBlank() || it.name.contains(q, true) || it.number.contains(q) }
    val groups = list.groupBy { it.name.firstOrNull()?.uppercaseChar()?.takeIf { ch -> ch.isLetter() } ?: '#' }
        .toSortedMap(compareBy { if (it == '#') '\uFFFF' else it })
    var run = 0
    val offsets = groups.map { (ch, items) -> (ch to run).also { run += items.size + 1 } }.toMap()
    val state = rememberLazyListState()
    val scope = rememberCoroutineScope()

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Title("Kontaktlar")
            GlassSearch(q) { q = it }
            LazyColumn(state = state, contentPadding = PaddingValues(bottom = 110.dp)) {
                groups.forEach { (ch, items) ->
                    stickyHeader {
                        Text(
                            ch.toString(), fontSize = 14.sp, color = c.sub, fontWeight = FontWeight.Bold,
                            modifier = Modifier.fillMaxWidth().background(c.top.copy(alpha = .9f))
                                .padding(horizontal = 22.dp, vertical = 4.dp)
                        )
                    }
                    items(items) { ct -> ContactRow(ct.name, ct.number) { onOpen(ct) } }
                }
            }
        }
        if (groups.isEmpty()) {
            Text("Kontaktlar topilmadi", color = c.sub, modifier = Modifier.align(Alignment.Center))
        }
        Column(Modifier.align(Alignment.CenterEnd).padding(end = 3.dp).padding(top = 90.dp, bottom = 100.dp)) {
            groups.keys.forEach { ch ->
                Text(
                    ch.toString(), fontSize = 10.sp, color = Blue, fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { scope.launch { state.scrollToItem(offsets[ch] ?: 0) } }
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                )
            }
        }
    }
}

@Composable
fun ContactCard(ct: Contact, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val c = LocalIos.current
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(32.dp), color = c.sheet) {
            Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Avatar(ct.name, 96.dp)
                Spacer(Modifier.height(12.dp))
                Text(ct.name, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = c.text, textAlign = TextAlign.Center)
                Text(ct.number, fontSize = 16.sp, color = c.sub)
                Spacer(Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                    RoundAction(Icons.Filled.Call, "qo'ng'iroq", Green) { placeCall(ctx, ct.number); onDismiss() }
                    RoundAction(Icons.Filled.Sms, "xabar", Blue) {
                        ctx.startActivity(
                            Intent(Intent.ACTION_SENDTO, Uri.fromParts("smsto", ct.number, null))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                        onDismiss()
                    }
                }
            }
        }
    }
}

@Composable
fun RoundAction(icon: ImageVector, label: String, color: Color, onClick: () -> Unit) {
    val c = LocalIos.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(64.dp).liquid(CircleShape, tint = color).clickable(onClick = onClick), Alignment.Center) {
            Icon(icon, null, tint = Color.White, modifier = Modifier.size(28.dp))
        }
        Spacer(Modifier.height(6.dp))
        Text(label, fontSize = 12.sp, color = c.sub)
    }
}

/* ---------------- Sevimlilar ---------------- */
@Composable
fun FavoritesScreen(contacts: List<Contact>, onOpen: (Contact) -> Unit) {
    val c = LocalIos.current
    val fav = contacts.filter { it.starred }
    Column(Modifier.fillMaxSize()) {
        Title("Sevimlilar")
        if (fav.isEmpty()) {
            Text(
                "Sevimlilar yo'q.\nKontaktlar ilovasida kontaktni yulduzcha bilan belgilang.",
                color = c.sub, textAlign = TextAlign.Center, modifier = Modifier.padding(32.dp).fillMaxWidth()
            )
        }
        LazyColumn(contentPadding = PaddingValues(bottom = 110.dp)) {
            items(fav) { ct -> ContactRow(ct.name, ct.number) { onOpen(ct) } }
        }
    }
}

/* ---------------- So'nggilar (+ ovozli pochta) ---------------- */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RecentsScreen(calls: List<CallItem>, contacts: List<Contact>, onRecordings: () -> Unit) {
    val ctx = LocalContext.current
    val c = LocalIos.current
    var tick by remember { mutableIntStateOf(0) }
    val timeF = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val dateF = remember { SimpleDateFormat("dd.MM.yy", Locale.getDefault()) }
    Column(Modifier.fillMaxSize()) {
        Title("So'nggilar", "Bloklash uchun raqamni uzoq bosing")
        LazyColumn(contentPadding = PaddingValues(bottom = 110.dp)) {
            item {
                Row(
                    Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth()
                        .liquid(RoundedCornerShape(22.dp)).clickable { callVoicemail(ctx) }
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Voicemail, null, tint = Blue, modifier = Modifier.size(26.dp))
                    Spacer(Modifier.width(14.dp))
                    Text("Ovozli pochta", fontSize = 17.sp, color = c.text, fontWeight = FontWeight.Medium)
                }
            }
            item {
                Row(
                    Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth()
                        .liquid(RoundedCornerShape(22.dp)).clickable { onRecordings() }
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.FiberManualRecord, null, tint = Red, modifier = Modifier.size(26.dp))
                    Spacer(Modifier.width(14.dp))
                    Text("Qo'ng'iroq yozuvlari", fontSize = 17.sp, color = c.text, fontWeight = FontWeight.Medium)
                }
            }
            if (calls.isEmpty()) {
                item { Text("Qo'ng'iroqlar tarixi bo'sh", color = c.sub, modifier = Modifier.padding(32.dp)) }
            }
            items(calls) { it ->
                val name = it.name?.takeIf { n -> n.isNotBlank() } ?: Repo.nameOf(contacts, it.number)
                    ?: it.number.ifBlank { "Noma'lum" }
                val missed = it.type == CallLog.Calls.MISSED_TYPE || it.type == CallLog.Calls.REJECTED_TYPE
                val label = when (it.type) {
                    CallLog.Calls.INCOMING_TYPE -> "kiruvchi"
                    CallLog.Calls.OUTGOING_TYPE -> "chiquvchi"
                    CallLog.Calls.MISSED_TYPE -> "o'tkazib yuborilgan"
                    CallLog.Calls.REJECTED_TYPE -> "rad etilgan"
                    else -> "qo'ng'iroq"
                }
                val blocked = tick >= 0 && Prefs.isBlocked(ctx, it.number)
                val d = Date(it.date)
                val whenText = if (System.currentTimeMillis() - it.date < 86_400_000L) timeF.format(d) else dateF.format(d)
                Row(
                    Modifier.fillMaxWidth().combinedClickable(
                        onClick = { placeCall(ctx, it.number) },
                        onLongClick = {
                            val b = Prefs.toggle(ctx, it.number)
                            tick++
                            Toast.makeText(ctx, if (b) "Bloklandi" else "Blokdan chiqarildi", Toast.LENGTH_SHORT).show()
                        }
                    ).padding(horizontal = 22.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(name, fontSize = 17.sp, color = if (missed) Red else c.text, fontWeight = FontWeight.Medium, maxLines = 1)
                        Text(label + if (blocked) " · bloklangan" else "", fontSize = 13.sp, color = c.sub)
                    }
                    Text(whenText, fontSize = 14.sp, color = c.sub)
                }
            }
        }
    }
}
