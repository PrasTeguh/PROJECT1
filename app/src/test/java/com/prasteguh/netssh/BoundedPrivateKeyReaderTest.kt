package com.prasteguh.netssh

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.ByteArrayInputStream

class BoundedPrivateKeyReaderTest {
    @Test
    fun readsSmallPrivateKeyFile() {
        val expected = "-----BEGIN PRIVATE KEY-----\nabc\n".toByteArray()
        val actual = BoundedPrivateKeyReader.read(ByteArrayInputStream(expected))
        assertArrayEquals(expected, actual)
    }

    @Test
    fun rejectsEmptyFile() {
        val error = assertThrows(IllegalArgumentException::class.java) {
            BoundedPrivateKeyReader.read(ByteArrayInputStream(byteArrayOf()))
        }
        assertEquals("Private key file is empty.", error.message)
    }

    @Test
    fun acceptsFileAtMaximumSize() {
        val expected = ByteArray(BoundedPrivateKeyReader.MAX_BYTES) { 7 }
        val actual = BoundedPrivateKeyReader.read(ByteArrayInputStream(expected))
        assertArrayEquals(expected, actual)
    }

    @Test
    fun rejectsFileLargerThanMaximumWithoutReadingWholeInput() {
        val oversized = ByteArray(BoundedPrivateKeyReader.MAX_BYTES + 4096) { 9 }
        val error = assertThrows(IllegalArgumentException::class.java) {
            BoundedPrivateKeyReader.read(ByteArrayInputStream(oversized))
        }
        assertEquals("Private key file must not exceed 1 MB.", error.message)
    }
}
