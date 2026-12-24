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
    fun importsEcdsaAndEd25519PrivateKeys() {
        listOf(KeyPair.ECDSA, KeyPair.ED25519).forEachIndexed { index, type ->
            val keyPair = KeyPair.genKeyPair(JSch(), type, 256)
            try {
                val privateKey = ByteArrayOutputStream().also(keyPair::writePrivateKey).toByteArray()
                try {
                    val identityName = "unit-test-key-type-$index"
                    val client = JSch()
                    client.addIdentity(identityName, privateKey, null, null)
                    assertEquals(listOf(identityName), client.identityNames)
                    client.removeAllIdentity()
                } finally {
                    privateKey.fill(0)
                }
            } finally {
                keyPair.dispose()
            }
        }
    }
}
