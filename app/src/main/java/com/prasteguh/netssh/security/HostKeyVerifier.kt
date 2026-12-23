package com.prasteguh.netssh.security

import com.jcraft.jsch.HostKey
import com.jcraft.jsch.HostKeyRepository
import com.jcraft.jsch.JSch
import com.jcraft.jsch.UserInfo
import java.security.MessageDigest
import java.util.Base64
import java.util.concurrent.atomic.AtomicReference

data class HostKeyPrompt(
    val host: String,
    val algorithm: String,
    val fingerprint: String
)

/**
 * Synchronous decision boundary called by JSch on the connection worker thread.
 * Implementations must marshal the prompt to the UI thread and wait for an explicit answer.
 */
fun interface HostKeyApproval {
    fun approve(prompt: HostKeyPrompt): Boolean
}

/**
 * Installs strict host-key verification for a JSch session.
 *
 * Unknown keys are accepted only after explicit approval. Changed keys are always rejected.
 * No password/private-key credential is requested or handled by this class.
 */
class HostKeyVerifier(
    private val trustedHosts: TrustedHostKeyStore,
    private val approval: HostKeyApproval
) : UserInfo {
    private val repository = TrustedRepository(trustedHosts)
    private val pendingPrompt = AtomicReference<HostKeyPrompt?>(null)

    fun configure(jsch: JSch) {
        jsch.hostKeyRepository = repository
    }

    fun configureSession(session: com.jcraft.jsch.Session) {
        session.setConfig("StrictHostKeyChecking", "ask")
        session.userInfo = this
    }

    override fun promptYesNo(message: String): Boolean {
        val prompt = pendingPrompt.getAndSet(null) ?: return false
        // Consume the exact key associated with this unknown-key prompt before asking the UI.
        // A rejection, timeout, or UI failure must not leave stale key material pending.
        val pendingKey = repository.pendingKeyFor(prompt.host) ?: return false
        val approved = try {
            approval.approve(prompt)
        } catch (_: Exception) {
            false
        }
        if (approved) trustedHosts.trust(prompt.host, pendingKey)
        return approved
    }

    override fun getPassphrase(): String? = null
    override fun getPassword(): String? = null
    override fun promptPassphrase(message: String): Boolean = false
    override fun promptPassword(message: String): Boolean = false
    override fun showMessage(message: String) = Unit

    private inner class TrustedRepository(
        private val store: TrustedHostKeyStore
    ) : HostKeyRepository {
        private val unknownKeys = java.util.concurrent.ConcurrentHashMap<String, ByteArray>()

        override fun check(host: String, key: ByteArray): Int {
            val trusted = store.find(host)
            if (trusted == null) {
                unknownKeys[host] = key.copyOf()
                val algorithm = try {
                    HostKey(host, key).type
                } catch (_: Exception) {
                    "Unknown"
                }
                pendingPrompt.set(
                    HostKeyPrompt(
                        host = host,
                        algorithm = algorithm,
                        fingerprint = sha256Fingerprint(key)
                    )
                )
                return HostKeyRepository.NOT_INCLUDED
            }
            return if (MessageDigest.isEqual(trusted, key)) {
                HostKeyRepository.OK
            } else {
                unknownKeys.remove(host)
                pendingPrompt.set(null)
                HostKeyRepository.CHANGED
            }
        }

        override fun add(hostkey: HostKey, userinfo: UserInfo?) {
            // JSch may call add after promptYesNo. Approval is persisted by promptYesNo instead.
        }

        override fun getHostKey(): Array<HostKey> = emptyArray()
        override fun getHostKey(host: String?, type: String?): Array<HostKey> = emptyArray()

        override fun remove(host: String?, type: String?) {
            if (host != null) store.remove(host)
        }

        override fun remove(host: String?, type: String?, key: ByteArray?) {
            if (host != null) store.remove(host)
        }

        override fun getKnownHostsRepositoryID(): String = "NetSSH trusted-host store"

        fun pendingKeyFor(host: String): ByteArray? = unknownKeys.remove(host)
    }

    companion object {
        private fun sha256Fingerprint(key: ByteArray): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(key)
            return "SHA256:" + Base64.getEncoder().withoutPadding().encodeToString(digest)
        }
    }
}
