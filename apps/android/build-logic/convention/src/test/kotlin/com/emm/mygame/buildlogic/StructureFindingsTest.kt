package com.emm.mygame.buildlogic

import org.junit.Assert.assertEquals
import org.junit.Test

class StructureFindingsTest {

    private val smallLimits: StructureLimits = StructureLimits(
        productionFileLines = 6,
        testFileLines = 8,
        productionFilesPerPackage = 2,
        privateVarsPerFile = 1,
    )

    private val todayMain: String = "feature/today/src/main/kotlin/com/emm/mygame/feature/today"

    private fun linesOf(count: Int): String = (1..count).joinToString(separator = "") { "val line$it: Int = $it\n" }

    private fun findingsOf(vararg sources: SourceFile): List<String> =
        structureFindingsOf(sources.toList(), smallLimits)

    @Test
    fun `flags a production file over the line limit`() {
        val longFile = SourceFile("$todayMain/Line1.kt", linesOf(7))

        assertEquals(
            listOf("file-lines $todayMain/Line1.kt: 7 lines, over 6"),
            findingsOf(longFile),
        )
    }

    @Test
    fun `flags a test file over the test line limit`() {
        val longTest = SourceFile("feature/today/src/test/kotlin/Line1Test.kt", linesOf(9))

        assertEquals(
            listOf("test-lines feature/today/src/test/kotlin/Line1Test.kt: 9 lines, over 8"),
            findingsOf(longTest),
        )
    }

    @Test
    fun `leaves build-logic out of the production files`() {
        val conventionFile = SourceFile("build-logic/convention/src/main/kotlin/KotlinJvm.kt", linesOf(7))

        assertEquals(emptyList<String>(), findingsOf(conventionFile))
    }

    @Test
    fun `flags a package over the file limit without counting its previews`() {
        val crowdedPackage: List<SourceFile> = listOf("Gate", "Well", "Mill").map { SourceFile("$todayMain/$it.kt", "class $it\n") }
        val preview = SourceFile("$todayMain/GatePreview.kt", "private fun gatePreview() {}\n")

        assertEquals(
            listOf("package-files $todayMain: 3 production files, over 2"),
            findingsOf(*crowdedPackage.toTypedArray(), preview),
        )
    }

    @Test
    fun `passes a package at the file limit once its previews are left out`() {
        val fullPackage: List<SourceFile> = listOf("Gate", "Well").map { SourceFile("$todayMain/$it.kt", "class $it\n") }
        val preview = SourceFile("$todayMain/GatePreview.kt", "private fun gatePreview() {}\n")

        assertEquals(emptyList<String>(), findingsOf(*fullPackage.toTypedArray(), preview))
    }

    @Test
    fun `flags a class over the private var limit`() {
        val restlessViewModel = SourceFile(
            "$todayMain/TodayViewModel.kt",
            "class TodayViewModel {\n    private var first: Int = 0\n    private var second: Int = 0\n}\n",
        )

        assertEquals(
            listOf("private-vars $todayMain/TodayViewModel.kt: 2 private vars, over 1"),
            findingsOf(restlessViewModel),
        )
    }

    @Test
    fun `flags each line of app that imports a feature's state`() {
        val navigation = SourceFile(
            "app/src/main/kotlin/com/emm/mygame/AppNavigation.kt",
            "import com.emm.mygame.feature.today.TodayRoute\nimport com.emm.mygame.feature.today.TodayUiState\n" +
                "fun appNavigation() {}\n",
        )

        assertEquals(
            listOf(
                "app-feature-state app/src/main/kotlin/com/emm/mygame/AppNavigation.kt: " +
                    "import com.emm.mygame.feature.today.TodayUiState",
            ),
            findingsOf(navigation),
        )
    }

