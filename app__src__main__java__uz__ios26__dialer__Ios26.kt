package uz.ios26.dialer

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.provider.CallLog
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Voicemail
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun isSameNumber(a: String, b: String): Boolean {
    val x = digits(a)
    val y = digits(b)
    if (x.isEmpty() || y.isEmpty()) return false
    return x == y || (x.length >= 7 && y.length >= 7 && x.takeLast(7) == y.takeLast(7))
}

private fun Modifier.blockTouchesBelow(): Modifier = composed {
    this.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }
}

/* ---------------- Suzuvchi pastki panel (iOS 26) ---------------- */
@Composable
fun FloatingTabBar(tab: Int, onTab: (Int) -> Unit, onSearch: () -> Unit, modifier: Modifier = Modifier) {
    val c = LocalIos.current
    val items = listOf(
        Icons.Filled.AccessTime to "So'nggilar",
        Icons.Filled.Person to "Kontaktlar",
        Icons.Filled.Dialpad to "Klaviatura"
    )
    Row(
        modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(Modifier.weight(1f).height(64.dp).liquid(RoundedCornerShape(32.dp)).padding(5.dp)) {
            items.forEachIndexed { i, item ->
                val sel = tab == i
                Column(
                    Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(27.dp))
                        .background(if (sel) Blue.copy(alpha = 0.18f) else Color.Transparent)
                        .clickable { onTab(i) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(item.first, null, tint = if (sel) Blue else c.text, modifier = Modifier.size(24.dp))
                    Text(item.second, fontSize = 11.sp, color = if (sel) Blue else c.text, maxLines = 1)
                }
            }
        }
        Spacer(Modifier.width(10.dp))
        Box(Modifier.size(64.dp).liquid(CircleShape).clickable(onClick = onSearch), Alignment.Center) {
            Icon(Icons.Filled.Search, null, tint = c.text, modifier = Modifier.size(26.dp))
        }
    }
}

