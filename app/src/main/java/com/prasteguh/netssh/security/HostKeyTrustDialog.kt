package com.prasteguh.netssh.security

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue

/**
 * Shows the SSH server identity before JSch is allowed to continue authentication.
 * Dismissal is a rejection; no key is trusted unless Approve is explicitly selected.
 */
@Composable
fun HostKeyTrustDialog(coordinator: HostKeyApprovalCoordinator) {
    val prompt by coordinator.pendingPrompt.collectAsState()
    prompt?.let { hostKey ->
        AlertDialog(
            onDismissRequest = { coordinator.resolve(false) },
            title = { Text("Verify SSH host key") },
            text = {
                androidx.compose.foundation.layout.Column {
                    Text("This server is presenting a host key that is not trusted yet.")
                    Text("Host: ${hostKey.host}")
                    Text("Algorithm: ${hostKey.algorithm}")
                    Text("SHA-256 fingerprint:")
                    Text(hostKey.fingerprint)
                    Text("Only approve this key if its fingerprint matches a value provided by your server administrator.")
                }
            },
            confirmButton = {
                Button(onClick = { coordinator.resolve(true) }) {
                    Text("Trust host")
                }
            },
            dismissButton = {
                TextButton(onClick = { coordinator.resolve(false) }) {
                    Text("Reject")
                }
            }
        )
    }
}
