package com.prasteguh.netssh

/**
 * Authentication material is deliberately transient and must never be persisted or logged.
 * The caller is responsible for clearing references after the connection attempt.
 */
sealed interface SshAuthentication {
    data class Password(val value: String) : SshAuthentication
    data class PrivateKey(
        val privateKeyBytes: ByteArray,
        val passphrase: String?
    ) : SshAuthentication
}
