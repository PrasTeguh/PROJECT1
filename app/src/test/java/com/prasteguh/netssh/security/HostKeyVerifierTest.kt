package com.prasteguh.netssh.security

import com.jcraft.jsch.HostKeyRepository
import com.jcraft.jsch.JSch
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HostKeyVerifierTest {
    private val host = "192.0.2.20:22"
    private val firstKey = byteArrayOf(1, 2, 3, 4)
    private val changedKey = byteArrayOf(4, 3, 2, 1)

    @Test
    fun unknownKeyIsStoredOnlyAfterExplicitApproval() {
        val store = InMemoryTrustedHostKeyStore()
        val verifier = HostKeyVerifier(store) { true }
        val jsch = JSch()
        verifier.configure(jsch)

        assertEquals(HostKeyRepository.NOT_INCLUDED, jsch.hostKeyRepository.check(host, firstKey))
        assertTrue(verifier.promptYesNo("unknown host"))
        assertArrayEquals(firstKey, store.find(host))
    }

    @Test
    fun rejectedUnknownKeyIsNotStored() {
        val store = InMemoryTrustedHostKeyStore()
        val verifier = HostKeyVerifier(store) { false }
        val jsch = JSch()
        verifier.configure(jsch)

        assertEquals(HostKeyRepository.NOT_INCLUDED, jsch.hostKeyRepository.check(host, firstKey))
        assertFalse(verifier.promptYesNo("unknown host"))
        assertNull(store.find(host))
    }

    @Test
    fun storageFailureRejectsApprovedUnknownKey() {
        val store = InMemoryTrustedHostKeyStore(failWrites = true)
        val verifier = HostKeyVerifier(store) { true }
        val jsch = JSch()
        verifier.configure(jsch)

        assertEquals(HostKeyRepository.NOT_INCLUDED, jsch.hostKeyRepository.check(host, firstKey))
        assertFalse(verifier.promptYesNo("unknown host"))
        assertNull(store.find(host))
    }

    @Test
    fun matchingKeyIsAcceptedWithoutAnotherPrompt() {
        val store = InMemoryTrustedHostKeyStore()
        store.trust(host, firstKey)
        val verifier = HostKeyVerifier(store) { error("Known key must not prompt") }
        val jsch = JSch()
        verifier.configure(jsch)

        assertEquals(HostKeyRepository.OK, jsch.hostKeyRepository.check(host, firstKey))
    }

    @Test
    fun changedKeyIsRejectedAndExistingTrustIsPreserved() {
        val store = InMemoryTrustedHostKeyStore()
        store.trust(host, firstKey)
        val verifier = HostKeyVerifier(store) { error("Changed key must never be approved") }
        val jsch = JSch()
        verifier.configure(jsch)

        assertEquals(HostKeyRepository.CHANGED, jsch.hostKeyRepository.check(host, changedKey))
        assertFalse(verifier.promptYesNo("changed host"))
        assertArrayEquals(firstKey, store.find(host))
    }

    private class InMemoryTrustedHostKeyStore(
        private val failWrites: Boolean = false
    ) : TrustedHostKeyStore {
        private val keys = mutableMapOf<String, ByteArray>()

        override fun find(host: String): ByteArray? = keys[host]?.copyOf()

        override fun trust(host: String, publicKey: ByteArray): Boolean {
            if (failWrites) return false
            keys[host] = publicKey.copyOf()
            return true
        }

        override fun remove(host: String) {
            keys.remove(host)
        }
    }
}
