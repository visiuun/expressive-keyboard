package com.vis.expressivekeyboard.engine

import com.vis.expressivekeyboard.engine.SmartPunct.Edit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SmartPunctTest {
    private val nb = "\u00a0"

    /** Types [keys] one after the other, the way the controller does. */
    private fun type(start: String, keys: String, french: Boolean = false): String {
        var text = start
        var auto = false
        for (k in keys) {
            val e = SmartPunct.edit(text, null, k.toString(), french, auto)
            if (e == null) {
                if (auto && k in ")]}" && text.endsWith(" ")) text = text.dropLast(1)
                text += k; auto = false
            } else {
                if (e.removeSpace) text = text.dropLast(1)
                text += e.text; auto = e.text.endsWith(" ")
            }
        }
        return text
    }

    @Test fun spaceAfter() {
        assertEquals("hello, ", type("hello", ","))
        assertEquals("hello. ", type("hello", "."))
        assertEquals("hello: ", type("hello", ":"))
        assertEquals("déjà! ", type("déjà", "!"))
    }

    @Test fun attachesToTheWord() {
        assertEquals("hello, ", type("hello ", ","))
        assertEquals("hello? ", type("hello ", "?"))
    }

    @Test fun repeatedMarksStayTogether() {
        assertEquals("wait... ", type("wait", "..."))
        assertEquals("what?! ", type("what", "?!"))
        assertEquals("quoi$nb?! ", type("quoi", "?!", french = true))
    }

    @Test fun frenchSpaceBefore() {
        for (m in "!?;:") assertEquals("bonjour$nb$m ", type("bonjour", m.toString(), french = true))
        assertEquals("bonjour$nb! ", type("bonjour ", "!", french = true))
        assertEquals("bonjour, ", type("bonjour", ",", french = true))
        assertEquals("bonjour. ", type("bonjour ", ".", french = true))
        assertEquals("bonjour$nb! ", type("bonjour$nb", "!", french = true))
    }

    @Test fun numbersAndAddresses() {
        assertEquals("3.14", type("3", ".") + "14")
        assertEquals("12:", type("12", ":"))
        assertEquals("12:", type("12", ":", french = true))
        assertEquals("e.", type("e", "."))
        assertEquals("https:", type("https", ":"))
        assertEquals("https:", type("https", ":", french = true))
        assertEquals("me@mail.", type("me@mail", "."))
        assertEquals("www.", type("www", "."))
    }

    @Test fun smileys() {
        assertEquals("hi :)", type("hi ", ":)"))
        assertEquals("hi ;)", type("hi ", ";)"))
        assertEquals("salut$nb:)", type("salut ", ":)", french = true))
    }

    @Test fun nothingToAttachTo() {
        assertNull(SmartPunct.edit("", null, ".", false, false))
        assertNull(SmartPunct.edit("line\n", null, "!", true, false))
        assertNull(SmartPunct.edit("a  ", null, ",", false, false))
        assertNull(SmartPunct.edit("word", null, "(", false, false))
        assertNull(SmartPunct.edit("word", null, ".com", false, false))
    }

    @Test fun noSecondSpaceInTheMiddleOfText() {
        assertEquals(Edit(false, ","), SmartPunct.edit("one", ' ', ",", false, false))
        assertEquals(Edit(false, ", "), SmartPunct.edit("one", 't', ",", false, false))
    }
}
