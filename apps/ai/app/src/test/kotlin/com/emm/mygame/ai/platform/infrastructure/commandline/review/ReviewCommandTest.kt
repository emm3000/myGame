package com.emm.mygame.ai.platform.infrastructure.commandline.review

import com.emm.mygame.ai.contentreview.domain.Verdict
import com.emm.mygame.ai.platform.infrastructure.commandline.CANDIDATE
import com.emm.mygame.ai.platform.infrastructure.commandline.DRAFTER
import com.emm.mygame.ai.platform.infrastructure.commandline.TEST_PROMPT_ID
import com.emm.mygame.ai.platform.infrastructure.commandline.answering
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RunFailure
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.listDirectoryEntries

private val verdictNames: List<String> =
    listOf("ok", "gap_fit", "card_sense", "unadmitted_structure", "anchor_frame_copy", "not_speech")

class ReviewCommandTest {
    @TempDir
    private lateinit var root: Path

    private fun rowsOf(printed: String): List<List<String>> =
        printed.lines().filter(String::isNotBlank).map { line: String -> line.trim().split(Regex("\\s+")) }

    @Test
    fun `a refused plan prints its RunFailure and exits non-zero having sent nothing`() {
        val scene = ReviewCommandScene(root)

        val status: Int = scene.run(scene.flags(scene.datasetOf("ok", "ok", "ok"), "--cap-requests" to "1"))

        assertNotEquals(0, status)
        assertNotEquals(64, status)
        assertTrue(scene.errors.contains("OverCap("), scene.errors)
        assertEquals(0, scene.model.requests.size)
        assertTrue(Files.notExists(scene.runs))
    }

    @Test
    fun `refuses a model whose vendor has no adapter wired to the command, sending nothing`() {
        val scene = ReviewCommandScene(root, answers = listOf(answering(Verdict.Ok)))

        val status: Int = scene.run(scene.flags(scene.datasetOf("ok"), "--model" to DRAFTER))

        assertEquals(0, scene.model.requests.size)
        assertNotEquals(0, status)
        assertTrue(scene.errors.contains(DRAFTER) && scene.errors.contains("Google"), scene.errors)
        assertTrue(Files.notExists(scene.runs))
    }

    @Test
    fun `an unknown prompt prints its RunFailure and exits non-zero having sent nothing`() {
        val scene = ReviewCommandScene(root)

        val status: Int = scene.run(scene.flags(scene.datasetOf("ok"), "--prompt" to "no-such-prompt"))

        assertNotEquals(0, status)
        assertTrue(scene.errors.contains("PromptUnknown("), scene.errors)
        assertEquals(0, scene.model.requests.size)
    }

    @Test
    fun `an unreadable dataset prints its RunFailure and exits non-zero having sent nothing`() {
        val scene = ReviewCommandScene(root)

        val status: Int = scene.run(scene.flags(scene.datasets.resolve("content-review-v2.json")))

        assertNotEquals(0, status)
        assertTrue(scene.errors.contains("DatasetUnreadable("), scene.errors)
        assertEquals(0, scene.model.requests.size)
    }

    @Test
    fun `the most for the model prints before the first call`() {
        val scene = ReviewCommandScene(root, answers = listOf(answering(Verdict.Ok), answering(Verdict.Ok)))

        scene.run(scene.flags(scene.datasetOf("ok", "ok")))

        val printedBeforeFirstCall: String = checkNotNull(scene.model.printedBeforeFirstCall)
        assertEquals(
            listOf(
                listOf("most", "for", CANDIDATE, "4", "requests", "512", "tokens"),
                listOf("cap", "for", CANDIDATE, "10", "requests", "5000", "tokens"),
            ),
            rowsOf(printedBeforeFirstCall).map { row -> row.map { word -> word.trim(':', ',') } },
        )
    }

    @Test
    fun `a complete run exits 0 and prints the report`() {
        val scene = ReviewCommandScene(
            root,
            answers = listOf(answering(Verdict.Ok), answering(Verdict.Ok), answering(Verdict.NotSpeech)),
        )

        val status: Int = scene.run(scene.flags(scene.datasetOf("ok", "gap_fit", "ok")))

        assertEquals(0, status, scene.errors)
        assertEquals(
            listOf(
                listOf("dataset", "content-review", "v1"),
                listOf("model", CANDIDATE),
                listOf("prompt", TEST_PROMPT_ID),
                listOf("day", "2026-12-03"),
                listOf("complete"),
                listOf("verdict", "labelled", "answered", "matched", "unanswered"),
                listOf("ok", "2", "2", "1", "0"),
                listOf("gap_fit", "1", "0", "0", "0"),
                listOf("card_sense", "0", "0", "0", "0"),
                listOf("unadmitted_structure", "0", "0", "0", "0"),
                listOf("anchor_frame_copy", "0", "0", "0", "0"),
                listOf("not_speech", "0", "1", "0", "0"),
                listOf("label\\answer") + verdictNames,
                listOf("ok", "1", "0", "0", "0", "0", "1"),
                listOf("gap_fit", "1", "0", "0", "0", "0", "0"),
                listOf("card_sense", "0", "0", "0", "0", "0", "0"),
                listOf("unadmitted_structure", "0", "0", "0", "0", "0", "0"),
                listOf("anchor_frame_copy", "0", "0", "0", "0", "0", "0"),
                listOf("not_speech", "0", "0", "0", "0", "0", "0"),
                listOf("matched", "1", "of", "3"),
            ),
            rowsOf(scene.output).drop(2),
        )
    }

    @Test
    fun `an incomplete run prints its report marked incomplete and exits non-zero`() {
        val scene = ReviewCommandScene(
            root,
            answers = listOf(answering(Verdict.Ok), Outcome.Failure(RunFailure.ModelGone(ModelId(CANDIDATE)))),
        )

        val status: Int = scene.run(scene.flags(scene.datasetOf("ok", "ok", "gap_fit")))

        assertNotEquals(0, status)
        val rows: List<List<String>> = rowsOf(scene.output)
        val stopped: List<String>? = rows.firstOrNull { row -> row.take(3) == listOf("incomplete:", "stopped", "by") }
        assertTrue(stopped?.get(3)?.startsWith("ModelGone(") == true, scene.output)
        assertTrue(rows.contains(listOf("incomplete:", "no", "entry", "for", "home-2,", "home-3")), scene.output)
        assertTrue(rows.contains(listOf("ok", "2", "1", "1", "1")), scene.output)
        assertTrue(rows.contains(listOf("matched", "1", "of", "3")), scene.output)
    }

    @Test
    fun `a run writes its record under the checkout's apps ai runs`() {
        val scene = ReviewCommandScene(root, answers = listOf(answering(Verdict.Ok)))

        scene.run(scene.flags(scene.datasetOf("ok")))

        assertEquals(1, scene.runs.listDirectoryEntries("*.jsonl").size)
    }
}
