package com.prasteguh.netssh

import java.io.ByteArrayOutputStream
import java.io.InputStream

/**
 * Reads imported key material while buffering at most [MAX_BYTES] plus one
 * sentinel byte used to detect oversized input.
 */
internal object BoundedPrivateKeyReader {
    const val MAX_BYTES: Int = 1024 * 1024

    fun read(input: InputStream): ByteArray {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (true) {
            val remainingWithSentinel = MAX_BYTES + 1 - output.size()
            if (remainingWithSentinel <= 0) {
                throw IllegalArgumentException("Private key file must not exceed 1 MB.")
            }
            val count = input.read(buffer, 0, minOf(buffer.size, remainingWithSentinel))
            if (count < 0) break
            if (count == 0) continue
            output.write(buffer, 0, count)
        }
        if (output.size() == 0) {
            throw IllegalArgumentException("Private key file is empty.")
        }
        if (output.size() > MAX_BYTES) {
            throw IllegalArgumentException("Private key file must not exceed 1 MB.")
        }
        return output.toByteArray()
    }
}
