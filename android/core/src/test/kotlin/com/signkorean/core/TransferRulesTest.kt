package com.signkorean.core

import kotlin.test.*
import org.junit.Test

class TransferRulesTest {
    @Test
    fun typedImportIsRevisionGuardedAndKeepsOneRecoverySnapshot() {
        val before = AppState(revision = 3, settings = Settings(onboard = true, roman = true))
        val incoming =
            AppState(progress = mapOf("a" to Progress(status = "practice", practice = 1)))
        val preview = TransferPreview(incoming, "digest", 3)
        val applied = Transfer.apply(before, preview, "ja")
        assertEquals(incoming.progress, applied.progress)
        assertEquals(before.settings, applied.recovery!!.state.settings)
        assertNull(applied.recovery!!.state.recovery)
        assertEquals("ja", Transfer.restore(applied).pendingLocale)
        assertFails { Transfer.apply(applied, preview) }
        assertFailsWith<RevisionConflict> { Transfer.apply(before.copy(revision = 4), preview) }
    }
}
