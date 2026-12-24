package com.prasteguh.netssh

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jcraft.jsch.Session
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val Ink = Color(0xFF172033)
private val Muted = Color(0xFF7B8495)
private val Blue = Color(0xFF3267E3)
private val Canvas = Color(0xFFF6F7FB)
private val Line = Color(0xFFE9ECF2)
private val Green = Color(0xFF21966B)

private fun clearAuthentication(authentication: SshAuthentication?) {
    if (authentication is SshAuthentication.PrivateKey) {
        authentication.privateKeyBytes.fill(0)
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { NetSshApp() } }
    }
}

@Composable
private fun NetSshApp() {
    val context = LocalContext.current
    val store = remember { HostStore(context.applicationContext) }
    val hosts = remember { mutableStateListOf<SshHost>() }
    var selectedTab by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    val hostKeyRepository = remember { SecureHostKeyRepository(store) }
    val credentialVault = remember { CredentialVault(context.applicationContext) }
    var rememberCredentials by remember { mutableStateOf(false) }
    var usingSavedCredential by remember { mutableStateOf(false) }
    var credentialHost by remember { mutableStateOf<SshHost?>(null) }
    var password by remember { mutableStateOf("") }
    var keyHost by remember { mutableStateOf<SshHost?>(null) }
    var privateKeyBytes by remember { mutableStateOf<ByteArray?>(null) }
    var keyPassphrase by remember { mutableStateOf("") }
    var pendingAuthentication by remember { mutableStateOf<SshAuthentication?>(null) }
    var pendingHostKey by remember { mutableStateOf<PendingHostKey?>(null) }
    var pendingHost by remember { mutableStateOf<SshHost?>(null) }
    var connectionError by remember { mutableStateOf<String?>(null) }
    var connecting by remember { mutableStateOf(false) }
    var activeSession by remember { mutableStateOf<Session?>(null) }
    var activeHost by remember { mutableStateOf<SshHost?>(null) }
    var terminalController by remember { mutableStateOf<SshTerminalController?>(null) }
    var terminalOutput by remember { mutableStateOf("") }
    var terminalConnected by remember { mutableStateOf(false) }
    var terminalError by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        onDispose { terminalController?.close() }
    }

    val privateKeyPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        val host = keyHost
        if (uri == null) {
            keyHost = null
        } else if (host != null) {
            try {
                val bytes = context.contentResolver.openInputStream(uri)?.use {
                    BoundedPrivateKeyReader.read(it)
                } ?: throw IllegalStateException("Unable to read the selected private key file.")
                privateKeyBytes?.fill(0)
                privateKeyBytes = bytes
                keyPassphrase = ""
                connectionError = null
            } catch (error: Exception) {
                connectionError = error.message ?: "Unable to read private key file."
                keyHost = null
            }
        }
    }

    fun startConnection(host: SshHost, authentication: SshAuthentication) {
        pendingAuthentication = authentication
        connecting = true
        connectionError = null
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                SshSessionConnector.connect(host, authentication, hostKeyRepository)
            }
            connecting = false
            when (result) {
                is SshConnectResult.Connected -> {
                    try {
                        if (rememberCredentials) credentialVault.save(host, authentication)
                        else credentialVault.delete(host)
                        usingSavedCredential = false
                        val terminal = withContext(Dispatchers.IO) {
                            SshTerminalController.open(
                                session = result.session,
                                onOutput = { chunk ->
                                    scope.launch {
                                        terminalOutput = (terminalOutput + chunk).takeLast(120_000)
                                    }
                                },
                                onClosed = { reason ->
                                    scope.launch {
                                        terminalConnected = false
                                        if (reason != null) terminalError = "Terminal stream closed: $reason"
                                    }
                                }
                            )
                        }
                        terminalController = terminal
                        terminalOutput = ""
                        terminalError = null
                        terminalConnected = true
                        activeSession = result.session
                        activeHost = host
                        credentialHost = null
                        password = ""
                        privateKeyBytes?.fill(0)
                        privateKeyBytes = null
                        keyPassphrase = ""
                        keyHost = null
                        clearAuthentication(pendingAuthentication)
                        pendingAuthentication = null
                        pendingHostKey = null
                    } catch (error: Exception) {
                        result.session.disconnect()
                        clearAuthentication(authentication)
                        pendingAuthentication = null
                        password = ""
                        keyPassphrase = ""
                        connectionError = error.message?.take(180)
                            ?: "SSH connected, but the interactive terminal could not be opened."
                    }
                }
                is SshConnectResult.HostKeyRejected -> {
                    pendingHost = host
                    credentialHost = null
                    pendingHostKey = result.pending
                }
                is SshConnectResult.Failed -> {
                    clearAuthentication(authentication)
                    pendingAuthentication = null
                    password = ""
                    keyPassphrase = ""
                    connectionError = result.message
                }
            }
        }
    }

    LaunchedEffect(Unit) { hosts.addAll(store.getHosts()) }

    Surface(modifier = Modifier.fillMaxSize(), color = Canvas) {
        if (terminalController != null) {
            TerminalScreen(
                hostName = activeHost?.name ?: "SSH terminal",
                output = terminalOutput,
                connected = terminalConnected,
                error = terminalError,
                onSend = { text ->
                    val controller = terminalController
                    if (controller != null) {
                        scope.launch {
                            try {
                                withContext(Dispatchers.IO) { controller.send(text) }
                            } catch (error: Exception) {
                                terminalError = error.message ?: "Unable to send terminal input."
                                terminalConnected = false
                            }
                        }
                    }
                },
                onDisconnect = {
                    val controller = terminalController
                    terminalController = null
                    terminalConnected = false
                    activeSession = null
                    activeHost = null
                    scope.launch { withContext(Dispatchers.IO) { controller?.close() } }
                }
            )
        } else {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.weight(1f)) {
                when (selectedTab) {
                    0 -> DashboardScreen(hostCount = hosts.size, onAddHost = { selectedTab = 1 })
                    1 -> HostsScreen(
                        hosts = hosts,
                        onSave = { host ->
                            val saved = store.addHost(host)
                            hosts.add(saved)
                        },
                        onDelete = { host ->
                            store.deleteHost(host.id)
                            credentialVault.delete(host)
                            hosts.remove(host)
                        },
                        onConnect = { host ->
                            connectionError = null
                            val savedAuthentication = credentialVault.load(host)
                            if (savedAuthentication != null) {
                                usingSavedCredential = true
                                rememberCredentials = true
                                startConnection(host, savedAuthentication)
                            } else if (host.authMethod == "SSH Key") {
                                rememberCredentials = false
                                keyHost = host
                                privateKeyBytes?.fill(0)
                                privateKeyBytes = null
                                keyPassphrase = ""
                                privateKeyPicker.launch(arrayOf("*/*"))
                            } else {
                                rememberCredentials = false
                                credentialHost = host
                                password = ""
                            }
                        }
                    )
                    2 -> SimplePage("Activity", "Your recent connection history.", Icons.Outlined.History, "No recent activity")
                    else -> SimplePage("Settings", "Manage your app preferences.", Icons.Outlined.Key, "Settings will be available here.")
                }
            }
            NavigationBar(containerColor = Color.White, tonalElevation = 0.dp) {
                val items = listOf(
                    Triple("Home", Icons.Outlined.Home, 0),
                    Triple("Hosts", Icons.Outlined.Computer, 1),
                    Triple("Activity", Icons.Outlined.History, 2),
                    Triple("Settings", Icons.Outlined.MoreHoriz, 3)
                )
                items.forEach { (label, icon, index) ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label, fontSize = 11.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Blue,
                            selectedTextColor = Blue,
                            indicatorColor = Color(0xFFEDF2FF),
                            unselectedIconColor = Muted,
                            unselectedTextColor = Muted
                        )
                    )
                }
            }
        }
        }
    }

    credentialHost?.let { host ->
        AlertDialog(
            onDismissRequest = {
                if (!connecting) {
                    credentialHost = null
                    password = ""
                }
            },
            title = { Text("Connect to ${host.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("${host.username}@${host.address}:${host.port}", color = Muted, fontSize = 12.sp)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(checked = rememberCredentials, onCheckedChange = { rememberCredentials = it })
                        Column {
                            Text("Ingat kredensial", color = Ink, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            Text("Simpan terenkripsi di perangkat ini", color = Muted, fontSize = 11.sp)
                        }
                    }
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    connectionError?.let { Text(it, color = Color(0xFFCB3D48), fontSize = 12.sp) }
                    if (connecting) CircularProgressIndicator(modifier = Modifier.size(24.dp))
                }
            },
            confirmButton = {
                Button(
                    enabled = password.isNotEmpty() && !connecting,
                    onClick = { startConnection(host, SshAuthentication.Password(password)) },
                    colors = ButtonDefaults.buttonColors(containerColor = Blue)
                ) { Text(if (connecting) "Connecting…" else "Connect") }
            },
            dismissButton = {
                TextButton(enabled = !connecting, onClick = {
                    credentialHost = null
                    password = ""
                }) { Text("Cancel") }
            }
        )
    }

    pendingHostKey?.let { pending ->
        HostKeyApprovalDialog(
            pending = pending,
            onApproveUnknownKey = {
                if (hostKeyRepository.approvePendingUnknownKey()) {
                    pendingHostKey = null
                    val approvedHost = pendingHost
                    val authentication = pendingAuthentication
                    pendingHost = null
                    if (approvedHost != null && authentication != null) {
                        startConnection(approvedHost, authentication)
                    }
                }
            },
            onReject = {
                hostKeyRepository.rejectPendingKey()
                pendingHostKey = null
                pendingHost = null
                clearAuthentication(pendingAuthentication)
                pendingAuthentication = null
                password = ""
                privateKeyBytes?.fill(0)
                privateKeyBytes = null
                keyPassphrase = ""
                keyHost = null
            }
        )
    }

    keyHost?.let { host ->
        val selectedKey = privateKeyBytes
        if (selectedKey != null && pendingHostKey == null) {
            AlertDialog(
                onDismissRequest = {
                    selectedKey.fill(0)
                    privateKeyBytes = null
                    keyHost = null
                    keyPassphrase = ""
                    clearAuthentication(pendingAuthentication)
                    pendingAuthentication = null
                },
                title = { Text("SSH private key") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("${host.username}@${host.address}:${host.port}", color = Muted, fontSize = 12.sp)
                        Text("Private key loaded in memory. Leave passphrase empty if the key is not encrypted.", color = Muted, fontSize = 12.sp)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Switch(checked = rememberCredentials, onCheckedChange = { rememberCredentials = it })
                            Column {
                                Text("Ingat kredensial", color = Ink, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                Text("Simpan key dan passphrase terenkripsi", color = Muted, fontSize = 11.sp)
                            }
                        }
                        OutlinedTextField(
                            value = keyPassphrase,
                            onValueChange = { keyPassphrase = it },
                            label = { Text("Key passphrase (optional)") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        connectionError?.let { Text(it, color = Color(0xFFCB3D48), fontSize = 12.sp) }
                        if (connecting) CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    }
                },
                confirmButton = {
                    Button(
                        enabled = !connecting,
                        onClick = {
                            val keyCopy = selectedKey.copyOf()
                            startConnection(host, SshAuthentication.PrivateKey(keyCopy, keyPassphrase.ifBlank { null }))
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Blue)
                    ) { Text(if (connecting) "Connecting…" else "Connect") }
                },
                dismissButton = {
                    TextButton(enabled = !connecting, onClick = {
                        selectedKey.fill(0)
                        privateKeyBytes = null
                        keyHost = null
                        keyPassphrase = ""
                        clearAuthentication(pendingAuthentication)
                        pendingAuthentication = null
                    }) { Text("Cancel") }
                }
            )
        }
    }

    if (connectionError != null && credentialHost == null && keyHost == null &&
        pendingHostKey == null && activeSession == null
    ) {
        AlertDialog(
            onDismissRequest = { connectionError = null },
            title = { Text("Connection setup failed") },
            text = { Text(connectionError ?: "Unable to continue.") },
            confirmButton = {
                TextButton(onClick = { connectionError = null }) { Text("OK") }
            }
        )
    }

}

