package com.prasteguh.netssh.security

import android.content.Context
import android.util.Base64

interface TrustedHostKeyStore {
    fun find(host: String): ByteArray?
    /** Returns false when durable persistence fails; callers must fail closed. */
    fun trust(host: String, publicKey: ByteArray): Boolean
    fun remove(host: String)
}

/**
 * Stores public SSH host keys locally. Host keys are public identity material, not credentials.
 * Records are scoped by the exact host identifier supplied by JSch (including port where needed).
 */
class TrustedHostStore(context: Context) : TrustedHostKeyStore {
    private val preferences = context.applicationContext.getSharedPreferences(
        "trusted_ssh_hosts",
        Context.MODE_PRIVATE
    )

    @Synchronized
    override fun find(host: String): ByteArray? {
        val encoded = preferences.getString(storageKey(host), null) ?: return null
        return try {
            Base64.decode(encoded, Base64.NO_WRAP)
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    @Synchronized
    override fun trust(host: String, publicKey: ByteArray): Boolean {
        return preferences.edit()
            .putString(storageKey(host), Base64.encodeToString(publicKey, Base64.NO_WRAP))
            .commit()
    }

    @Synchronized
    override fun remove(host: String) {
        preferences.edit().remove(storageKey(host)).commit()
    }

    private fun storageKey(host: String): String = "hostkey:$host"
}
