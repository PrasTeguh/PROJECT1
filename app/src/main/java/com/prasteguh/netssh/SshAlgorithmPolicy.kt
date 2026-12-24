package com.prasteguh.netssh

import com.jcraft.jsch.JSch
import com.jcraft.jsch.Session

/**
 * Builds a per-session KEX allow-list.
 *
 * Modern algorithms from the pinned JSch configuration remain preferred.
 * Legacy mode adds only diffie-hellman-group14-sha1. The obsolete
 * diffie-hellman-group1-sha1 is always excluded, even if supplied by a
 * provider/default configuration.
 */
object SshAlgorithmPolicy {
    const val LEGACY_GROUP14_SHA1 = "diffie-hellman-group14-sha1"
    const val FORBIDDEN_GROUP1_SHA1 = "diffie-hellman-group1-sha1"

    fun keyExchangeAlgorithms(modernAlgorithms: String, legacyCompatibility: Boolean): String {
        val algorithms = modernAlgorithms.split(',')
            .map(String::trim)
            .filter { it.isNotEmpty() && it != FORBIDDEN_GROUP1_SHA1 }
            .toMutableList()

        if (legacyCompatibility && LEGACY_GROUP14_SHA1 !in algorithms) {
            algorithms += LEGACY_GROUP14_SHA1
        }
        return algorithms.distinct().joinToString(",")
    }

    /** Apply policy to this session only; do not mutate JSch's global defaults. */
    fun configure(session: Session, legacyCompatibility: Boolean) {
        val modernDefaults = JSch.getConfig("kex")
        session.setConfig(
            "kex",
            keyExchangeAlgorithms(modernDefaults, legacyCompatibility)
        )
    }
}
