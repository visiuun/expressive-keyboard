package com.vis.expressivekeyboard.engine

/** Automatic spacing around punctuation: attaches the mark to the word before it and puts a space after it. */
object SmartPunct {
    private const val NBSP = '\u00a0'
    private const val MARKS = ".,!?;:…"
    /** Marks French puts a (non-breaking) space in front of. */
    private const val FRENCH = "!?;:"

    /** [text] goes in at the cursor, after removing the space before it if [removeSpace]. */
    data class Edit(val removeSpace: Boolean, val text: String)

    /**
     * @param before text before the cursor
     * @param after the character after the cursor, if any
     * @param autoSpaced the space before the cursor was put there by the keyboard, not by the user
     * @return null to type [mark] as it is
     */
    fun edit(before: String, after: Char?, mark: String, french: Boolean, autoSpaced: Boolean): Edit? {
        val m = mark.singleOrNull()?.takeIf { it in MARKS } ?: return null
        val spaced = before.endsWith(' ')
        val core = if (spaced) before.dropLast(1) else before
        val prev = core.lastOrNull() ?: return null
        if (prev.isWhitespace() && prev != NBSP) return null
        if (!prev.isLetterOrDigit() && prev !in "$MARKS$NBSP)]}\"'’”»%€$£") return null
        val spaceFirst = french && m in FRENCH
        // " :)" and " ;)" are smileys, so a space the user typed before : or ; stays
        if (spaced && !autoSpaced && m in ";:" && !spaceFirst) return null
        if (!spaced && isInsideToken(core, m)) return null
        val lead = if (spaceFirst && prev !in "$MARKS$NBSP") NBSP.toString() else ""
        val trail = if (after != null && after.isWhitespace()) "" else " "
        return Edit(spaced, lead + m + trail)
    }

    /** Numbers (3.14, 12:30), initials (e.g.), web and mail addresses: the mark belongs to what's being typed. */
    private fun isInsideToken(core: String, m: Char): Boolean {
        val token = core.takeLastWhile { !it.isWhitespace() }
        if (m in ".,:" && token.last().isDigit()) return true
        if (m == '.' && token.takeLastWhile { it.isLetter() }.length == 1) return true
        if (m == ':' && token.lowercase() in setOf("http", "https", "mailto")) return true
        if (m in ".:?" && (token.contains("://") || token.contains('@') || token.startsWith("www", ignoreCase = true))) return true
        return false
    }
}
