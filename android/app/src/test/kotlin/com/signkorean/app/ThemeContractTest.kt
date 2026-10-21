package com.signkorean.app

import androidx.compose.ui.graphics.Color
import kotlin.test.*
import org.junit.Test

class ThemeContractTest {
    @Test
    fun interfaceUsesMutedBrandPalette() {
        val c = signColorScheme()

        assertEquals(Color(0xff9c6259), c.primary)
        assertEquals(Color(0xff68786e), c.secondary)
        assertEquals(Color(0xff607486), c.tertiary)
        assertEquals(Color(0xfff7f3ec), c.background)
        assertEquals(Color(0xfffffdf8), c.surface)
        assertEquals(Color(0xff282623), c.onSurface)
    }

    @Test
    fun semanticContainersHaveDistinctMutedColors() {
        val c = signColorScheme()

        assertEquals(Color(0xfff0ded9), c.primaryContainer)
        assertEquals(Color(0xffdde6df), c.secondaryContainer)
        assertEquals(Color(0xffdee7ee), c.tertiaryContainer)
        assertNotEquals(c.primaryContainer, c.secondaryContainer)
        assertNotEquals(c.secondaryContainer, c.tertiaryContainer)
    }
}