    @Test
    fun `flags every file that writes the projection's gap after the first`() {
        val repository = SourceFile("core/network/src/main/kotlin/HeldLearner.kt", "class HeldLearner { fun serverNow() {} }\n")
        val viewModel = SourceFile("$todayMain/TodayViewModel.kt", "class TodayViewModel { val gap = readAt - clock.now() }\n")

        assertEquals(
            listOf(
                "projection-gap $todayMain/TodayViewModel.kt: " +
                    "writes the projection's gap, which core/network/src/main/kotlin/HeldLearner.kt already writes",
            ),
            findingsOf(viewModel, repository),
        )
    }

    @Test
    fun `flags two production files that share a name`() {
        val lessonsPieces = SourceFile("feature/lessons/src/main/kotlin/FramePieces.kt", "val framePieces: Int = 1\n")
        val reviewPieces = SourceFile("feature/learning/src/main/kotlin/FramePieces.kt", "val framePieces: Int = 2\n")

        assertEquals(
            listOf(
                "duplicate-name feature/learning/src/main/kotlin/FramePieces.kt: FramePieces.kt is also " +
                    "feature/lessons/src/main/kotlin/FramePieces.kt",
                "duplicate-name feature/lessons/src/main/kotlin/FramePieces.kt: FramePieces.kt is also " +
                    "feature/learning/src/main/kotlin/FramePieces.kt",
            ),
            findingsOf(lessonsPieces, reviewPieces),
        )
    }

    @Test
    fun `flags a test fixture and a test file that share a name`() {
        val fixture = SourceFile("core/ui/src/testFixtures/kotlin/NavRowMatcher.kt", "val navRow: Int = 1\n")
        val copy = SourceFile("feature/today/src/test/kotlin/NavRowMatcher.kt", "val navRow: Int = 2\n")

        assertEquals(
            listOf(
                "duplicate-name core/ui/src/testFixtures/kotlin/NavRowMatcher.kt: NavRowMatcher.kt is also " +
                    "feature/today/src/test/kotlin/NavRowMatcher.kt",
                "duplicate-name feature/today/src/test/kotlin/NavRowMatcher.kt: NavRowMatcher.kt is also " +
                    "core/ui/src/testFixtures/kotlin/NavRowMatcher.kt",
            ),
            findingsOf(fixture, copy),
        )
    }

    @Test
    fun `passes a production file and a test file that share a name`() {
        val production = SourceFile("feature/lessons/src/main/kotlin/Lookup.kt", "val lookup: Int = 1\n")
        val test = SourceFile("feature/lessons/src/test/kotlin/Lookup.kt", "val lookup: Int = 2\n")

        assertEquals(emptyList<String>(), findingsOf(production, test))
    }

    @Test
    fun `flags a screen file that declares no composable of its name`() {
        val shownScreen = SourceFile("$todayMain/TodayGuideScreen.kt", "sealed interface TodayGuideScreen\n")

        assertEquals(
            listOf("screen-file $todayMain/TodayGuideScreen.kt: declares no fun TodayGuideScreen("),
            findingsOf(shownScreen),
        )
    }

    @Test
    fun `flags a file that declares nothing of its name and carries no suffix`() {
        val labels = SourceFile("$todayMain/TodayLabels.kt", "fun lessonLabelOf(): Int = 1\n")

        assertEquals(
            listOf("file-name $todayMain/TodayLabels.kt: declares nothing named TodayLabels and carries no suffix of ADR 056, section 5"),
            findingsOf(labels),
        )
    }

    @Test
    fun `passes a top-level function that names its file with a lowercase first letter`() {
        val scaffold = SourceFile("$todayMain/PhoneScaffoldOf.kt", "fun <T> Modifier.phoneScaffoldOf(width: T): Int = 1\n")

        assertEquals(emptyList<String>(), findingsOf(scaffold))
    }

    @Test
    fun `passes a file that carries a suffix of the file-name grammar`() {
        val mapping = SourceFile("$todayMain/TodayMapping.kt", "fun TodayDto.toToday(): Today = Today()\n")

        assertEquals(emptyList<String>(), findingsOf(mapping))
    }
}
