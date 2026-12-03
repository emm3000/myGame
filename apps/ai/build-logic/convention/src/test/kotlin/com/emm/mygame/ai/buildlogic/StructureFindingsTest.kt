package com.emm.mygame.ai.buildlogic

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class StructureFindingsTest {

    private val smallLimits: StructureLimits = StructureLimits(
        productionFileLines = 6,
        testFileLines = 8,
        productionFilesPerPackage = 2,
        privateVarsPerFile = 1,
    )

    private val runDomain: String = "domain/src/main/kotlin/com/emm/mygame/ai/run/domain"

    private fun linesOf(count: Int): String = (1..count).joinToString(separator = "") { "val line$it: Int = $it\n" }

    private fun findingsOf(vararg sources: SourceFile): List<String> =
        structureFindingsOf(sources.toList(), smallLimits)

    @Test
    fun `flags a production file over the line limit`() {
        val longFile = SourceFile("$runDomain/RunPlan.kt", linesOf(7))

        assertEquals(listOf("file-lines $runDomain/RunPlan.kt: 7 lines, over 6"), findingsOf(longFile))
    }

    @Test
    fun `passes a production file at the line limit`() {
        val fullFile = SourceFile("$runDomain/RunPlan.kt", linesOf(6))

        assertEquals(emptyList<String>(), findingsOf(fullFile))
    }

    @Test
    fun `flags a test file over the test line limit`() {
        val longTest = SourceFile("domain/src/test/kotlin/RunPlanTest.kt", linesOf(9))

        assertEquals(
            listOf("test-lines domain/src/test/kotlin/RunPlanTest.kt: 9 lines, over 8"),
            findingsOf(longTest),
        )
    }

    @Test
    fun `leaves build-logic out of the production files`() {
        val conventionFile = SourceFile("build-logic/convention/src/main/kotlin/SourceFile.kt", linesOf(7))

        assertEquals(emptyList<String>(), findingsOf(conventionFile))
    }

    @Test
    fun `flags a package over the file limit`() {
        val crowdedPackage: List<SourceFile> =
            listOf("Limit", "Wait", "Vendor").map { SourceFile("$runDomain/$it.kt", "class $it\n") }

        assertEquals(
            listOf("package-files $runDomain: 3 production files, over 2"),
            findingsOf(*crowdedPackage.toTypedArray()),
        )
    }

    @Test
    fun `counts a package's test files apart from its production files`() {
        val fullPackage: List<SourceFile> = listOf("Limit", "Wait").map { SourceFile("$runDomain/$it.kt", "class $it\n") }
        val packageTest = SourceFile("domain/src/test/kotlin/com/emm/mygame/ai/run/domain/WaitTest.kt", "class WaitTest\n")

        assertEquals(emptyList<String>(), findingsOf(*fullPackage.toTypedArray(), packageTest))
    }

    @Test
    fun `flags a file over the private var limit`() {
        val crowdedLedger = SourceFile(
            "$runDomain/SpendLedger.kt",
            "class SpendLedger {\n    private var first: Int = 0\n    private var second: Int = 0\n}\n",
        )

        assertEquals(
            listOf("private-vars $runDomain/SpendLedger.kt: 2 private vars, over 1"),
            findingsOf(crowdedLedger),
        )
    }
}
