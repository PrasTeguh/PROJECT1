package com.prasteguh.netssh

import com.jcraft.jsch.HostKeyRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream

class SecureHostKeyRepositoryTest {

    @Test
    fun unknownKeyRequiresExplicitApprovalAndThenMatches() {
        val store = InMemoryTrustedHostKeyStore()
        val repository = SecureHostKeyRepository(store) { 1234L }
        val key = sshEd25519Key(1)

        assertEquals(HostKeyRepository.NOT_INCLUDED, repository.check("router.local", key))
        val pending = repository.pendingHostKey()
        assertNotNull(pending)
        assertEquals(HostKeyCheckState.UNKNOWN, pending?.state)
        assertTrue(pending?.fingerprintSha256?.startsWith("SHA256:") == true)
        assertTrue(store.records.isEmpty())

        assertTrue(repository.approvePendingUnknownKey())
        assertEquals(1234L, store.records.single().addedAt)
        assertNull(repository.pendingHostKey())
        assertEquals(HostKeyRepository.OK, repository.check("router.local", key))
    }

    @Test
    fun changedKeyIsBlockedAndCannotBeApproved() {
        val store = InMemoryTrustedHostKeyStore()
        val repository = SecureHostKeyRepository(store) { 1234L }
        val original = sshEd25519Key(1)
        val changed = sshEd25519Key(2)

        assertEquals(HostKeyRepository.NOT_INCLUDED, repository.check("router.local", original))
        assertTrue(repository.approvePendingUnknownKey())

        assertEquals(HostKeyRepository.CHANGED, repository.check("router.local", changed))
        assertEquals(HostKeyCheckState.CHANGED, repository.pendingHostKey()?.state)
        assertFalse(repository.approvePendingUnknownKey())
        assertEquals(1, store.records.size)
    }

    @Test
    fun rejectedUnknownKeyIsNotPersisted() {
        val store = InMemoryTrustedHostKeyStore()
        val repository = SecureHostKeyRepository(store)
        val key = sshEd25519Key(3)

        assertEquals(HostKeyRepository.NOT_INCLUDED, repository.check("switch.local", key))
        repository.rejectPendingKey()

        assertNull(repository.pendingHostKey())
        assertTrue(store.records.isEmpty())
        assertEquals(HostKeyRepository.NOT_INCLUDED, repository.check("switch.local", key))
    }

    @Test
    fun hostKeyTrustIsScopedToExactHostAddress() {
        val store = InMemoryTrustedHostKeyStore()
        val repository = SecureHostKeyRepository(store)
        val key = sshEd25519Key(4)

        assertEquals(HostKeyRepository.NOT_INCLUDED, repository.check("[router.local]:2222", key))
        assertTrue(repository.approvePendingUnknownKey())
        assertEquals(HostKeyRepository.OK, repository.check("[router.local]:2222", key))
        assertEquals(HostKeyRepository.NOT_INCLUDED, repository.check("router.local", key))
    }

    private fun sshEd25519Key(seed: Int): ByteArray {
        val output = ByteArrayOutputStream()
        DataOutputStream(output).use { data ->
            val algorithm = "ssh-ed25519".toByteArray(Charsets.US_ASCII)
            data.writeInt(algorithm.size)
            data.write(algorithm)
            data.writeInt(32)
            data.write(ByteArray(32) { (seed + it).toByte() })
        }
        return output.toByteArray()
    }

    private class InMemoryTrustedHostKeyStore : TrustedHostKeyStore {
        val records = mutableListOf<TrustedHostKey>()

        override fun getTrustedHostKeys(hostKeyAddress: String): List<TrustedHostKey> =
            records.filter { it.hostKeyAddress == hostKeyAddress }

        override fun getAllTrustedHostKeys(): List<TrustedHostKey> = records.toList()

        override fun saveTrustedHostKey(key: TrustedHostKey) {
            require(records.none {
                it.hostKeyAddress == key.hostKeyAddress && it.keyType == key.keyType
            }) { "A trusted key already exists for this host and key type." }
            records += key
        }

        override fun deleteTrustedHostKeys(hostKeyAddress: String) {
            records.removeAll { it.hostKeyAddress == hostKeyAddress }
        }
    }
}
