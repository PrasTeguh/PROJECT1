package com.prasteguh.netssh

import com.jcraft.jsch.JSch
import com.jcraft.jsch.JSchException
import com.jcraft.jsch.KeyPair
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.ByteArrayOutputStream

class SshPrivateKeyImportTest {
    @Test
    fun importsGeneratedRsaPrivateKey() {
        val keyPair = KeyPair.genKeyPair(JSch(), KeyPair.RSA, 2048)
        try {
            val privateKey = ByteArrayOutputStream().also(keyPair::writePrivateKey).toByteArray()
            try {
                val client = JSch()
                client.addIdentity("unit-test-rsa", privateKey, null, null)
                assertEquals(listOf("unit-test-rsa"), client.identityNames)
                client.removeAllIdentity()
            } finally {
                privateKey.fill(0)
            }
        } finally {
            keyPair.dispose()
        }
    }

    @Test
    fun importsPassphraseProtectedRsaPrivateKey() {
        val passphraseBytes = "test-only-passphrase".toByteArray(Charsets.UTF_8)
        val keyPair = KeyPair.genKeyPair(JSch(), KeyPair.RSA, 2048)
        try {
            val output = ByteArrayOutputStream()
            keyPair.writePrivateKey(output, passphraseBytes)
            val privateKey = output.toByteArray()
            try {
                val client = JSch()
                client.addIdentity("unit-test-encrypted-rsa", privateKey, null, passphraseBytes)
                assertEquals(listOf("unit-test-encrypted-rsa"), client.identityNames)
                client.removeAllIdentity()
            } finally {
                privateKey.fill(0)
            }
        } finally {
            passphraseBytes.fill(0)
            keyPair.dispose()
        }
    }

    @Test
    fun rejectsEncryptedPrivateKeyWithWrongPassphrase() {
        val correctPassphrase = "correct-test-passphrase".toByteArray(Charsets.UTF_8)
        val wrongPassphrase = "wrong-test-passphrase".toByteArray(Charsets.UTF_8)
        val keyPair = KeyPair.genKeyPair(JSch(), KeyPair.RSA, 2048)
        try {
            val output = ByteArrayOutputStream()
            keyPair.writePrivateKey(output, correctPassphrase)
            val privateKey = output.toByteArray()
            try {
                assertThrows(JSchException::class.java) {
                    JSch().addIdentity("wrong-passphrase", privateKey, null, wrongPassphrase)
                }
            } finally {
                privateKey.fill(0)
            }
        } finally {
            correctPassphrase.fill(0)
            wrongPassphrase.fill(0)
            keyPair.dispose()
        }
    }

    @Test
    fun importsOpenSshEd25519PrivateKeyFixture() {
        val privateKey = """
            -----BEGIN OPENSSH PRIVATE KEY-----
            b3BlbnNzaC1rZXktdjEAAAAABG5vbmUAAAAEbm9uZQAAAAAAAAABAAAAMwAAAAtzc2gtZWQyNTUx
            OQAAACBEeNNtCgI5rmGIi0nFxVkDj3A9zmZVy+raPJUiV3BugAAAAIinMuA+pzLgPgAAAAtzc2gt
            ZWQyNTUxOQAAACBEeNNtCgI5rmGIi0nFxVkDj3A9zmZVy+raPJUiV3BugAAAAEBF7gFzf1dTx1l6
            IByq62D1SreKJxFfwHCTVaev39lfUkR4020KAjmuYYiLScXFWQOPcD3OZlXL6to8lSJXcG6AAAAA
            AAECAwQF
            -----END OPENSSH PRIVATE KEY-----
        """.trimIndent().toByteArray(Charsets.US_ASCII)
        try {
            val client = JSch()
            client.addIdentity("unit-test-ed25519", privateKey, null, null)
            assertEquals(listOf("unit-test-ed25519"), client.identityNames)
            client.removeAllIdentity()
        } finally {
            privateKey.fill(0)
        }
    }

    @Test
    fun importsGeneratedEcdsaPrivateKey() {
        val keyPair = KeyPair.genKeyPair(JSch(), KeyPair.ECDSA, 256)
        try {
            val output = ByteArrayOutputStream()
            keyPair.writePrivateKey(output)
            val privateKey = output.toByteArray()
            try {
                val client = JSch()
                client.addIdentity("unit-test-ecdsa", privateKey, null, null)
                assertEquals(listOf("unit-test-ecdsa"), client.identityNames)
                client.removeAllIdentity()
            } finally {
                privateKey.fill(0)
            }
        } finally {
            keyPair.dispose()
        }
    }
}
