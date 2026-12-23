package com.prasteguh.netssh

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * Reusable approval UI for a pending JSch host key.
 * The caller must show this only after JSch has stopped at host-key verification
 * and before retrying a session with authentication credentials.
 */
@Composable
fun HostKeyApprovalDialog(
    pending: PendingHostKey,
    onApproveUnknownKey: () -> Unit,
    onReject: () -> Unit
) {
    val isChanged = pending.state == HostKeyCheckState.CHANGED

    AlertDialog(
        onDismissRequest = onReject,
        title = {
            Text(
                if (isChanged) "Server identity changed" else "Trust this SSH server?",
                fontWeight = FontWeight.Bold,
                color = if (isChanged) Color(0xFFB3261E) else MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    if (isChanged) {
                        "The server is presenting a different host key from the one previously trusted. The connection is blocked."
                    } else {
                        "This server is not yet trusted. Verify this fingerprint with your administrator using a trusted channel before approving it."
                    }
                )
                Text("Host: ${pending.hostKeyAddress}", fontWeight = FontWeight.SemiBold)
                Text("Key type: ${pending.keyType}")
                Text("SHA-256 fingerprint", fontWeight = FontWeight.SemiBold)
                Text(pending.fingerprintSha256, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(2.dp))
                if (isChanged) {
                    Text(
                        "Do not continue if you did not expect this change. Remove the old trust record only after independently verifying the new key.",
                        color = Color(0xFFB3261E)
                    )
                }
            }
        },
        confirmButton = {
            if (isChanged) {
                TextButton(onClick = onReject) { Text("Disconnect") }
            } else {
                Button(
                    onClick = onApproveUnknownKey,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) { Text("Trust and continue") }
            }
        },
        dismissButton = {
            if (!isChanged) TextButton(onClick = onReject) { Text("Reject") }
        }
    )
}