/* ---------------- Yagona "Qo'ng'iroqlar" ro'yxati (iOS 26 Unified) ---------------- */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun UnifiedCallsScreen(
    calls: List<CallItem>,
    contacts: List<Contact>,
    onOpen: (Contact) -> Unit,
    onRecordings: () -> Unit
) {
    val ctx = LocalContext.current
    val c = LocalIos.current
    var tick by remember { mutableIntStateOf(0) }
    var onlyMissed by remember { mutableStateOf(false) }
    val timeF = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val dateF = remember { SimpleDateFormat("dd.MM.yy", Locale.getDefault()) }
    val fav = contacts.filter { it.starred }
    val shown = if (onlyMissed) calls.filter {
        it.type == CallLog.Calls.MISSED_TYPE || it.type == CallLog.Calls.REJECTED_TYPE
    } else calls

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                Modifier.height(42.dp).liquid(RoundedCornerShape(21.dp)).clickable { onRecordings() }
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.FiberManualRecord, null, tint = Red, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(6.dp))
                Text("Yozuvlar", fontSize = 16.sp, color = c.text)
            }
            Text(
                if (onlyMissed) "O'tkazib yuborilgan" else "Qo'ng'iroqlar",
                modifier = Modifier.weight(1f), textAlign = TextAlign.Center,
                fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = c.text
            )
            Box(
                Modifier.size(42.dp).clip(CircleShape)
                    .background(if (onlyMissed) Blue else Blue.copy(alpha = 0.85f))
                    .clickable { onlyMissed = !onlyMissed },
                Alignment.Center
            ) { Icon(Icons.Filled.FilterList, null, tint = Color.White, modifier = Modifier.size(22.dp)) }
        }

        LazyColumn(contentPadding = PaddingValues(bottom = 120.dp)) {
            if (fav.isNotEmpty() && !onlyMissed) {
                item {
                    Text(
                        "Sevimlilar", fontSize = 13.sp, color = c.sub, fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 22.dp, top = 6.dp, bottom = 6.dp)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(fav) { ct ->
                            Column(
                                Modifier.clickable { onOpen(ct) }.width(66.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Avatar(ct.name, 62.dp)
                                Text(
                                    ct.name.substringBefore(' '), fontSize = 12.sp, color = c.text,
                                    maxLines = 1, modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
            }
            item {
                Row(
                    Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth()
                        .liquid(RoundedCornerShape(22.dp)).clickable { callVoicemail(ctx) }
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Voicemail, null, tint = Blue, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(14.dp))
                    Text("Ovozli pochta", fontSize = 17.sp, color = c.text, fontWeight = FontWeight.Medium)
                }
            }
            if (shown.isEmpty()) {
                item { Text("Qo'ng'iroqlar tarixi bo'sh", color = c.sub, modifier = Modifier.padding(32.dp)) }
            }
            items(shown) { call ->
                val ct = contacts.firstOrNull { x -> isSameNumber(x.number, call.number) }
                val name = call.name?.takeIf { n -> n.isNotBlank() } ?: Repo.nameOf(contacts, call.number)
                    ?: call.number.ifBlank { "Noma'lum" }
                val missed = call.type == CallLog.Calls.MISSED_TYPE || call.type == CallLog.Calls.REJECTED_TYPE
                val label = when (call.type) {
                    CallLog.Calls.INCOMING_TYPE -> "kiruvchi"
                    CallLog.Calls.OUTGOING_TYPE -> "chiquvchi"
                    CallLog.Calls.MISSED_TYPE -> "o'tkazib yuborilgan"
                    CallLog.Calls.REJECTED_TYPE -> "rad etilgan"
                    else -> "qo'ng'iroq"
                }
                val blocked = tick >= 0 && Prefs.isBlocked(ctx, call.number)
                val d = Date(call.date)
                val whenText = if (System.currentTimeMillis() - call.date < 86_400_000L) timeF.format(d) else dateF.format(d)
                Column {
                    Row(
                        Modifier.fillMaxWidth().combinedClickable(
                            onClick = { if (ct != null) onOpen(ct) else placeCall(ctx, call.number) },
                            onLongClick = {
                                val b = Prefs.toggle(ctx, call.number)
                                tick++
                                Toast.makeText(ctx, if (b) "Bloklandi" else "Blokdan chiqarildi", Toast.LENGTH_SHORT).show()
                            }
                        ).padding(horizontal = 18.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Avatar(name, 46.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                name, fontSize = 17.sp, maxLines = 1, fontWeight = FontWeight.Medium,
                                color = if (missed) Red else c.text
                            )
                            Text(label + if (blocked) " · bloklangan" else "", fontSize = 13.sp, color = c.sub, maxLines = 1)
                        }
                        Text(whenText, fontSize = 14.sp, color = c.sub)
                        Spacer(Modifier.width(10.dp))
                        Box(
                            Modifier.size(38.dp).liquid(CircleShape).clickable { placeCall(ctx, call.number) },
                            Alignment.Center
                        ) { Icon(Icons.Filled.Call, null, tint = Blue, modifier = Modifier.size(18.dp)) }
                    }
                    Box(Modifier.fillMaxWidth().padding(start = 76.dp).height(0.5.dp).background(c.sub.copy(alpha = 0.25f)))
                }
            }
        }
    }
}

/* ---------------- Kontakt sahifasi (iOS 26) ---------------- */
@Composable
fun ContactDetailScreen(ct: Contact, calls: List<CallItem>, onBack: () -> Unit) {
    val ctx = LocalContext.current
    BackHandler(onBack = onBack)
    val hist = calls.filter { isSameNumber(it.number, ct.number) }.take(10)
    val df = remember { SimpleDateFormat("dd.MM.yyyy · HH:mm", Locale.getDefault()) }
    val bg = Brush.verticalGradient(
        listOf(Color(0xFFC9C2EE), Color(0xFF9BB5E8), Color(0xFF8E7FCB), Color(0xFF3B3380))
    )
    Box(Modifier.fillMaxSize().background(bg).blockTouchesBelow()) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                .verticalScroll(rememberScrollState()).padding(horizontal = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(Modifier.fillMaxWidth().padding(top = 10.dp)) {
                Box(Modifier.size(44.dp).liquid(CircleShape).clickable { onBack() }, Alignment.Center) {
                    Icon(Icons.Filled.ArrowBack, null, tint = Color.White, modifier = Modifier.size(22.dp))
                }
            }
            Spacer(Modifier.height(18.dp))
            Box(Modifier.size(150.dp).liquid(CircleShape), Alignment.Center) {
                Text(
                    ct.name.firstOrNull()?.uppercase() ?: "#",
                    fontSize = 72.sp, fontWeight = FontWeight.Light, color = Color.White
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                ct.name, fontSize = 32.sp, fontWeight = FontWeight.Medium, color = Color.White,
                textAlign = TextAlign.Center
            )
            Text(ct.number, fontSize = 16.sp, color = Color.White.copy(alpha = 0.8f))
            Spacer(Modifier.height(22.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                DetailAction(Icons.Filled.Sms, "xabar") {
                    ctx.startActivity(
                        android.content.Intent(
                            android.content.Intent.ACTION_SENDTO,
                            android.net.Uri.fromParts("smsto", ct.number, null)
                        ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
                DetailAction(Icons.Filled.Call, "qo'ng'iroq") { placeCall(ctx, ct.number) }
                DetailAction(Icons.Filled.ContentCopy, "nusxa") {
                    val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("raqam", ct.number))
                    Toast.makeText(ctx, "Raqam nusxalandi", Toast.LENGTH_SHORT).show()
                }
            }
            Spacer(Modifier.height(22.dp))
            Column(
                Modifier.fillMaxWidth().liquid(RoundedCornerShape(26.dp)).padding(horizontal = 18.dp, vertical = 14.dp)
            ) {
                Text("Qo'ng'iroqlar tarixi", fontSize = 13.sp, color = Color.White.copy(alpha = 0.75f), fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                if (hist.isEmpty()) {
                    Text("Tarix bo'sh", color = Color.White, fontSize = 15.sp, modifier = Modifier.padding(vertical = 8.dp))
                }
                hist.forEachIndexed { i, h ->
                    val label = when (h.type) {
                        CallLog.Calls.INCOMING_TYPE -> "Kiruvchi qo'ng'iroq"
                        CallLog.Calls.OUTGOING_TYPE -> "Chiquvchi qo'ng'iroq"
                        CallLog.Calls.MISSED_TYPE -> "O'tkazib yuborilgan"
                        CallLog.Calls.REJECTED_TYPE -> "Rad etilgan"
                        else -> "Qo'ng'iroq"
                    }
                    Row(Modifier.fillMaxWidth().padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(label, color = Color.White, fontSize = 15.sp, modifier = Modifier.weight(1f))
                        Text(df.format(Date(h.date)), color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp)
                    }
                    if (i < hist.size - 1) {
                        Box(Modifier.fillMaxWidth().height(0.5.dp).background(Color.White.copy(alpha = 0.3f)))
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun DetailAction(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(66.dp).liquid(CircleShape).clickable(onClick = onClick), Alignment.Center) {
            Icon(icon, null, tint = Color.White, modifier = Modifier.size(28.dp))
        }
        Spacer(Modifier.height(6.dp))
        Text(label, fontSize = 12.sp, color = Color.White.copy(alpha = 0.85f))
    }
}

/* ---------------- Qidiruv (pastdagi dumaloq tugma) ---------------- */
@Composable
fun GlobalSearchOverlay(contacts: List<Contact>, onOpen: (Contact) -> Unit, onClose: () -> Unit) {
    val c = LocalIos.current
    BackHandler(onBack = onClose)
    var q by remember { mutableStateOf("") }
    val list = if (q.isBlank()) emptyList() else contacts.filter {
        it.name.contains(q, true) || it.number.contains(q) || (digits(q).isNotEmpty() && digits(it.number).contains(digits(q)))
    }
    Column(Modifier.fillMaxSize().screenBg().blockTouchesBelow().statusBarsPadding().navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(end = 18.dp, top = 12.dp), horizontalArrangement = Arrangement.End) {
            Text("Yopish", color = Blue, fontSize = 17.sp, modifier = Modifier.clickable { onClose() }.padding(8.dp))
        }
        GlassSearch(q) { q = it }
        if (q.isNotBlank() && list.isEmpty()) {
            Text("Hech narsa topilmadi", color = c.sub, modifier = Modifier.padding(32.dp))
        }
        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
            items(list) { ct -> ContactRow(ct.name, ct.number) { onOpen(ct) } }
        }
    }
}
