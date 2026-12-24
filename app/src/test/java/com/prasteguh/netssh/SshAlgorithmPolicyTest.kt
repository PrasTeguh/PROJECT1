package com.prasteguh.netssh

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SshAlgorithmPolicyTest {

    private val modern = "curve25519-sha256,diffie-hellman-group14-sha256,diffie-hellman-group1-sha1"

    @Test
    fun modernModePreservesModernAlgorithmsAndExcludesGroup1Sha1() {
        val result = SshAlgorithmPolicy.keyExchangeAlgorithms(modern, legacyCompatibility = false)

        assertTrue(result.contains("curve25519-sha256"))
        assertTrue(result.contains("diffie-hellman-group14-sha256"))
        assertFalse(result.contains(SshAlgorithmPolicy.FORBIDDEN_GROUP1_SHA1))
        assertFalse(result.contains(SshAlgorithmPolicy.LEGACY_GROUP14_SHA1))
    }

    @Test
    fun legacyModeAddsOnlyGroup14Sha1() {
        val result = SshAlgorithmPolicy.keyExchangeAlgorithms(modern, legacyCompatibility = true)
        val algorithms = result.split(',')

        assertTrue(algorithms.contains(SshAlgorithmPolicy.LEGACY_GROUP14_SHA1))
        assertFalse(algorithms.contains(SshAlgorithmPolicy.FORBIDDEN_GROUP1_SHA1))
        assertTrue(algorithms.contains("curve25519-sha256"))
        assertTrue(algorithms.contains("diffie-hellman-group14-sha256"))
    }

    @Test
    fun legacyModeDoesNotDuplicateGroup14Sha1() {
        val input = "curve25519-sha256,diffie-hellman-group14-sha1"
        val result = SshAlgorithmPolicy.keyExchangeAlgorithms(input, legacyCompatibility = true)

        assertEquals(1, result.split(',').count { it == SshAlgorithmPolicy.LEGACY_GROUP14_SHA1 })
    }

    @Test
    fun group1Sha1IsRemovedEvenWhenLegacyModeIsEnabled() {
        val result = SshAlgorithmPolicy.keyExchangeAlgorithms(
            "diffie-hellman-group1-sha1,curve25519-sha256",
            legacyCompatibility = true
        )

        assertFalse(result.contains(SshAlgorithmPolicy.FORBIDDEN_GROUP1_SHA1))
        assertTrue(result.contains(SshAlgorithmPolicy.LEGACY_GROUP14_SHA1))
    }
}
