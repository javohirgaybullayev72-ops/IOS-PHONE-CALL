package uz.ios26.dialer

import android.Manifest
import android.app.role.RoleManager
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private var tick by mutableIntStateOf(0)
    private var incoming by mutableStateOf("")

    private val perms = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        tick++
        askDefault()
    }
    private val role = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { tick++ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        incoming = numberFrom(intent)
        setContent { IosTheme { App(tick, incoming) } }

        val need = mutableListOf(
            Manifest.permission.CALL_PHONE,
            Manifest.permission.READ_CONTACTS,
            Manifest.permission.READ_CALL_LOG,
            Manifest.permission.READ_PHONE_STATE,
            Manifest.permission.RECORD_AUDIO
        )
        if (Build.VERSION.SDK_INT >= 33) need.add(Manifest.permission.POST_NOTIFICATIONS)
        val missing = need.filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
        if (missing.isEmpty()) askDefault() else perms.launch(missing.toTypedArray())
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        incoming = numberFrom(intent)
    }

    override fun onResume() {
        super.onResume()
        tick++
    }

    private fun numberFrom(i: Intent?): String =
        i?.data?.takeIf { it.scheme == "tel" }?.schemeSpecificPart ?: ""

    /** Birlamchi telefon ilovasi sifatida tanlash so'rovi */
    private fun askDefault() {
        val rm = getSystemService(RoleManager::class.java)
        if (rm.isRoleAvailable(RoleManager.ROLE_DIALER) && !rm.isRoleHeld(RoleManager.ROLE_DIALER)) {
            role.launch(rm.createRequestRoleIntent(RoleManager.ROLE_DIALER))
        }
    }
}

@Composable
fun App(tick: Int, incoming: String) {
    val ctx = LocalContext.current
    var tab by remember { mutableIntStateOf(2) }   // 0 so'nggilar, 1 kontaktlar, 2 klaviatura
    var number by remember { mutableStateOf("") }
    var contacts by remember { mutableStateOf(emptyList<Contact>()) }
    var calls by remember { mutableStateOf(emptyList<CallItem>()) }
    var selected by remember { mutableStateOf<Contact?>(null) }
    var showRec by remember { mutableStateOf(false) }
    var showSearch by remember { mutableStateOf(false) }
    BackHandler(enabled = showRec) { showRec = false }

    LaunchedEffect(tick) {
        contacts = withContext(Dispatchers.IO) { Repo.contacts(ctx) }
        calls = withContext(Dispatchers.IO) { Repo.calls(ctx) }
    }
    LaunchedEffect(incoming) {
        if (incoming.isNotEmpty()) { number = incoming; tab = 2 }
    }

    Box(Modifier.fillMaxSize().screenBg()) {
        Box(Modifier.fillMaxSize().statusBarsPadding()) {
            when (tab) {
                0 -> UnifiedCallsScreen(calls, contacts, onOpen = { selected = it }, onRecordings = { showRec = true })
                1 -> ContactsScreen(contacts) { selected = it }
                else -> DialerScreen(
                    number,
                    onKey = { number += it },
                    onBackspace = { number = number.dropLast(1) },
                    onClear = { number = "" },
                    contacts = contacts
                )
            }
        }
        FloatingTabBar(tab, { tab = it }, { showSearch = true }, Modifier.align(Alignment.BottomCenter))
        if (showSearch) GlobalSearchOverlay(contacts, onOpen = { selected = it }, onClose = { showSearch = false })
        selected?.let { ContactDetailScreen(it, calls) { selected = null } }
        if (showRec) RecordingsScreen { showRec = false }
    }
}
