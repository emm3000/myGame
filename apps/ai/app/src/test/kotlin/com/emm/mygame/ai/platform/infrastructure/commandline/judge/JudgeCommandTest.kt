package com.emm.mygame.ai.platform.infrastructure.commandline.judge

import com.emm.mygame.ai.contentreview.domain.Verdict
import com.emm.mygame.ai.contentreview.domain.VerdictRequest
import com.emm.mygame.ai.platform.infrastructure.commandline.CANDIDATE
import com.emm.mygame.ai.platform.infrastructure.commandline.answering
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RunFailure
import com.emm.mygame.ai.run.infrastructure.TEST_JSON
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import tools.jackson.databind.JsonNode
import tools.jackson.databind.node.ObjectNode
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.listDirectoryEntries

class JudgeCommandTest {
    @TempDir
    private lateinit var root: Path

    private fun promptsSent(scene: JudgeCommandScene): List<String> = scene.model.requests.map(VerdictRequest::prompt)

    private fun recordLines(scene: JudgeCommandScene): List<JsonNode> =
        Files.readAllLines(scene.runs.listDirectoryEntries("*.jsonl").single()).map(TEST_JSON::readTree)

    private fun newestRecord(scene: JudgeCommandScene): Path = scene.runs.listDirectoryEntries("*.jsonl").max()

    private fun rewriteParameters(record: Path, change: (ObjectNode) -> Unit) {
        val lines: List<String> = Files.readAllLines(record)
        val header: ObjectNode = TEST_JSON.readTree(lines.first()) as ObjectNode
        change(header.get("parameters") as ObjectNode)
        Files.write(record, listOf(TEST_JSON.writeValueAsString(header)) + lines.drop(1))
    }

    @Test
    fun `every flag is required, so a missing one exits 64 naming it and sends nothing`() {
        val scene = JudgeCommandScene(root)

        val status: Int = scene.judgeWith(scene.completeFlags() - "--kept-to")

        assertEquals(64, status)
        assertTrue(scene.errors.contains("missing --kept-to"), scene.errors)
        assertEquals(0, scene.model.requests.size)
    }

    @Test
    fun `a cap above 30 requests or 100 000 tokens exits 64 sending nothing`() {
        val scene = JudgeCommandScene(root)

        val statuses: List<Int> = listOf("--cap-requests" to "31", "--cap-tokens" to "100001")
            .map { override: Pair<String, String> -> scene.judge(override) }

        assertEquals(listOf(64, 64), statuses)
        val refusal = "malformed --cap-requests: '31', expected a whole number from 1 to 30"
        assertTrue(scene.errors.contains(refusal), scene.errors)
        assertTrue(scene.errors.contains("malformed --cap-tokens: '100001'"), scene.errors)
        assertEquals(0, scene.model.requests.size)
    }

    @Test
    fun `a kept file outside apps-ai-runs exits 64 sending nothing`() {
        val scene = JudgeCommandScene(root)

        val status: Int = scene.judge("--kept-to" to scene.checkout.resolve("kept.json").toString())

        assertEquals(64, status)
        assertEquals(0, scene.model.requests.size)
    }

    @Test
    fun `the most the run can use and its cap print before the first call`() {
        val scene = JudgeCommandScene(root, listOf(answering(Verdict.Ok), answering(Verdict.Ok)))

        val status: Int = scene.judge()

        assertEquals(0, status)
        val printed: String = scene.model.printedBeforeFirstCall.orEmpty()
        assertTrue(printed.contains("most for openai/gpt-oss-120b: 2 requests, 241 tokens"), printed)
        assertTrue(printed.contains("cap for openai/gpt-oss-120b: 30 requests, 100000 tokens"), printed)
    }

    @Test
    fun `the record holds each draft with its gate failures or its verdict and served model, the kept file the kept`() {
        val scene = JudgeCommandScene(root, listOf(answering(Verdict.Ok), answering(Verdict.GapFit)))

        scene.judge()

        assertEquals(listOf("Review Give it back..", "Review Take a seat.."), promptsSent(scene))
        val entries: List<JsonNode> = recordLines(scene).filter { line -> line.path("line").asString() == "entry" }
        val byFrame: Map<String, JsonNode> = entries.associateBy { entry -> entry.path("frame").asString() }
        assertEquals(setOf("Give it back.", "Keep the change.", "Take a seat."), byFrame.keys)
        val gateFailures: JsonNode = byFrame.getValue("Keep the change.").path("gateFailures")
        assertEquals("frame rule at home-3: change", gateFailures[0].asString())
        assertEquals("gap_fit", byFrame.getValue("Take a seat.").path("verdict").asString())
        assertEquals(CANDIDATE, byFrame.getValue("Give it back.").path("servedModel").asString())
        val kept: JsonNode = TEST_JSON.readTree(Files.readString(scene.runs.resolve("kept.json")))
        val expectedKept: JsonNode =
            TEST_JSON.readTree("""[{"wordId":"give","fromLessonId":"home-3","frame":"Give it back."}]""")
        assertEquals(expectedKept, kept)
    }

    @Test
    fun `a row judged in a record under --record-to by the same prompt, model and parameters is skipped`() {
        val answers = listOf(answering(Verdict.NotSpeech), answering(Verdict.Ok), answering(Verdict.Ok))
        val scene = JudgeCommandScene(root, answers)
        scene.judge("--kept-to" to scene.runs.resolve("first.json").toString())
        Files.writeString(
            scene.rows,
            Files.readString(scene.rows).replace("Take a seat.", "Take your time."),
        )

        val status: Int = scene.judge("--kept-to" to scene.runs.resolve("second.json").toString())

        assertEquals(0, status)
        val skipped = "skipped give 'Give it back.': judged before with frame-only on $CANDIDATE: not_speech"
        assertTrue(scene.output.contains(skipped), scene.output)
        val sent: List<String> = promptsSent(scene)
        assertEquals(listOf("Review Give it back..", "Review Take a seat..", "Review Take your time.."), sent)
    }

