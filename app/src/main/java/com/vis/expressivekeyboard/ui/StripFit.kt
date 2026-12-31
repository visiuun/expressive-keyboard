package com.vis.expressivekeyboard.ui

/** Shares the suggestion strip between the words, so long ones can be read in full. */
object StripFit {
    /** The text never gets smaller than this. */
    const val MIN_SCALE = 0.7f

    /** How much smaller the text has to be for everything to fit. */
    fun scale(needs: List<Float>, total: Float): Float {
        val sum = needs.sum()
        return if (sum <= total || sum <= 0f) 1f else (total / sum).coerceAtLeast(MIN_SCALE)
    }

    /** Equal slots while every word fits in one; otherwise short words give room to long ones. */
    fun widths(needs: List<Float>, total: Float): List<Float> {
        if (needs.isEmpty()) return emptyList()
        val equal = total / needs.size
        if (needs.all { it <= equal }) return needs.map { equal }
        val out = FloatArray(needs.size)
        var left = total
        var n = needs.size
        for (i in needs.indices.sortedBy { needs[it] }) {
            out[i] = minOf(needs[i], left / n)
            left -= out[i]; n--
        }
        return out.map { it + left / needs.size }
    }
}
