package com.prasteguh.netssh

import com.jcraft.jsch.JSch
import com.jcraft.jsch.Session

sealed class SshConnectResult {
    data class Connected(val session: Session) : SshConnectResult()
    data class HostKeyRejected(val pending: PendingHostKey) : SshConnectResult()
    data class Failed(val message: String) : SshConnectResult()
}

/**
 * Performs one SSH handshake. The strict host-key repository is attached before
 * connect(), so JSch validates the server identity before user authentication.
 */
object SshSessionConnector {
    fun connect(
        host: SshHost,
        password: String,
        hostKeyRepository: SecureHostKeyRepository
    ): SshConnectResult {
        var session: Session? = null
        return try {
            val newSession = JSch().getSession(host.username, host.address, host.port)
            session = newSession
            newSession.setPassword(password)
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
                SshConnectResult.Failed(
                    error.message?.takeIf { it.isNotBlank() } ?: "SSH connection failed."
                )
            }
        }
    }
}
