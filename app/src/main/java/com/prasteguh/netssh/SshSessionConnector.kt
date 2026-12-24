package com.prasteguh.netssh

import com.jcraft.jsch.JSch
import com.jcraft.jsch.Session

sealed class SshConnectResult {
    data class Connected(val session: Session) : SshConnectResult()
    data class HostKeyRejected(val pending: PendingHostKey) : SshConnectResult()
    data class Failed(val message: String) : SshConnectResult()
}

/**
 * Performs one SSH handshake. Strict host-key verification is configured before
 * connect(), so the server identity is checked before user authentication.
 */
object SshSessionConnector {
    fun connect(
        host: SshHost,
        authentication: SshAuthentication,
        hostKeyRepository: SecureHostKeyRepository
    ): SshConnectResult {
        var session: Session? = null
        return try {
            val jsch = JSch()
            when (authentication) {
                is SshAuthentication.Password -> Unit
                is SshAuthentication.PrivateKey -> {
                    require(authentication.privateKeyBytes.isNotEmpty()) {
                        "The selected private key file is empty."
                    }
                    val passphraseBytes = authentication.passphrase
                        ?.takeIf { it.isNotEmpty() }
                        ?.toByteArray(Charsets.UTF_8)
                    try {
                        jsch.addIdentity(
                            "netssh-imported-key",
                            authentication.privateKeyBytes,
                            null,
                            passphraseBytes
                        )
                    } finally {
                        passphraseBytes?.fill(0)
                    }
                }
            }

            val newSession = jsch.getSession(host.username, host.address, host.port)
            session = newSession
            when (authentication) {
                is SshAuthentication.Password -> {
                    newSession.setPassword(authentication.value)
                    newSession.setConfig("PreferredAuthentications", "password,keyboard-interactive")
                }
                is SshAuthentication.PrivateKey -> {
                    newSession.setConfig("PreferredAuthentications", "publickey")
                }
            }
            newSession.setTimeout(15_000)
            SshConnectionSecurity.configure(newSession, host, hostKeyRepository)
            newSession.connect(15_000)
            SshConnectResult.Connected(newSession)
        } catch (error: Exception) {
            session?.disconnect()
            val pending = hostKeyRepository.pendingHostKey()
            if (pending != null) {
                SshConnectResult.HostKeyRejected(pending)
            } else {
                val safeMessage = when {
                    error.message?.contains("passphrase", ignoreCase = true) == true ->
                        "Unable to unlock this private key. Check its passphrase and key format."
                    error.message?.contains("identity", ignoreCase = true) == true ->
                        "The selected private key could not be read. Check its format."
                    else -> error.message?.takeIf { it.isNotBlank() }
                        ?: "SSH authentication or connection failed."
                }
                SshConnectResult.Failed(safeMessage)
            }
        }
    }
}
