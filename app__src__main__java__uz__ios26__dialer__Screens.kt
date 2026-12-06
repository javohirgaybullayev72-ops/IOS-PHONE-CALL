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

@Composable
fun Title(text: String, sub: String? = null) {
    val c = LocalIos.current
    Column(Modifier.padding(start = 20.dp, top = 12.dp, bottom = 8.dp)) {
        Text(text, fontSize = 34.sp, fontWeight = FontWeight.Bold, color = c.text)
        if (sub != null) Text(sub, fontSize = 12.sp, color = c.sub)
    }
}

/* ---------------- Klaviatura ---------------- */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DialerScreen(number: String, onNumber: (String) -> Unit, contacts: List<Contact>) {
    val ctx = LocalContext.current
    val c = LocalIos.current
    val d = digits(number)
    val match = if (d.length >= 3) contacts.firstOrNull { digits(it.number).contains(d) } else null
    Column(
        Modifier.fillMaxSize().padding(bottom = 104.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.weight(1f))
        Text(
            number, fontSize = if (number.length > 12) 30.sp else 40.sp, color = c.text,
            fontWeight = FontWeight.Light, maxLines = 1, textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 24.dp)
        )
        Text(match?.name ?: " ", fontSize = 16.sp, color = c.sub, modifier = Modifier.height(24.dp))
        Spacer(Modifier.height(12.dp))
        KeyGrid(76.dp) { onNumber(number + it) }
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(22.dp), verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.size(76.dp))
            Box(
                Modifier.size(76.dp).clip(CircleShape).background(Green)
                    .clickable { placeCall(ctx, number) },
                Alignment.Center
            ) { Icon(Icons.Filled.Call, null, tint = Color.White, modifier = Modifier.size(34.dp)) }
            Box(
                Modifier.size(76.dp).clip(CircleShape).combinedClickable(
                    onClick = { if (number.isNotEmpty()) onNumber(number.dropLast(1)) },
                    onLongClick = { onNumber("") }
                ),
                Alignment.Center
            ) {
                if (number.isNotEmpty()) Icon(Icons.Filled.Backspace, null, tint = c.sub, modifier = Modifier.size(28.dp))
            }
        }
        Spacer(Modifier.weight(0.4f))
    }
}

/* ---------------- Kontaktlar ---------------- */
@Composable
fun GlassSearch(q: String, onChange: (String) -> Unit) {
    val c = LocalIos.current
    Row(
        Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth().height(44.dp)
            .glass(RoundedCornerShape(22.dp)).padding(horizontal = 14.dp),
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
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Avatar(name, 44.dp)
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
                            modifier = Modifier.fillMaxWidth().background(c.top.copy(alpha = .95f))
                                .padding(horizontal = 20.dp, vertical = 4.dp)
                        )
                    }
                    items(items) { ct -> ContactRow(ct.name, ct.number) { onOpen(ct) } }
                }
            }
        }
        if (groups.isEmpty()) {
            Text("Kontaktlar topilmadi", color = c.sub, modifier = Modifier.align(Alignment.Center))
        }
        Column(Modifier.align(Alignment.CenterEnd).padding(end = 3.dp).padding(top = 80.dp, bottom = 100.dp)) {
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
        Surface(shape = RoundedCornerShape(30.dp), color = c.sheet) {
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
fun RoundAction(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, color: Color, onClick: () -> Unit) {
    val c = LocalIos.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(64.dp).clip(CircleShape).background(color).clickable(onClick = onClick), Alignment.Center) {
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

/* ---------------- So'nggilar ---------------- */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RecentsScreen(calls: List<CallItem>, contacts: List<Contact>) {
    val ctx = LocalContext.current
    val c = LocalIos.current
    var tick by remember { mutableIntStateOf(0) }
    val timeF = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val dateF = remember { SimpleDateFormat("dd.MM.yy", Locale.getDefault()) }
    Column(Modifier.fillMaxSize()) {
        Title("So'nggilar", "Bloklash uchun raqamni uzoq bosing")
        if (calls.isEmpty()) {
            Text("Qo'ng'iroqlar tarixi bo'sh", color = c.sub, modifier = Modifier.padding(32.dp))
        }
        LazyColumn(contentPadding = PaddingValues(bottom = 110.dp)) {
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
                    ).padding(horizontal = 20.dp, vertical = 10.dp),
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

/* ---------------- Ovozli pochta ---------------- */
@Composable
fun VoicemailScreen() {
    val ctx = LocalContext.current
    val c = LocalIos.current
    Column(Modifier.fillMaxSize()) {
        Title("Ovozli pochta")
        Box(Modifier.fillMaxSize().padding(bottom = 100.dp), Alignment.Center) {
            Column(
                Modifier.padding(24.dp).glass(RoundedCornerShape(30.dp)).padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Filled.Voicemail, null, tint = Blue, modifier = Modifier.size(48.dp))
                Spacer(Modifier.height(10.dp))
                Text("Ovozli xabarlarni tinglash", color = c.text, fontSize = 18.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(16.dp))
                Box(
                    Modifier.clip(RoundedCornerShape(24.dp)).background(Blue)
                        .clickable {
                            try {
                                ctx.startActivity(
                                    Intent(Intent.ACTION_CALL, Uri.fromParts("voicemail", "", null))
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            } catch (e: Exception) {
                                Toast.makeText(ctx, "Ovozli pochta mavjud emas", Toast.LENGTH_SHORT).show()
                            }
                        }.padding(horizontal = 28.dp, vertical = 12.dp)
                ) { Text("Qo'ng'iroq qilish", color = Color.White, fontSize = 16.sp) }
            }
        }
    }
}
