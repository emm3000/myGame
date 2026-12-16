package com.emm.mygame.buildlogic

import org.junit.Assert.assertEquals
import org.junit.Test

class ModuleBoundaryViolationsTest {

    private val boundaries: ModuleBoundaries = ModuleBoundaries(
        coreEdges = mapOf(":core:ui" to emptySet()),
        featureEdges = setOf(":core:ui"),
    )

    private fun violationsOf(module: String, edge: String): List<String> =
        moduleBoundaryViolationsOf(mapOf(module to listOf(edge)), boundaries, emptyList())

    @Test
    fun `flags a feature's production configuration that reads core ui's test fixtures`() {
        assertEquals(
            listOf(
                ":feature:today depends on :core:ui's test fixtures through implementation; " +
                    "only a test configuration may",
            ),
            violationsOf(":feature:today", "implementation=:core:ui(test-fixtures)"),
        )
    }

    @Test
    fun `passes a feature's test configuration that reads core ui's test fixtures`() {
        assertEquals(emptyList<String>(), violationsOf(":feature:today", "testImplementation=:core:ui(test-fixtures)"))
    }

    @Test
    fun `flags a feature's production configuration that reads core uitesting`() {
        assertEquals(
            listOf(":feature:today depends on :core:uitesting through implementation; only a test configuration may"),
            violationsOf(":feature:today", "implementation=:core:uitesting"),
        )
    }

    @Test
    fun `passes a feature's test configuration that reads core uitesting`() {
        assertEquals(emptyList<String>(), violationsOf(":feature:today", "testImplementation=:core:uitesting"))
    }

    @Test
    fun `flags a core module with no arrow in the core edges`() {
        assertEquals(
            listOf(
                ":core:audio has no arrow in allowedCoreEdges; " +
                    "add it there and to apps/android/ARCHITECTURE.md",
            ),
            moduleBoundaryViolationsOf(mapOf(":core:audio" to emptyList()), boundaries, emptyList()),
        )
    }

    @Test
    fun `flags app's edge to a capability other than test fixtures`() {
        assertEquals(
            listOf(
                ":app depends on :core:ui(other) through implementation; " +
                    "no capability but test fixtures is allowed",
            ),
            violationsOf(":app", "implementation=:core:ui(other)"),
        )
    }
}
