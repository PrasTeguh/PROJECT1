package com.prasteguh.netssh

import java.util.Base64
import com.jcraft.jsch.HostKey
import com.jcraft.jsch.HostKeyRepository
import com.jcraft.jsch.JSch
import com.jcraft.jsch.Session
import com.jcraft.jsch.UserInfo
import java.security.MessageDigest

/**
 * Minimal persistence contract used by the SSH host-key verifier.
 * Implementations must never replace a trusted key as a side effect of check().
 */
interface TrustedHostKeyStore {
    fun getTrustedHostKeys(hostKeyAddress: String): List<TrustedHostKey>
    fun getAllTrustedHostKeys(): List<TrustedHostKey>
    fun saveTrustedHostKey(key: TrustedHostKey)
    fun deleteTrustedHostKeys(hostKeyAddress: String)
}

data class TrustedHostKey(
    val hostKeyAddress: String,
    val keyType: String,
    val publicKeyBase64: String,
    val fingerprintSha256: String,
    val addedAt: Long
)

enum class HostKeyCheckState {
    TRUSTED,
    UNKNOWN,
    CHANGED
}

data class PendingHostKey(
    val hostKeyAddress: String,
    val keyType: String,
    val publicKeyBase64: String,
    val fingerprintSha256: String,
    val state: HostKeyCheckState
)

/**
 * JSch HostKeyRepository with fail-closed behavior.
 *
 * Unknown keys are only persisted by approvePendingUnknownKey(), which must be
 * called from an explicit user approval action. Changed keys can never be
 * approved through this method; the user must first remove the old trust record
 * through an explicit "forget host" action and then reconnect.
 */
class SecureHostKeyRepository(
    private val store: TrustedHostKeyStore,
    private val clock: () -> Long = System::currentTimeMillis
) : HostKeyRepository {

    private var pending: PendingHostKey? = null

    @Synchronized
    override fun check(host: String, key: ByteArray): Int {
        val encoded = Base64.getEncoder().encodeToString(key)
        val trusted = store.getTrustedHostKeys(host)
        val matching = trusted.firstOrNull { it.publicKeyBase64 == encoded }
        if (matching != null) {
            pending = null
            return HostKeyRepository.OK
        }

        val keyType = HostKey(host, key).type
        val state = if (trusted.isEmpty()) HostKeyCheckState.UNKNOWN else HostKeyCheckState.CHANGED
        pending = PendingHostKey(
            hostKeyAddress = host,
            keyType = keyType,
            publicKeyBase64 = encoded,
            fingerprintSha256 = sha256Fingerprint(key),
            state = state
        )
        return if (state == HostKeyCheckState.UNKNOWN) {
            HostKeyRepository.NOT_INCLUDED
        } else {
            HostKeyRepository.CHANGED
        }
    }

    /** Attach this repository and force strict checking before Session.connect(). */
    fun configure(session: Session) {
        session.setHostKeyRepository(this)
        session.setConfig("StrictHostKeyChecking", "yes")
    }

    @Synchronized
    fun pendingHostKey(): PendingHostKey? = pending

    @Synchronized
    fun approvePendingUnknownKey(): Boolean {
        val candidate = pending ?: return false
        if (candidate.state != HostKeyCheckState.UNKNOWN) return false

        store.saveTrustedHostKey(
            TrustedHostKey(
                hostKeyAddress = candidate.hostKeyAddress,
                keyType = candidate.keyType,
                publicKeyBase64 = candidate.publicKeyBase64,
                fingerprintSha256 = candidate.fingerprintSha256,
                addedAt = clock()
            )
        )
        pending = null
        return true
    }

    @Synchronized
    fun rejectPendingKey() {
        pending = null
    }

    /** Explicitly forget every trusted key for one JSch host-key address. */
    @Synchronized
    fun forgetHost(hostKeyAddress: String) {
        store.deleteTrustedHostKeys(hostKeyAddress)
        pending = null
    }

    override fun add(hostkey: HostKey, ui: UserInfo?) {
        // Intentionally do nothing. Trust is written only by the explicit
        // approvePendingUnknownKey() action after the UI confirms the fingerprint.
    }

    override fun remove(host: String, type: String) {
        // Removal is intentionally exposed through forgetHost() so the UI can
        // require an explicit confirmation before deleting trust.
    }

    override fun remove(host: String, type: String, key: ByteArray) {
        // See remove(host, type).
    }

    override fun getHostKey(): Array<HostKey> = store.getAllTrustedHostKeys().mapNotNull { record ->
        runCatching {
            HostKey(record.hostKeyAddress, Base64.getDecoder().decode(record.publicKeyBase64))
        }.getOrNull()
    }.toTypedArray()

    override fun getHostKey(host: String, type: String?): Array<HostKey> =
        store.getTrustedHostKeys(host).asSequence()
            .filter { type == null || it.keyType == type }
            .mapNotNull { record ->
                runCatching {
                    HostKey(record.hostKeyAddress, Base64.decode(record.publicKeyBase64, Base64.NO_WRAP))
                }.getOrNull()
            }
            .toList()
            .toTypedArray()

    override fun getKnownHostsRepositoryID(): String = "NetSSH trusted host keys"

    companion object {
        fun sha256Fingerprint(key: ByteArray): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(key)
            val encoded = android.util.Base64.getEncoder().withoutPadding().encodeToString(digest)
            return "SHA256:$encoded"
        }
    }
}
