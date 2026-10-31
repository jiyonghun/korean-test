package com.signkorean.app

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import kotlin.test.*
import org.junit.Test

class ThemeContractTest {
    @Test
    fun violetPaletteKeepsPrimaryActionsAndTextReadable() {
        val c = signColorScheme()
        assertEquals(SignPrimary, c.primary)
        assertEquals(SignWhite, c.onPrimary)
        assertEquals(SignPaper, c.background)
        assertEquals(SignWhite, c.surface)
        assertEquals(SignAloe, c.secondaryContainer)
        assertTrue(contrast(SignActionText, SignPaper) >= 4.5f)
        assertTrue(contrast(SignActionText, SignWhite) >= 4.5f)
        assertTrue(contrast(c.onPrimary, c.primary) >= 4.5f)
    }

    @Test
    fun semanticAccentColorsMatchTheApprovedHtmlTheme() {
        assertEquals(Color(0xffeee9ff), SignAloe)
        assertEquals(Color(0xfff7e6ff), SignPistachio)
        assertEquals(Color(0xff5837ec), SignRecords)
        assertEquals(Color(0xfffce8f7), SignQuiz)
        assertEquals(Color(0xff3820a8), SignSpeed)
        assertTrue(contrast(SignSuccessInk, SignSuccess) >= 4.5f)
        assertTrue(contrast(SignBlack, SignPistachio) >= 4.5f)
        assertTrue(contrast(SignWhite, SignSpeed) >= 4.5f)
    }

    private fun contrast(a: Color, b: Color): Float {
        val light = maxOf(a.luminance(), b.luminance())
        val dark = minOf(a.luminance(), b.luminance())
        return (light + .05f) / (dark + .05f)
    }
}
