package com.prasteguh.netssh.security

import com.jcraft.jsch.JSch
import com.jcraft.jsch.JSchException
import com.prasteguh.netssh.SshHost
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Performs the SSH transport handshake with strict host-key verification enabled.
 *
 * TASK-SSH-03 deliberately does not authenticate the user. PreferredAuthentications=none
 * lets the server identity be checked first and then stops before password/private-key auth.
 * A later authentication task can replace this probe with a fully authenticated session.
 */
class HostConnectionService(
    private val trustedHosts: TrustedHostKeyStore,
    private val approval: HostKeyApproval,
    private val connectTimeoutMs: Int = 15_000
) {
    sealed interface Result {
        data object HostVerified : Result
        data object AuthenticationRequired : Result
        data object RejectedOrChangedHostKey : Result
        data class Failed(val reason: String) : Result
    }

    suspend fun verifyHost(host: SshHost): Result = withContext(Dispatchers.IO) {
        val jsch = JSch()
        val verifier = HostKeyVerifier(trustedHosts, approval)
        verifier.configure(jsch)

        var session: com.jcraft.jsch.Session? = null
        try {
            session = jsch.getSession(host.username, host.address, host.port)
            verifier.configureSession(session)
            // Do not send credentials in TASK-SSH-03. This still performs the SSH
            // key exchange, so JSch must validate the server host key before auth.
            session.setConfig("PreferredAuthentications", "none")
            session.connect(connectTimeoutMs)
            Result.HostVerified
        } catch (error: JSchException) {
            val message = error.message.orEmpty()
            when {
                message.contains("Auth fail", ignoreCase = true) ->
                    Result.AuthenticationRequired
                message.contains("reject", ignoreCase = true) ||
                    message.contains("hostkey", ignoreCase = true) ->
                    Result.RejectedOrChangedHostKey
                else -> Result.Failed(message.ifBlank { "SSH handshake failed." })
            }
        } catch (error: Exception) {
            Result.Failed(error.message ?: "Unable to verify SSH host.")
        } finally {
            session?.disconnect()
        }
    }
}
