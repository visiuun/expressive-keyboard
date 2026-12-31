package com.vis.expressivekeyboard.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/** A translation with a missing or extra placeholder would crash the app when that text is shown. */
class TranslationsTest {
    private fun load(f: File): Map<String, String> {
        val nodes = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(f).getElementsByTagName("string")
        return (0 until nodes.length).map { nodes.item(it) as org.w3c.dom.Element }
            .filter { it.getAttribute("translatable") != "false" }.associate { it.getAttribute("name") to it.textContent }
    }

    private fun placeholders(s: String) = Regex("%\\d\\$[.\\d]*[a-z]|%[.\\d]*[a-z]|%%").findAll(s).map { it.value }.sorted().toList()

    @Test fun placeholdersMatch() {
        val res = File("src/main/res")
        val en = load(File(res, "values/strings.xml"))
        val others = res.listFiles { f -> f.name.startsWith("values-") && File(f, "strings.xml").exists() }!!
        assertEquals(true, others.isNotEmpty())
        for (dir in others) for ((k, v) in load(File(dir, "strings.xml"))) {
            assertEquals("${dir.name}: $k isn't in values/strings.xml", true, k in en)
            assertEquals("${dir.name}: $k", placeholders(en.getValue(k)), placeholders(v))
        }
    }
}
