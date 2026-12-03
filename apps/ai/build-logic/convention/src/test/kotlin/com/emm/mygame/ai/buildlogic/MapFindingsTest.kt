package com.emm.mygame.ai.buildlogic

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class MapFindingsTest {

    private val settings: String = """
        rootProject.name = "myGame-ai"
        include(":domain")
        include(":app")
    """.trimIndent()

    private fun mapListing(vararg modules: String): String =
        "# Map\n\n| Module | Holds |\n|---|---|\n" + modules.joinToString(separator = "") { "| `$it` | what it holds |\n" }

    @Test
    fun `passes a module table that names every module of the settings`() {
        assertEquals(emptyList<String>(), mapFindingsOf(settings, mapListing(":domain", ":app")))
    }

    @Test
    fun `flags a module of the settings that the table leaves out`() {
        assertEquals(
            listOf("map-table :domain: included in settings.gradle.kts, absent from the module table of ARCHITECTURE.md"),
            mapFindingsOf(settings, mapListing(":app")),
        )
    }

    @Test
    fun `flags a table row that names no module of the settings`() {
        assertEquals(
            listOf("map-table :judge: a row of the module table of ARCHITECTURE.md, not included in settings.gradle.kts"),
            mapFindingsOf(settings, mapListing(":app", ":domain", ":judge")),
        )
    }

    @Test
    fun `reads only a row whose first cell names a module`() {
        val map: String = mapListing(":domain", ":app") +
            "\n| `contentreview` | a feature |\n| Holds `:judge` | prose |\nThe arrow `:app` points at `:domain`.\n"

        assertEquals(emptyList<String>(), mapFindingsOf(settings, map))
    }
}
