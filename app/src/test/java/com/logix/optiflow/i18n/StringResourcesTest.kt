package com.logix.optiflow.i18n

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Inglés (por defecto) y español latinoamericano deben tener los mismos textos y datos variables. */
class StringResourcesTest {
    private val stringPattern = Regex("""<string name="([^"]+)"[^>]*>(.*?)</string>""", RegexOption.DOT_MATCHES_ALL)
    private val placeholderPattern = Regex("""%(\d+\$)?[sd]""")

    private fun strings(folder: String): Map<String, String> {
        val file = File("src/main/res/$folder/strings_app.xml")
        assertTrue("No existe ${file.absolutePath}", file.exists())
        return stringPattern.findAll(file.readText()).associate { it.groupValues[1] to it.groupValues[2] }
    }

    private val english = strings("values")
    private val spanish = strings("values-b+es+419")

    @Test
    fun `both languages have the same keys`() {
        assertEquals(emptySet<String>(), english.keys - spanish.keys)
        assertEquals(emptySet<String>(), spanish.keys - english.keys)
    }

    @Test
    fun `no text is empty`() {
        val empty = (english.filterValues { it.isBlank() }.keys.map { "en:$it" } + spanish.filterValues { it.isBlank() }.keys.map { "es:$it" })
        assertEquals(emptyList<String>(), empty)
    }

    @Test
    fun `both languages use the same placeholders`() {
        val different =
            english.keys.filter { key ->
                placeholderPattern.findAll(english.getValue(key)).map { it.value }.sorted().toList() !=
                    placeholderPattern.findAll(spanish[key].orEmpty()).map { it.value }.sorted().toList()
            }
        assertEquals(emptyList<String>(), different)
    }

    @Test
    fun `apostrophes are escaped so android does not drop them`() {
        val unescaped = (english + spanish.mapKeys { "es:${it.key}" }).filterValues { Regex("""(?<!\\)'""").containsMatchIn(it) }.keys
        assertEquals(emptySet<String>(), unescaped)
    }

    @Test
    fun `the main screens are translated`() {
        listOf("appointmentsTab", "agendaTab", "termsOfService", "privacyPolicy", "termsAcceptanceTitle", "privacyRightsTitle")
            .forEach { key ->
                assertTrue("Falta $key", key in english)
                assertTrue("$key no está traducido", english[key] != spanish[key])
            }
        assertEquals("Visits", english["appointmentsTab"])
        assertEquals("Citas", spanish["appointmentsTab"])
    }
}
