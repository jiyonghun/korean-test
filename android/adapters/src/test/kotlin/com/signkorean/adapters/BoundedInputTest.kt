package com.signkorean.adapters

import java.io.ByteArrayInputStream
import java.io.InputStream
import kotlin.test.*
import org.junit.Test

class BoundedInputTest {
    @Test
    fun readsAtLimitAndRejectsOversizeBeforeImport() {
        assertContentEquals(
            byteArrayOf(1, 2, 3),
            readBounded(ByteArrayInputStream(byteArrayOf(1, 2, 3)), 3),
        )
        assertFailsWith<IllegalArgumentException> {
            readBounded(ByteArrayInputStream(ByteArray(4)), 3)
        }
    }

    @Test
    fun aZeroByteReadDoesNotCreateAnInfiniteLoop() {
        val odd =
            object : InputStream() {
                override fun read() = -1

                override fun read(b: ByteArray, off: Int, len: Int) = 0
            }
        assertContentEquals(byteArrayOf(), readBounded(odd, 3))
    }
}