@Composable
private fun DashboardScreen(hostCount: Int, onAddHost: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 22.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        Spacer(Modifier.height(18.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(Blue),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Outlined.Terminal, contentDescription = null, tint = Color.White) }
            Spacer(Modifier.width(11.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("NetSSH", color = Ink, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                Text("Secure connection workspace", color = Muted, fontSize = 12.sp)
            }
            Box(
                modifier = Modifier.size(40.dp).clip(CircleShape).background(Color.White)
                    .border(1.dp, Line, CircleShape),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Outlined.Wifi, contentDescription = "Connection status", tint = Green) }
        }
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text("Welcome back", color = Muted, fontSize = 13.sp)
            Text("Your workspace", color = Ink, fontSize = 27.sp, fontWeight = FontWeight.Bold)
            Text("Manage your remote connections in one place.", color = Muted, fontSize = 13.sp)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MetricCard(Modifier.weight(1f), Icons.Outlined.Computer, hostCount.toString(), "Saved hosts")
            MetricCard(Modifier.weight(1f), Icons.Outlined.Dns, "0", "Active sessions")
        }
        Text("Quick connect", color = Ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        Column(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                .background(Color.White).border(1.dp, Line, RoundedCornerShape(18.dp)).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFFEDF2FF)),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Outlined.Terminal, contentDescription = null, tint = Blue) }
            Text("Connect to a server", color = Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text("Add a host profile to prepare your first secure SSH session.", color = Muted, fontSize = 13.sp)
            Button(
                onClick = onAddHost,
                shape = RoundedCornerShape(11.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Blue),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Add new host", fontWeight = FontWeight.SemiBold)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Key, contentDescription = null, tint = Muted, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(8.dp))
            Text("Host profiles are stored locally on this device.", color = Muted, fontSize = 11.sp)
        }
    }
}

