package com.prasteguh.netssh

import com.jcraft.jsch.Session

/**
 * Applies all connection security policies before Session.connect().
 * Call this after creating the Session and before starting the network handshake.
 */
object SshConnectionSecurity {
    fun configure(
        session: Session,
        host: SshHost,
        hostKeyRepository: SecureHostKeyRepository
    ) {
        // Strict host-key verification is always enabled, independent of compatibility mode.
        hostKeyRepository.configure(session)
        // Compatibility mode changes only the KEX list for this session.
        SshAlgorithmPolicy.configure(session, host.legacySshCompatibility)
    }
}
