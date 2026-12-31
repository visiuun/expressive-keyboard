package com.vis.expressivekeyboard.data

/** A button of the keyboard's toolbar. [Prefs.toolbar] holds the ids of the ones shown, in order. */
enum class Tool(val id: String) {
    AI("ai"), VOICE("voice"), EMOJI("emoji"), CLIPBOARD("clipboard"), ONE_HANDED("one_handed"), SETTINGS("settings"), HIDE("hide");

    companion object {
        val DEFAULT = entries.joinToString(",") { it.id }

        fun parse(s: String): List<Tool> = s.split(',').mapNotNull { id -> entries.firstOrNull { it.id == id } }.distinct()

        fun shown(): List<Tool> = parse(Prefs.toolbar.value)

        fun show(tools: List<Tool>) { Prefs.toolbar.value = tools.joinToString(",") { it.id } }
    }
}
