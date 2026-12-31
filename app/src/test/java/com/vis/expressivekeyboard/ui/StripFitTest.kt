package com.vis.expressivekeyboard.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StripFitTest {
    @Test fun equalWhileEverythingFits() = assertEquals(listOf(100f, 100f, 100f), StripFit.widths(listOf(20f, 100f, 60f), 300f))

    @Test fun shortWordsGiveRoom() {
        val w = StripFit.widths(listOf(40f, 150f, 60f), 300f)
        assertEquals(300f, w.sum(), 0.01f)
        assertTrue(w[0] >= 40f && w[1] >= 150f && w[2] >= 60f)
    }

    @Test fun tooLongIsSharedFairly() {
        val w = StripFit.widths(listOf(50f, 400f, 400f), 300f)
        assertEquals(listOf(50f, 125f, 125f), w)
    }

    @Test fun textShrinksOnlyAsFarAsNeeded() {
        assertEquals(1f, StripFit.scale(listOf(50f, 50f), 100f))
        assertEquals(0.8f, StripFit.scale(listOf(100f, 100f), 160f))
        assertEquals(StripFit.MIN_SCALE, StripFit.scale(listOf(500f, 500f), 160f))
    }
}
