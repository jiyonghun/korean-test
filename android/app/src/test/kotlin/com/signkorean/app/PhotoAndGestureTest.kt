package com.signkorean.app

import kotlin.test.*
import org.junit.Test

class PhotoAndGestureTest {
    @Test
    fun swipeCueAppearsBeforeTheHalfwayCommitAndCancelledInputDoesNotSkipCards() {
        assertEquals(0f, swipeCueProgress(119f, 372f))
        assertTrue(swipeCueProgress(150f, 372f) > 0f)
        assertEquals(1f, swipeCueProgress(-186f, 372f))
        assertFalse(acceptSwipe(185f, 0f, 372f, false))
        assertTrue(acceptSwipe(186f, 0f, 372f, false))
        assertTrue(acceptSwipe(-186f, 0f, 372f, false))
        assertFalse(acceptSwipe(200f, 200f, 372f, false))
        assertFalse(acceptSwipe(300f, 0f, 372f, true))
    }

    @Test
    fun all180PhotosHaveVisibleOriginalTargetsAndPaddedBoxesAtNineSizes() {
        val rows = javaClass.getResource("/photo-bounds.tsv")!!.readText().trim().lines()
        assertEquals(180, rows.size)
        for (line in rows) {
            val p = line.split('\t').map(String::toFloat)
            for (w in listOf(280f, 360f, 500f)) for (h in listOf(200f, 360f, 500f)) {
                val f =
                    photoTransform(w, h, p[0], p[1], p.subList(2, 6), p[6].toInt(), whole = true)
                assertTrue(f.outline.left >= -.01f && f.outline.top >= -.01f)
                assertTrue(
                    f.outline.left + f.outline.width <= w + .01f &&
                        f.outline.top + f.outline.height <= h + .01f
                )
                assertTrue(f.outline.width > 0 && f.outline.height > 0)
                val focus =
                    photoTransform(w, h, p[0], p[1], p.subList(2, 6), p[6].toInt(), whole = false)
                assertTrue(focus.scale.isFinite())
                assertTrue(focus.translateX.isFinite())
                assertTrue(focus.translateY.isFinite())
            }
        }
    }
}
