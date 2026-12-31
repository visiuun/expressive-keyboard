package com.vis.expressivekeyboard.keyboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LayoutsTest {
    private fun rows(layout: String, numberRow: Boolean = false) = Layouts.rows(Mode.ALPHA, FieldKind.TEXT, layout, numberRow, true)
    private fun key(layout: String, c: String, numberRow: Boolean = false) = rows(layout, numberRow).flatten().first { it.label == c }

    @Test fun azertyPutsFrenchAccentsFirst() {
        assertEquals("é", key("azerty", "e").popup.first())
        assertEquals("ù", key("azerty", "u").popup.first())
        assertEquals("à", key("azerty", "a").popup.first())
        assertEquals("3", key("azerty", "e", numberRow = true).popup.last())
    }

    @Test fun azertyApostrophe() {
        val k = key("azerty", "'")
        assertEquals("'", Layouts.outputFor(k, false))
        assertEquals("?", Layouts.outputFor(k, true))
        assertEquals("?", Layouts.labelFor(k, true))
    }

    @Test fun otherLayoutsAreUnchanged() {
        assertEquals("3", key("qwerty", "e").popup.first())
        assertTrue(rows("qwerty").flatten().none { it.label == "'" })
        assertEquals("E", Layouts.outputFor(key("qwerty", "e"), true))
    }

    @Test fun everyLetterRowIsTenKeysWideAtMost() {
        for (l in Layouts.LETTER_LAYOUTS.keys) for (r in rows(l)) assertTrue(l, r.sumOf { it.width.toDouble() } <= 11.0)
    }
}