@Composable
private fun MetricCard(
    modifier: Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    label: String
) {
    Column(
        modifier = modifier.clip(RoundedCornerShape(16.dp)).background(Color.White)
            .border(1.dp, Line, RoundedCornerShape(16.dp)).padding(15.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(icon, contentDescription = null, tint = Blue, modifier = Modifier.size(20.dp))
        Text(value, color = Ink, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text(label, color = Muted, fontSize = 11.sp)
    }
}

@Composable
private fun HostsScreen(
    hosts: List<SshHost>,
    onSave: (SshHost) -> Unit,
    onDelete: (SshHost) -> Unit,
    onConnect: (SshHost) -> Unit
) {
    var showForm by remember { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 22.dp)) {
        Spacer(Modifier.height(18.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Hosts", color = Ink, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                Text("Your servers and network devices.", color = Muted, fontSize = 13.sp)
            }
            Button(
                onClick = { showForm = true },
                shape = RoundedCornerShape(11.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Blue)
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(5.dp))
                Text("Add host")
            }
        }
        Spacer(Modifier.height(20.dp))
        if (hosts.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Outlined.Computer, contentDescription = null, tint = Muted, modifier = Modifier.size(42.dp))
                    Text("No hosts yet", color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                    Text("Add a server to build your host list.", color = Muted, fontSize = 13.sp)
                    TextButton(onClick = { showForm = true }) { Text("Create host profile", color = Blue) }
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(hosts, key = { it.id }) { host ->
                    HostCard(host = host, onDelete = { onDelete(host) }, onConnect = { onConnect(host) })
                }
            }
        }
    }
    if (showForm) {
        AddHostDialog(
            onDismiss = { showForm = false },
            onSave = { host -> onSave(host); showForm = false }
        )
    }
}

