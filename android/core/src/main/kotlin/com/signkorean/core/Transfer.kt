package com.signkorean.core

import kotlinx.serialization.Serializable

@Serializable data class RecoverySnapshot(val state: AppState)

data class TransferPreview(val state: AppState, val digest: String, val expectedRevision: Long)

interface ProgressTransferCodec {
    suspend fun inspect(bytes: ByteArray, expectedRevision: Long): TransferPreview

    suspend fun export(state: AppState, locale: String): ByteArray
}

/** Typed business operations. JSON, hashing and legacy-wire parsing belong to adapters. */
object Transfer {
    fun apply(
        before: AppState,
        preview: TransferPreview,
        previousLocale: String? = null,
    ): AppState {
        if (before.revision != preview.expectedRevision) throw RevisionConflict()
        require(preview.digest !in before.importDigests)
        return preview.state.copy(
            revision = before.revision,
            receipts = before.receipts,
            importDigests = (before.importDigests + preview.digest).takeLast(128),
            recovery =
                RecoverySnapshot(
                    before.copy(
                        recovery = null,
                        pendingLocale = previousLocale ?: before.pendingLocale,
                    )
                ),
        )
    }

    fun restore(before: AppState): AppState {
        val recovered = requireNotNull(before.recovery).state
        return recovered.copy(
            revision = before.revision,
            receipts = before.receipts,
            recovery = null,
            importDigests = before.importDigests,
        )
    }
}
