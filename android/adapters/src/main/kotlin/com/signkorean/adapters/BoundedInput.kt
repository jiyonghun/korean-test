package com.signkorean.adapters

import java.io.ByteArrayOutputStream
import java.io.InputStream

/** Uses APIs available on Android 10; a malicious/cloud stream cannot allocate unbounded RAM. */
fun readBounded(input: InputStream, limit: Int = 1048576): ByteArray {
    require(limit in 1..1048576)
    val out = ByteArrayOutputStream(minOf(limit, 8192))
    val buffer = ByteArray(8192)
    while (true) {
        val count = input.read(buffer, 0, minOf(buffer.size, limit - out.size() + 1))
        if (count < 0) break
        if (count == 0) {
            val byte = input.read()
            if (byte < 0) break
            out.write(byte)
        } else out.write(buffer, 0, count)
        require(out.size() <= limit) { "Progress file exceeds limit" }
    }
    return out.toByteArray()
}
