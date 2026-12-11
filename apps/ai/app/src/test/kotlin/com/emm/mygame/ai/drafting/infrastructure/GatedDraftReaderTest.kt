package com.emm.mygame.ai.drafting.infrastructure

import com.emm.mygame.ai.contentreview.domain.WorksheetRow
import com.emm.mygame.ai.drafting.domain.Draft
import com.emm.mygame.ai.drafting.domain.DraftingFailure
import com.emm.mygame.ai.drafting.domain.GatedDraft
import com.emm.mygame.ai.drafting.domain.LessonId
import com.emm.mygame.ai.drafting.domain.WordId
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.infrastructure.TEST_JSON
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path

class GatedDraftReaderTest {
    @TempDir
    private lateinit var root: Path

    private fun read(text: String): Outcome<List<GatedDraft>> =
        GatedDraftReader(TEST_JSON).read(Files.writeString(root.resolve("gated.json"), text))

    private fun refusalOf(text: String): String =
        ((read(text) as Outcome.Failure).failure as DraftingFailure.GatedDraftsUnreadable).reason

    @Test
    fun `reads each element as the gate's failures or its worksheet row, in the file's order`() {
        val text = gatedDraftsJson(
            gateFailedJson("keep", "home-3", "Keep the change.", "frame rule at home-3: change"),
            gatePassedJson("give", "home-4", "Give it back."),
        )

        val expected: List<GatedDraft> = listOf(
            GatedDraft.Failed(
                Draft(WordId("keep"), LessonId("home-3"), "Keep the change."),
                listOf("frame rule at home-3: change"),
            ),
            GatedDraft.Passed(
                Draft(WordId("give"), LessonId("home-4"), "Give it back."),
                WorksheetRow(
                    wordId = "give",
                    word = "give",
                    frame = "Give it back.",
                    glossEs = null,
                    definition = "a word to judge",
                    anchorFrame = "This is the anchor.",
                    filledGaps = listOf("one filled gap"),
                ),
            ),
        )
        assertEquals(Outcome.Success(expected), read(text))
    }

    @Test
    fun `refuses an element that holds both failures and a row`() {
        val both = gatePassedJson("give", "home-4", "Give it back.")
            .replace("\"row\":", "\"failures\": [\"x\"], \"row\":")

        assertEquals("element 0: neither { draft, failures } nor { draft, row }", refusalOf(gatedDraftsJson(both)))
    }

    @Test
    fun `refuses a row that is not its draft's frame`() {
        val other = gatePassedJson("give", "home-4", "Give it back.").replaceFirst("Give it back.", "Give it up.")

        assertEquals("element 0: the row is not its draft's word and frame", refusalOf(gatedDraftsJson(other)))
    }

    @Test
    fun `refuses a failed draft that names no failure`() {
        val unnamed = gateFailedJson("keep", "home-3", "Keep the change.")

        assertEquals("element 0: failures is empty", refusalOf(gatedDraftsJson(unnamed)))
    }

    @Test
    fun `refuses a file that holds no gated draft`() {
        assertEquals("no gated draft", refusalOf("[]"))
    }
}
