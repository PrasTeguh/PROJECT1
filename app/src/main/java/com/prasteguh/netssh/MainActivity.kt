package com.prasteguh.netssh

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Ink = Color(0xFF172033)
private val Muted = Color(0xFF7B8495)
private val Blue = Color(0xFF3267E3)
private val Canvas = Color(0xFFF6F7FB)
private val Line = Color(0xFFE9ECF2)
private val Green = Color(0xFF21966B)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                NetSshApp()
            }
        }
    }
}

@Composable
private fun NetSshApp() {
    var selectedTab by remember { mutableIntStateOf(0) }
    Surface(modifier = Modifier.fillMaxSize(), color = Canvas) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.weight(1f)) {
                when (selectedTab) {
                    0 -> DashboardScreen(onAddHost = { selectedTab = 1 })
                    1 -> HostsScreen()
                    2 -> ActivityScreen()
                    else -> SettingsScreen()
                }
            }
            NavigationBar(
                containerColor = Color.White,
                tonalElevation = 0.dp
            ) {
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

@Composable
private fun DashboardScreen(onAddHost: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 22.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        Spacer(Modifier.height(18.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(42.dp).clip(RoundedCornerShape(13.dp))
                    .background(Blue),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.Terminal, contentDescription = null, tint = Color.White)
            }
            Spacer(Modifier.width(11.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("NetSSH", color = Ink, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                Text("Secure connection workspace", color = Muted, fontSize = 12.sp)
            }
            Box(
                modifier = Modifier.size(40.dp).clip(CircleShape)
                    .background(Color.White).border(1.dp, Line, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.Wifi, contentDescription = "Connection status", tint = Green)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text("Good evening", color = Muted, fontSize = 13.sp)
            Text("Your workspace", color = Ink, fontSize = 27.sp, fontWeight = FontWeight.Bold)
            Text("Manage your remote connections in one place.", color = Muted, fontSize = 13.sp)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MetricCard(
                modifier = Modifier.weight(1f),
                icon = Icons.Outlined.Computer,
                value = "0",
                label = "Saved hosts"
            )
            MetricCard(
                modifier = Modifier.weight(1f),
                icon = Icons.Outlined.Dns,
                value = "0",
                label = "Active sessions"
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Quick connect",
                modifier = Modifier.weight(1f),
                color = Ink,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text("SSH", color = Blue, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }

        Column(
            modifier = Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Color.White)
                .border(1.dp, Line, RoundedCornerShape(18.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier.size(42.dp).clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFEDF2FF)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Outlined.Terminal, contentDescription = null, tint = Blue)
            }
            Text("Connect to a server", color = Ink, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text(
                "Add your first host to start a secure SSH session.",
                color = Muted,
                fontSize = 13.sp,
                lineHeight = 19.sp
            )
            Button(
                onClick = onAddHost,
                shape = RoundedCornerShape(11.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Blue),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Add your first host", fontWeight = FontWeight.SemiBold)
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Key, contentDescription = null, tint = Muted, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(8.dp))
            Text("Your credentials stay on this device.", color = Muted, fontSize = 11.sp)
        }
    }
}

@Composable
private fun MetricCard(
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    label: String
) {
    Column(
        modifier = modifier.clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .border(1.dp, Line, RoundedCornerShape(16.dp))
            .padding(15.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(icon, contentDescription = null, tint = Blue, modifier = Modifier.size(20.dp))
        Text(value, color = Ink, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text(label, color = Muted, fontSize = 11.sp)
    }
}

@Composable
private fun HostsScreen() {
    Column(
        modifier = Modifier.fillMaxSize().padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        Text("Hosts", color = Ink, fontSize = 27.sp, fontWeight = FontWeight.Bold)
        Text("Your saved servers and network devices.", color = Muted, fontSize = 13.sp)
        Box(
            modifier = Modifier.fillMaxWidth().weight(1f),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Outlined.Computer, contentDescription = null, tint = Muted, modifier = Modifier.size(38.dp))
                Text("No hosts yet", color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                Text("Hosts you add will appear here.", color = Muted, fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun ActivityScreen() {
    SimplePage(
        title = "Activity",
        subtitle = "Your recent connection history.",
        icon = Icons.Outlined.History,
        message = "No recent activity"
    )
}

@Composable
private fun SettingsScreen() {
    SimplePage(
        title = "Settings",
        subtitle = "Manage your app preferences.",
        icon = Icons.Outlined.Key,
        message = "Settings will be available here."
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
        Spacer(Modifier.height(35.dp))
        Box(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                .background(Color.White).border(1.dp, Line, RoundedCornerShape(18.dp))
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(icon, contentDescription = null, tint = Muted, modifier = Modifier.size(30.dp))
                Text(message, color = Ink, fontWeight = FontWeight.Medium)
            }
        }
    }
}
