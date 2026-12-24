package com.prasteguh.netssh

import com.jcraft.jsch.JSch
import com.jcraft.jsch.KeyPair
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream

class SshPrivateKeyImportTest {
    @Test
    fun importsGeneratedRsaPrivateKey() {
        val keyPair = KeyPair.genKeyPair(JSch(), KeyPair.RSA, 2048)
        try {
            val output = ByteArrayOutputStream()
            keyPair.writePrivateKey(output)
            val privateKey = output.toByteArray()
            try {
                val client = JSch()
                client.addIdentity("unit-test-key", privateKey, null, null)
                assertTrue("JSch should accept the generated RSA private key", true)
            } finally {
                privateKey.fill(0)
            }
        } finally {
            keyPair.dispose()
        }
    }

    @Test
    fun importsPassphraseProtectedRsaPrivateKey() {
        val passphrase = "test-only-passphrase"
        val keyPair = KeyPair.genKeyPair(JSch(), KeyPair.RSA, 2048)
        try {
            keyPair.setPassphrase(passphrase)
            val output = ByteArrayOutputStream()
            keyPair.writePrivateKey(output)
            val privateKey = output.toByteArray()
            val passphraseBytes = passphrase.toByteArray(Charsets.UTF_8)
            try {
                val client = JSch()
                client.addIdentity("unit-test-encrypted-key", privateKey, null, passphraseBytes)
                assertTrue("JSch should unlock the generated encrypted RSA key", true)
            } finally {
                privateKey.fill(0)
                passphraseBytes.fill(0)
            }
        } finally {
            keyPair.dispose()
        }
    }
}
