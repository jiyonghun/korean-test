package com.signkorean.adapters

import com.signkorean.core.*
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

class JsonProgressTransferCodec(
    private val catalog: ContentCatalog,
    private val computation: CoroutineDispatcher,
) : ProgressTransferCodec {
    override suspend fun inspect(bytes: ByteArray, expectedRevision: Long) =
        withContext(computation) { WebProgressCodec.inspect(bytes, catalog, expectedRevision) }

    override suspend fun export(state: AppState, locale: String) =
        withContext(computation) { WebProgressCodec.export(state, locale).toByteArray() }
}
