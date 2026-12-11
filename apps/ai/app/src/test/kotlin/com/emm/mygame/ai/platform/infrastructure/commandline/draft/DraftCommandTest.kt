package com.emm.mygame.ai.platform.infrastructure.commandline.draft

import com.emm.mygame.ai.drafting.domain.ModelDrafts
import com.emm.mygame.ai.drafting.infrastructure.briefJson
import com.emm.mygame.ai.platform.infrastructure.commandline.CANDIDATE
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.infrastructure.TEST_JSON
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import tools.jackson.databind.JsonNode
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.listDirectoryEntries

private fun giveDrafts(): Outcome<ModelDrafts> = drafting("Give it.", "Give up.", "Give in.")

private fun takeDrafts(): Outcome<ModelDrafts> = drafting("Take it.", "Take two.", "Take off.")

private fun framesIn(file: Path): List<String> =
    TEST_JSON.readTree(Files.readString(file)).values().map { draft: JsonNode -> draft.path("frame").asString() }

private class RunKilled : RuntimeException()

class DraftCommandTest {
    @TempDir
    private lateinit var root: Path

    private val runs: Path
        get() = root.resolve("checkout/apps/ai/runs")

    private fun moveTheRecordAside() {
        Files.move(runs.listDirectoryEntries("*.jsonl").single(), runs.resolve("moved.jsonl"))
    }

    @Test
    fun `every flag is required, so a missing one exits 64 naming it and sends nothing`() {
        val scene = DraftCommandScene(root)

        val status: Int = scene.draftWith(scene.completeFlags() - "--drafts-to")

        assertEquals(64, status)
        assertTrue(scene.errors.contains("missing --drafts-to"), scene.errors)
        assertEquals(0, scene.model.requests.size)
    }

    @Test
    fun `a cap above 10 requests or 300 000 tokens, or an output cap above 10 000, exits 64 sending nothing`() {
        val scene = DraftCommandScene(root)

        val overCaps: List<Pair<String, String>> =
            listOf("--cap-requests" to "11", "--cap-tokens" to "300001", "--max-output-tokens" to "10001")

        val statuses: List<Int> = overCaps
            .map { override: Pair<String, String> -> scene.draft(override) }

        assertEquals(listOf(64, 64, 64), statuses)
        val refusal: String = "malformed --cap-requests: '11', expected a whole number from 1 to 10"
        assertTrue(scene.errors.contains(refusal), scene.errors)
        assertTrue(scene.errors.contains("malformed --cap-tokens"), scene.errors)
        assertTrue(scene.errors.contains("malformed --max-output-tokens"), scene.errors)
        assertEquals(0, scene.model.requests.size)
    }

    @Test
    fun `a file of drafts outside apps-ai-runs exits 64 sending nothing`() {
        val scene = DraftCommandScene(root)

        val status: Int = scene.draft("--drafts-to" to scene.checkout.resolve("drafts.json").toString())

        assertEquals(64, status)
        assertEquals(0, scene.model.requests.size)
    }

    @Test
    fun `the most the run can use and its cap print before the first call`() {
        val scene = DraftCommandScene(root, listOf(giveDrafts(), takeDrafts()))

        val status: Int = scene.draft()

        assertEquals(0, status)
        val printed: String = scene.model.printedBeforeFirstCall.orEmpty()
        assertTrue(printed.contains("most for gemini-4-hydrogen: 2 requests, 20030 tokens"), printed)
        assertTrue(printed.contains("cap for gemini-4-hydrogen: 10 requests, 300000 tokens"), printed)
    }

    @Test
    fun `the drafts are written under apps-ai-runs, a sentence twice written once, recorded with the model named`() {
        val scene = DraftCommandScene(root, listOf(drafting("Give it.", "Give it.", "Give in."), takeDrafts()))

        scene.draft()

        val drafts: List<JsonNode> =
            TEST_JSON.readTree(Files.readString(scene.runs.resolve("drafts.json"))).values().toList()
        val record: List<String> = Files.readAllLines(scene.runs.listDirectoryEntries("*.jsonl").single())
        val frames: List<String> = drafts.map { draft: JsonNode -> draft.path("frame").asString() }
        assertEquals(listOf("Give it.", "Give in.", "Take it.", "Take two.", "Take off."), frames)
        assertEquals("home-4", drafts.last().path("fromLessonId").asString())
        assertTrue(record[1].contains("\"servedModel\":\"gemini-4-hydrogen\""), record[1])
    }

    @Test
    fun `a brief a record drafted with the same prompt and model is not sent and is printed as skipped`() {
        val giveAlone: Path = Files.writeString(root.resolve("give.json"), "[${briefJson("give", "home-3")}]")
        val scene = DraftCommandScene(root, listOf(giveDrafts(), takeDrafts()))
        scene.draft("--briefs" to giveAlone.toString(), "--drafts-to" to scene.runs.resolve("first.json").toString())

        val status: Int = scene.draft("--drafts-to" to scene.runs.resolve("second.json").toString())

        assertEquals(0, status)
        val skipped: String = "skipped give for home-3: drafted before with draft-test on gemini-4-hydrogen"
        assertTrue(scene.output.contains(skipped), scene.output)
        val prompts: List<String> = scene.model.requests.map { request -> request.prompt }
        assertEquals(listOf("Draft for give.", "Draft for take."), prompts)
    }

