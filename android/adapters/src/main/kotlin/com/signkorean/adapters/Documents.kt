package com.signkorean.adapters

import android.content.Context
import android.net.Uri
import com.signkorean.core.DocumentAccess
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.runInterruptible

class AndroidDocumentAccess(private val context: Context, private val io: CoroutineDispatcher) :
    DocumentAccess {
    override suspend fun read(reference: String) =
        runInterruptible(io) {
            require(reference.startsWith("content://"))
            requireNotNull(context.contentResolver.openInputStream(Uri.parse(reference))).use {
                readBounded(it)
            }
        }

    override suspend fun write(reference: String, bytes: ByteArray): Unit =
        runInterruptible(io) {
            require(reference.startsWith("content://") && bytes.size <= 1048576)
            requireNotNull(context.contentResolver.openOutputStream(Uri.parse(reference), "wt"))
                .use { it.write(bytes) }
        }
}
