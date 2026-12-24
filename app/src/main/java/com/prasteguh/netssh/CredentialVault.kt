package com.prasteguh.netssh

import android.content.Context
import android.util.Base64
import java.nio.ByteBuffer
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Opt-in AES-GCM credential storage. The encryption key is non-exportable in Android Keystore. */
class CredentialVault(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences("netssh_secure_credentials", Context.MODE_PRIVATE)

    fun save(host: SshHost, authentication: SshAuthentication) {
        val plain = encode(authentication)
        try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
            val encrypted = cipher.doFinal(plain)
            val record = ByteBuffer.allocate(4 + cipher.iv.size + encrypted.size)
                .putInt(cipher.iv.size).put(cipher.iv).put(encrypted).array()
            preferences.edit().putString(key(host), Base64.encodeToString(record, Base64.NO_WRAP)).apply()
        } finally { plain.fill(0) }
    }

    fun load(host: SshHost): SshAuthentication? {
        val encoded = preferences.getString(key(host), null) ?: return null
        return try {
            val record = Base64.decode(encoded, Base64.NO_WRAP)
            val buffer = ByteBuffer.wrap(record)
            val ivSize = buffer.int
            require(ivSize in 12..16 && buffer.remaining() > ivSize)
            val iv = ByteArray(ivSize).also(buffer::get)
            val encrypted = ByteArray(buffer.remaining()).also(buffer::get)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
            val plain = cipher.doFinal(encrypted)
            try { decode(plain) } finally { plain.fill(0) }
        } catch (_: Exception) {
            delete(host)
            null
        }
    }

    fun delete(host: SshHost) { preferences.edit().remove(key(host)).apply() }
    private fun key(host: SshHost) = "host_" + host.id

    private fun encode(auth: SshAuthentication): ByteArray = when (auth) {
        is SshAuthentication.Password -> {
            val value = auth.value.toByteArray(StandardCharsets.UTF_8)
            try { ByteBuffer.allocate(5 + value.size).put(1).putInt(value.size).put(value).array() }
            finally { value.fill(0) }
        }
        is SshAuthentication.PrivateKey -> {
            val pass = auth.passphrase.orEmpty().toByteArray(StandardCharsets.UTF_8)
            try {
                ByteBuffer.allocate(9 + auth.privateKeyBytes.size + pass.size)
                    .put(2).putInt(auth.privateKeyBytes.size).put(auth.privateKeyBytes)
                    .putInt(pass.size).put(pass).array()
            } finally { pass.fill(0) }
        }
    }

    private fun decode(bytes: ByteArray): SshAuthentication {
        val b = ByteBuffer.wrap(bytes)
        return when (b.get().toInt()) {
            1 -> {
                val n = b.int
                require(n in 1..MAX_BYTES && b.remaining() == n)
                val value = ByteArray(n).also(b::get)
                try { SshAuthentication.Password(String(value, StandardCharsets.UTF_8)) }
                finally { value.fill(0) }
            }
            2 -> {
                val n = b.int
                require(n in 1..MAX_BYTES && b.remaining() >= n + 4)
                val key = ByteArray(n).also(b::get)
                val p = b.int
                require(p in 0..MAX_BYTES && b.remaining() == p)
                val pass = ByteArray(p).also(b::get)
                try { SshAuthentication.PrivateKey(key, String(pass, StandardCharsets.UTF_8).ifEmpty { null }) }
                finally { pass.fill(0) }
            }
            else -> error("Unsupported credential record")
        }
    }

    private fun getOrCreateKey(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance("AES", "AndroidKeyStore")
        generator.init(android.security.keystore.KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            android.security.keystore.KeyProperties.PURPOSE_ENCRYPT or android.security.keystore.KeyProperties.PURPOSE_DECRYPT
        ).setBlockModes(android.security.keystore.KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(android.security.keystore.KeyProperties.ENCRYPTION_PADDING_NONE)
            .setRandomizedEncryptionRequired(true).build())
        return generator.generateKey()
    }

    companion object {
        private const val KEY_ALIAS = "netssh_credential_v1"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val MAX_BYTES = 2 * 1024 * 1024
    }
}