    @Test
    fun `a record of the same judge under other parameters skips no row`() {
        val answers = List(4) { answering(Verdict.Ok) }
        val scene = JudgeCommandScene(root, answers)
        scene.judge("--kept-to" to scene.runs.resolve("first.json").toString())

        scene.judge("--kept-to" to scene.runs.resolve("second.json").toString(), "--seed" to "8")

        assertEquals(4, scene.model.requests.size)
    }

    @Test
    fun `a record whose parameters differ from the run's only by an extra key or a number's JSON type skips no row`() {
        val scene = JudgeCommandScene(root, List(6) { answering(Verdict.Ok) })
        scene.judge("--kept-to" to scene.runs.resolve("first.json").toString())
        rewriteParameters(newestRecord(scene)) { parameters: ObjectNode -> parameters.put("extra", 1) }

        scene.judge("--kept-to" to scene.runs.resolve("second.json").toString())
        rewriteParameters(newestRecord(scene)) { parameters: ObjectNode -> parameters.put("seed", 7.0) }
        scene.judge("--kept-to" to scene.runs.resolve("third.json").toString())

        assertEquals(6, scene.model.requests.size)
        assertFalse(scene.output.contains("judged before"), scene.output)
    }

    @Test
    fun `a kept file that already exists exits 1 sending nothing`() {
        val scene = JudgeCommandScene(root)
        Files.createDirectories(scene.runs)
        Files.writeString(scene.runs.resolve("kept.json"), "[]")

        val status: Int = scene.judge()

        assertEquals(1, status)
        assertTrue(scene.errors.contains("DraftsUnwritable("), scene.errors)
        assertEquals(0, scene.model.requests.size)
    }

    @Test
    fun `a draft a failure dropped is recorded with it and never asked again`() {
        val gone = Outcome.Failure(RunFailure.ModelGone(ModelId(CANDIDATE)))
        val scene = JudgeCommandScene(root, listOf(gone, answering(Verdict.Ok)))
        val firstStatus: Int = scene.judge("--kept-to" to scene.runs.resolve("first.json").toString())

        scene.judge("--kept-to" to scene.runs.resolve("second.json").toString())

        assertEquals(1, firstStatus)
        val skipped = "skipped give 'Give it back.': judged before with frame-only on $CANDIDATE: ModelGone"
        assertTrue(scene.output.contains(skipped), scene.output)
        assertEquals(listOf("Review Give it back..", "Review Take a seat.."), promptsSent(scene))
    }

    @Test
    fun `a run cut off after an ok answer already holds that draft in the kept file`() {
        val scene = JudgeCommandScene(root, listOf(answering(Verdict.Ok)))

        assertThrows(RuntimeException::class.java) { scene.judge() }

        val kept: JsonNode = TEST_JSON.readTree(Files.readString(scene.runs.resolve("kept.json")))
        val expectedKept: JsonNode =
            TEST_JSON.readTree("""[{"wordId":"give","fromLessonId":"home-3","frame":"Give it back."}]""")
        assertEquals(expectedKept, kept)
    }

    @Test
    fun `a kept draft the kept file cannot take is not yet in the record, so a later run asks it again`() {
        val scene = JudgeCommandScene(root, listOf(answering(Verdict.Ok)))
        Files.createDirectories(scene.runs.resolve("kept.json.next"))

        val status: Int = scene.judge()

        assertEquals(1, status)
        val framesRecorded: List<String> = recordLines(scene)
            .filter { line -> line.path("line").asString() == "entry" }
            .map { entry -> entry.path("frame").asString() }
        assertEquals(listOf("Keep the change."), framesRecorded)
    }

    @Test
    fun `a record whose last line is cut off is read without it, so the judge asks that line's row alone`() {
        val scene = JudgeCommandScene(root, List(3) { answering(Verdict.Ok) })
        scene.judge("--kept-to" to scene.runs.resolve("first.json").toString())
        val record: Path = scene.runs.listDirectoryEntries("*.jsonl").single()
        val lines: List<String> = Files.readAllLines(record)
        val takeLine: Int = lines.indexOfFirst { line: String -> line.contains("Take a seat.") }
        Files.write(record, lines.take(takeLine) + lines[takeLine].dropLast(1))

        val status: Int = scene.judge("--kept-to" to scene.runs.resolve("second.json").toString())

        assertEquals(0, status, scene.errors)
        val sent: List<String> = listOf("Review Give it back..", "Review Take a seat..", "Review Take a seat..")
        assertEquals(sent, promptsSent(scene))
    }

    @Test
    fun `a line that is not JSON before a record's last refuses the judge, naming the file and the line`() {
        val scene = JudgeCommandScene(root)
        Files.createDirectories(scene.runs)
        val record: Path = Files.write(scene.runs.resolve("broken.jsonl"), listOf("{}", "{\"line\":\"ent", "{}"))

        val status: Int = scene.judge()

        assertEquals(1, status)
        assertTrue(scene.errors.contains("RecordUnreadable(file=$record, reason=line 2 is not JSON)"), scene.errors)
        assertEquals(0, scene.model.requests.size)
    }
}
