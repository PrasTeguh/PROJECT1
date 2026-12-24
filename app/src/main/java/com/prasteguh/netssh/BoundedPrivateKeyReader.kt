package com.prasteguh.netssh

import java.io.InputStream

/**
 * Reads imported key material while buffering at most [MAX_BYTES] plus one
 * sentinel byte used to detect oversized input. The temporary buffer is wiped.
 */
internal object BoundedPrivateKeyReader {
    const val MAX_BYTES: Int = 1024 * 1024

    fun read(input: InputStream): ByteArray {
        val buffer = ByteArray(MAX_BYTES + 1)
        try {
            var total = 0
            while (true) {
                if (total == buffer.size) {
                    throw IllegalArgumentException("Private key file must not exceed 1 MB.")
                }
                val count = input.read(buffer, total, buffer.size - total)
                if (count < 0) break
                if (count == 0) continue
                total += count
            }
            if (total == 0) {
                throw IllegalArgumentException("Private key file is empty.")
            }
            if (total > MAX_BYTES) {
                throw IllegalArgumentException("Private key file must not exceed 1 MB.")
            }
            return buffer.copyOf(total)
        } finally {
            buffer.fill(0)
        }
    }
}