    @Test
    fun `a run whose every brief was drafted before prints each one as skipped, then fails`() {
        val scene = DraftCommandScene(root, listOf(giveDrafts(), takeDrafts()))
        scene.draft("--drafts-to" to runs.resolve("first.json").toString())

        val status: Int = scene.draft("--drafts-to" to runs.resolve("second.json").toString())

        assertEquals(1, status)
        val skipped: List<String> = scene.output.lines().filter { line: String -> line.startsWith("skipped ") }
        val expected: List<String> = listOf(
            "skipped give for home-3: drafted before with draft-test on gemini-4-hydrogen",
            "skipped take for home-4: drafted before with draft-test on gemini-4-hydrogen",
        )
        assertEquals(expected, skipped)
        assertTrue(scene.errors.contains("the draft failed: NoBriefLeft("), scene.errors)
        assertEquals(2, scene.model.requests.size)
        assertTrue(Files.notExists(runs.resolve("second.json")))
    }

    @Test
    fun `a run with no brief left prints each skipped brief's bare word and lesson ids in its failure line`() {
        val scene = DraftCommandScene(root, listOf(giveDrafts(), takeDrafts()))
        scene.draft("--drafts-to" to runs.resolve("first.json").toString())

        scene.draft("--drafts-to" to runs.resolve("second.json").toString())

        val failureLine: String = scene.errors.lines().single { line: String -> line.startsWith("the draft failed: ") }
        val expected: String = "the draft failed: NoBriefLeft(skipped=[" +
            "BriefKey(wordId=give, fromLessonId=home-3), BriefKey(wordId=take, fromLessonId=home-4)])"
        assertEquals(expected, failureLine)
    }

    @Test
    fun `refuses a model whose vendor has no adapter wired to the command, sending nothing`() {
        val scene = DraftCommandScene(root, answers = listOf(giveDrafts(), takeDrafts()))

        val status: Int =
            scene.draft("--model" to CANDIDATE, "--cap-tokens" to "5000", "--max-output-tokens" to "100")

        assertEquals(0, scene.model.requests.size)
        assertNotEquals(0, status)
        assertTrue(scene.errors.contains(CANDIDATE) && scene.errors.contains("Groq"), scene.errors)
        assertTrue(Files.notExists(scene.runs))
    }

    @Test
    fun `a file of drafts that already exists exits 1 sending nothing`() {
        val scene = DraftCommandScene(root)
        Files.createDirectories(scene.runs)
        Files.writeString(scene.runs.resolve("drafts.json"), "[]")

        val status: Int = scene.draft()

        assertEquals(1, status)
        assertTrue(scene.errors.contains("DraftsUnwritable("), scene.errors)
        assertEquals(0, scene.model.requests.size)
    }

    @Test
    fun `a plan over the cap prints its failure and exits 1 sending nothing and writing no drafts`() {
        val scene = DraftCommandScene(root)

        val status: Int = scene.draft("--cap-tokens" to "10000")

        assertEquals(1, status)
        assertTrue(scene.errors.contains("OverCap("), scene.errors)
        assertEquals(0, scene.model.requests.size)
        assertTrue(Files.notExists(scene.runs.resolve("drafts.json")))
    }

    @Test
    fun `a run stopped by its recorder leaves every recorded draft in its file, so the next run loses none`() {
        val answers: List<Outcome<ModelDrafts>> = listOf(giveDrafts(), takeDrafts(), takeDrafts())
        val scene = DraftCommandScene(root, answers) { request: Int -> if (request == 2) moveTheRecordAside() }
        val stoppedStatus: Int = scene.draft("--drafts-to" to runs.resolve("first.json").toString())

        val status: Int = scene.draft("--drafts-to" to runs.resolve("second.json").toString())

        assertEquals(listOf(1, 0), listOf(stoppedStatus, status))
        assertTrue(scene.errors.contains("RecordUnwritable("), scene.errors)
        assertTrue(Files.exists(runs.resolve("first.json")), "the stopped run left no file of drafts")
        assertTrue(framesIn(runs.resolve("first.json")).containsAll(listOf("Give it.", "Give up.", "Give in.")))
        assertEquals(listOf("Take it.", "Take two.", "Take off."), framesIn(runs.resolve("second.json")))
    }

    @Test
    fun `a run killed after a recorded answer already holds its drafts in the file`() {
        val answers: List<Outcome<ModelDrafts>> = listOf(giveDrafts(), takeDrafts())
        val scene = DraftCommandScene(root, answers) { request: Int -> if (request == 2) throw RunKilled() }

        assertThrows(RunKilled::class.java) { scene.draft() }

        assertTrue(Files.exists(runs.resolve("drafts.json")), "the killed run left no file of drafts")
        assertEquals(listOf("Give it.", "Give up.", "Give in."), framesIn(runs.resolve("drafts.json")))
    }

    @Test
    fun `drafts the file cannot take are not in the record, so a later run drafts their brief again`() {
        val scene = DraftCommandScene(root, listOf(giveDrafts(), takeDrafts()))
        Files.createDirectories(runs.resolve("drafts.json.next"))

        val status: Int = scene.draft()

        assertEquals(1, status)
        val record: List<String> = Files.readAllLines(runs.listDirectoryEntries("*.jsonl").single())
        assertEquals(emptyList<String>(), record.filter { line: String -> line.contains("\"line\":\"entry\"") })
    }
}