@Composable
private fun HostCard(host: SshHost, onDelete: () -> Unit, onConnect: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White)
            .border(1.dp, Line, RoundedCornerShape(16.dp)).padding(15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFFEDF2FF)),
            contentAlignment = Alignment.Center
        ) { Icon(Icons.Outlined.Computer, contentDescription = null, tint = Blue) }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(host.name, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text("${host.username}@${host.address}:${host.port}", color = Muted, fontSize = 12.sp)
            Text(host.authMethod, color = Blue, fontSize = 11.sp)
            if (host.legacySshCompatibility) {
                Text("Legacy SSH compatibility enabled", color = Color(0xFF9A6415), fontSize = 10.sp)
            }
        }
        TextButton(onClick = onConnect) { Text("Connect", color = Blue, fontSize = 12.sp) }
        Icon(
            Icons.Outlined.DeleteOutline,
            contentDescription = "Delete host",
            tint = Muted,
            modifier = Modifier.size(22.dp).clickable { onDelete() }.padding(1.dp)
        )
    }
}

@Composable
private fun AddHostDialog(onDismiss: () -> Unit, onSave: (SshHost) -> Unit) {
    var name by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var port by remember { mutableStateOf("22") }
    var username by remember { mutableStateOf("") }
    var authMethod by remember { mutableStateOf("Password") }
    var legacyCompatibility by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add new host", color = Ink, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Connection details", color = Muted, fontSize = 12.sp)
                HostInput(name, { name = it }, "Host name", "e.g. Office Router")
                HostInput(address, { address = it }, "IP address or hostname", "192.168.1.1")
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(modifier = Modifier.weight(0.7f)) {
                        HostInput(port, { port = it.filter(Char::isDigit).take(5) }, "Port", "22", KeyboardType.Number)
                    }
                    Box(modifier = Modifier.weight(1.3f)) {
                        HostInput(username, { username = it }, "Username", "admin")
                    }
                }
                Text("Authentication method", color = Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Password", "SSH Key").forEach { option ->
                        val selected = authMethod == option
                        Box(
                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                                .background(if (selected) Color(0xFFEDF2FF) else Canvas)
                                .border(1.dp, if (selected) Blue else Line, RoundedCornerShape(10.dp))
                                .clickable { authMethod = option }.padding(vertical = 11.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(option, color = if (selected) Blue else Muted, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Legacy SSH compatibility", color = Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Allows diffie-hellman-group14-sha1 for older devices. Modern algorithms remain enabled.",
                            color = Muted,
                            fontSize = 10.sp,
                            lineHeight = 13.sp
                        )
                    }
                    Switch(checked = legacyCompatibility, onCheckedChange = { legacyCompatibility = it })
                }
                Text(
                    "Credentials will be requested securely when connecting. They are not saved in this profile.",
                    color = Muted,
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
                error?.let { message -> Text(message, color = Color(0xFFCB3D48), fontSize = 12.sp) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val validPort = port.toIntOrNull()
                    when {
                        name.isBlank() -> error = "Enter a host name."
                        address.isBlank() -> error = "Enter an IP address or hostname."
                        username.isBlank() -> error = "Enter a username."
                        validPort == null || validPort !in 1..65535 -> error = "Port must be between 1 and 65535."
                        else -> onSave(SshHost(name = name.trim(), address = address.trim(), port = validPort, username = username.trim(), authMethod = authMethod, legacySshCompatibility = legacyCompatibility))
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Blue),
                shape = RoundedCornerShape(10.dp)
            ) { Text("Save host") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = Muted) } },
        containerColor = Color.White
    )
}

@Composable
private fun HostInput(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, fontSize = 12.sp) },
        placeholder = { Text(placeholder, fontSize = 12.sp) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(11.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Blue,
            focusedLabelColor = Blue,
            unfocusedBorderColor = Line,
            cursorColor = Blue
        )
    )
}

@Composable
private fun SimplePage(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    message: String
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        Text(title, color = Ink, fontSize = 27.sp, fontWeight = FontWeight.Bold)
        Text(subtitle, color = Muted, fontSize = 13.sp)
        Spacer(Modifier.height(25.dp))
        Box(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                .background(Color.White).border(1.dp, Line, RoundedCornerShape(18.dp)).padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(icon, contentDescription = null, tint = Muted, modifier = Modifier.size(30.dp))
                Text(message, color = Ink, fontWeight = FontWeight.Medium)
            }
        }
    }
}
