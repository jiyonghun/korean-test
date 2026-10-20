package com.signkorean.app

import kotlin.test.*
import org.junit.Test

class ThemeContractTest {
    @Test
    fun selectedControlsAndContainersRemainBlackAndWhite() {
        val c = signColorScheme()
        for (color in
            listOf(
                c.primary,
                c.primaryContainer,
                c.secondary,
                c.secondaryContainer,
                c.surface,
                c.surfaceVariant,
                c.outline,
                c.surfaceTint,
                c.tertiary,
                c.tertiaryContainer,
            )) {
            assertEquals(color.red, color.green, "red/green mismatch in $color")
            assertEquals(color.green, color.blue, "green/blue mismatch in $color")
        }
    }
}
