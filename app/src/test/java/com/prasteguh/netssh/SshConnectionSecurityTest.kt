package com.prasteguh.netssh

import com.jcraft.jsch.JSch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SshConnectionSecurityTest {
    private class InMemoryTrustStore : TrustedHostKeyStore {
        override fun getTrustedHostKeys(hostKeyAddress: String) = emptyList<TrustedHostKey>()
        override fun getAllTrustedHostKeys() = emptyList<TrustedHostKey>()
        override fun saveTrustedHostKey(key: TrustedHostKey) = Unit
        override fun deleteTrustedHostKeys(hostKeyAddress: String) = Unit
    }

    private fun session() = JSch().getSession("admin", "192.0.2.10", 22)

    private fun host(legacy: Boolean) = SshHost(
        name = "Test router",
        address = "192.0.2.10",
        username = "admin",
        legacySshCompatibility = legacy
    )

    @Test
    fun strictHostKeyCheckingIsAlwaysEnabled() {
        val session = session()
        SshConnectionSecurity.configure(session, host(false), SecureHostKeyRepository(InMemoryTrustStore()))
        assertEquals("yes", session.getConfig("StrictHostKeyChecking"))
        assertTrue(session.hostKeyRepository is SecureHostKeyRepository)
    }

    @Test
    fun legacyCompatibilityIsAppliedOnlyWhenEnabled() {
        val modern = session()
        SshConnectionSecurity.configure(modern, host(false), SecureHostKeyRepository(InMemoryTrustStore()))
        assertFalse(modern.getConfig("kex").contains(SshAlgorithmPolicy.LEGACY_GROUP14_SHA1))

        val legacy = session()
        SshConnectionSecurity.configure(legacy, host(true), SecureHostKeyRepository(InMemoryTrustStore()))
        assertTrue(legacy.getConfig("kex").contains(SshAlgorithmPolicy.LEGACY_GROUP14_SHA1))
        assertFalse(legacy.getConfig("kex").contains(SshAlgorithmPolicy.FORBIDDEN_GROUP1_SHA1))
    }
}
