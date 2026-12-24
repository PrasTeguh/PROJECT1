package com.prasteguh.netssh

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val TerminalBg = Color(0xFF101722)
private val TerminalText = Color(0xFFE3EAF4)

@Composable
fun TerminalScreen(
    hostName: String,
    output: String,
    connected: Boolean,
    error: String?,
    onSend: (String) -> Unit,
    onDisconnect: () -> Unit
) {
    var command by remember { mutableStateOf("") }
    val scroll = rememberScrollState()
    LaunchedEffect(output) { scroll.animateScrollTo(scroll.maxValue) }

    Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFFF6F7FB)) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(hostName, color = Color(0xFF172033), fontSize = 18.sp)
                    Text(
                        if (connected) "SSH terminal connected" else "SSH terminal disconnected",
                        color = if (connected) Color(0xFF21966B) else Color(0xFFCB3D48),
                        fontSize = 12.sp
                    )
                }
                Button(
                    onClick = onDisconnect,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFCB3D48))
                ) { Text("Disconnect") }
            }

            Box(
                modifier = Modifier.weight(1f).fillMaxWidth()
                    .background(TerminalBg, RoundedCornerShape(12.dp))
                    .verticalScroll(scroll).padding(14.dp)
            ) {
                Text(
                    output.ifEmpty { "Connected. Terminal output will appear here.\n" },
                    color = TerminalText,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
            }

            error?.let { Text(it, color = Color(0xFFCB3D48), fontSize = 12.sp) }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = command,
                    onValueChange = { command = it },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    label = { Text("Command") },
                    enabled = connected,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = {
                        if (command.isNotEmpty() && connected) {
                            onSend(command + "\n")
                            command = ""
                        }
                    })
                )
                Button(
                    onClick = {
                        if (command.isNotEmpty()) {
                            onSend(command + "\n")
                            command = ""
                        }
                    },
                    enabled = connected && command.isNotEmpty(),
                    modifier = Modifier.height(56.dp)
                ) { Text("Send") }
            }
        }
    }
}
