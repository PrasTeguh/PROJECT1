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
        val session = try {
            JSch().getSession(host.username, host.address, host.port).apply {
                setPassword(password)
                timeout = 15_000
                SshConnectionSecurity.configure(this, host, hostKeyRepository)
                connect(15_000)
            }
        } catch (error: Exception) {
            val pending = hostKeyRepository.pendingHostKey()
            if (pending != null) {
                return SshConnectResult.HostKeyRejected(pending)
            }
            return SshConnectResult.Failed(
                error.message?.takeIf { it.isNotBlank() } ?: "SSH connection failed."
            )
        }
        return SshConnectResult.Connected(session)
    }
}
