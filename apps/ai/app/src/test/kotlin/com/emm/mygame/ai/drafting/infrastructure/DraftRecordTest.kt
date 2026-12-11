package com.emm.mygame.ai.drafting.infrastructure

import com.emm.mygame.ai.drafting.domain.BriefKey
import com.emm.mygame.ai.drafting.domain.DraftEntry
import com.emm.mygame.ai.drafting.domain.DraftHeader
import com.emm.mygame.ai.drafting.domain.DraftingFailure
import com.emm.mygame.ai.drafting.domain.EarlierDraftRecord
import com.emm.mygame.ai.drafting.domain.LessonId
import com.emm.mygame.ai.drafting.domain.ModelDrafts
import com.emm.mygame.ai.drafting.domain.WordId
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.PromptId
import com.emm.mygame.ai.run.domain.TokenUsage
import com.emm.mygame.ai.run.domain.RequestsAndTokens
import com.emm.mygame.ai.run.domain.RunEnd
import com.emm.mygame.ai.run.domain.RunFailure
import com.emm.mygame.ai.run.infrastructure.JsonLinesRecord
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption
import java.time.Duration
import java.time.Instant

class DraftRecordTest {
    @TempDir
    private lateinit var runs: Path

    private val json: JsonMapper = JsonMapper.builder().build()
    private val firstPrompt = PromptId("draft-later-frame-1")
    private val give = BriefKey(WordId("give"), LessonId("home-3"))
    private val take = BriefKey(WordId("take"), LessonId("home-4"))

    private fun headerOf(model: ModelId, prompt: PromptId, start: Instant): DraftHeader = DraftHeader(
        candidate = model,
        prompt = prompt,
        start = start,
        parameters = draftRequest().parameters,
        candidateCap = RequestsAndTokens(requests = 10, tokens = 300_000),
        candidateMost = RequestsAndTokens(requests = 2, tokens = 20_000),
        skipped = listOf(BriefKey(WordId("say"), LessonId("home-2"))),
    )

    private fun drafted(brief: BriefKey, vararg sentences: String): DraftEntry {
        val answer = ModelDrafts(sentences.toList(), HYDROGEN, TokenUsage.WithUsage(2_667))
        return DraftEntry(brief, Outcome.Success(answer), Duration.ofSeconds(3))
    }

    private fun offSchema(brief: BriefKey, usage: TokenUsage): DraftEntry =
        DraftEntry(brief, Outcome.Failure(RunFailure.AnswerOffSchema(HYDROGEN, usage)), Duration.ZERO)

    private fun recorderIn(directory: Path): JsonLinesDraftRecorder =
        JsonLinesDraftRecorder(JsonLinesRecord(directory, json, draftingRecordFailures))

    private fun recordRun(model: ModelId, prompt: PromptId, start: Instant, vararg entries: DraftEntry) {
        val recorder: JsonLinesDraftRecorder = recorderIn(runs)
        recorder.recordHeader(headerOf(model, prompt, start))
        entries.forEach(recorder::recordEntry)
        recorder.recordEnd(RunEnd.Complete)
    }

    private fun draftedUnder(directory: Path): Outcome<Set<BriefKey>> =
        when (val read: Outcome<List<EarlierDraftRecord>> = DraftedBriefsReader(directory, json).read()) {
            is Outcome.Failure -> read
            is Outcome.Success -> Outcome.Success(
                read.value.flatMap { record: EarlierDraftRecord -> record.draftedFor(firstPrompt, HYDROGEN) }.toSet(),
            )
        }

    private fun linesOf(file: Path): List<JsonNode> = Files.readAllLines(file).map(json::readTree)

    @Test
    fun `a record names its header, each brief's drafts with the model the response named, and its end`() {
        val recorded: DraftEntry = drafted(give, "Give it.", "Give it.", "Give up.")

        recordRun(HYDROGEN, firstPrompt, Instant.parse("2026-12-04T09:00:00Z"), recorded)

        val file: Path = runs.resolve("20261204T090000Z-gemini-4-hydrogen-draft-later-frame-1.jsonl")
        val (header: JsonNode, entry: JsonNode, end: JsonNode) = linesOf(file)
        assertEquals("draft", header.path("step").asString())
        assertEquals("medium", header.path("parameters").path("thinkingLevel").asString())
        assertEquals(8_000, header.path("parameters").path("maxOutputTokens").asInt())
        assertEquals(20_000L, header.path("candidateMost").path("tokens").asLong())
        assertEquals("say", header.path("skipped").path(0).path("wordId").asString())
        assertEquals(listOf("Give it.", "Give up."), entry.path("drafts").values().map(JsonNode::asString))
        assertEquals("gemini-4-hydrogen", entry.path("servedModel").asString())
        assertEquals(2_667L, entry.path("usageTokens").asLong())
        assertEquals("complete", end.path("end").asString())
    }

    @Test
    fun `every line is written byte for byte as earlier records hold it`() {
        val servedOther = DraftEntry(
            BriefKey(WordId("keep"), LessonId("home-5")),
            Outcome.Failure(RunFailure.ServedOtherModel(HYDROGEN, ModelId("gemini-4-helium"))),
            Duration.ofMillis(5),
        )

        recordRun(
            HYDROGEN,
            firstPrompt,
            Instant.parse("2026-12-04T09:00:00Z"),
            drafted(give, "Give it.", "Give it.", "Café, please."),
            offSchema(take, TokenUsage.WithUsage(90)),
            servedOther,
        )

        val expected: String = """
            {"line":"header","step":"draft","candidate":"gemini-4-hydrogen","prompt":"draft-later-frame-1","start":"2026-12-04T09:00:00Z","parameters":{"maxOutputTokens":8000,"thinkingLevel":"medium","seed":11,"temperature":1.0,"topP":0.95},"candidateCap":{"requests":10,"tokens":300000},"candidateMost":{"requests":2,"tokens":20000},"skipped":[{"wordId":"say","fromLessonId":"home-2"}]}
            {"wordId":"give","fromLessonId":"home-3","line":"entry","drafts":["Give it.","Café, please."],"failure":null,"servedModel":"gemini-4-hydrogen","usageTokens":2667,"latencyMs":3000}
            {"wordId":"take","fromLessonId":"home-4","line":"entry","drafts":null,"failure":"AnswerOffSchema","servedModel":null,"usageTokens":90,"latencyMs":0}
            {"wordId":"keep","fromLessonId":"home-5","line":"entry","drafts":null,"failure":"ServedOtherModel","servedModel":"gemini-4-helium","usageTokens":null,"latencyMs":5}
            {"line":"end","end":"complete","failure":null}
        """.trimIndent() + "\n"
        val file: Path = runs.resolve("20261204T090000Z-gemini-4-hydrogen-draft-later-frame-1.jsonl")
        assertEquals(expected, Files.readString(file))
    }

    @Test
    fun `a failed answer is recorded by its failure's name with the usage it carries`() {
        val recorded: DraftEntry = offSchema(take, TokenUsage.WithUsage(90))

        recordRun(HYDROGEN, firstPrompt, Instant.parse("2026-12-04T09:00:00Z"), recorded)

        val entry: JsonNode = linesOf(runs.resolve("20261204T090000Z-gemini-4-hydrogen-draft-later-frame-1.jsonl"))[1]
        assertEquals("AnswerOffSchema", entry.path("failure").asString())
        assertEquals(true, entry.path("drafts").isNull)
        assertEquals(90L, entry.path("usageTokens").asLong())
    }

    @Test
    fun `a record never overwrites a file`() {
        val start: Instant = Instant.parse("2026-12-04T09:00:00Z")
        recordRun(HYDROGEN, firstPrompt, start)

        val recorder: JsonLinesDraftRecorder = recorderIn(runs)

        val outcome: Outcome<Unit> = recorder.recordHeader(headerOf(HYDROGEN, firstPrompt, start))

        val file: String = runs.resolve("20261204T090000Z-gemini-4-hydrogen-draft-later-frame-1.jsonl").toString()
        assertEquals(Outcome.Failure(DraftingFailure.RecordUnwritable(file, "already exists")), outcome)
    }

    @Test
    fun `a record directory that cannot be made answers the failure the draft command prints`() {
        val notADirectory: Path = Files.writeString(runs.resolve("runs"), "")
        val header: DraftHeader = headerOf(HYDROGEN, firstPrompt, Instant.parse("2026-12-04T09:00:00Z"))

        val outcome: Outcome<Unit> = recorderIn(notADirectory).recordHeader(header)

        val failure = DraftingFailure.RecordUnwritable(notADirectory.toString(), "already exists")
        assertEquals(Outcome.Failure(failure), outcome)
    }

    @Test
    fun `the briefs drafted are those a record of the same prompt and model drafted, never one it failed`() {
        val start: Instant = Instant.parse("2026-12-04T09:00:00Z")
        recordRun(HYDROGEN, firstPrompt, start, drafted(give, "Give it."), offSchema(take, TokenUsage.NoUsage))

        val outcome: Outcome<Set<BriefKey>> = draftedUnder(runs)

        assertEquals(Outcome.Success(setOf(give)), outcome)
    }

    @Test
    fun `an entry with a blank word or lesson id drafted no brief`() {
        recordRun(HYDROGEN, firstPrompt, Instant.parse("2026-12-04T09:00:00Z"), drafted(give, "Give it."))
        val file: Path = runs.resolve("20261204T090000Z-gemini-4-hydrogen-draft-later-frame-1.jsonl")
        val noWord: String = """{"line":"entry","fromLessonId":"home-4","drafts":["Take it."]}"""
        val blankLesson: String = """{"line":"entry","wordId":"take","fromLessonId":" ","drafts":["Take it."]}"""
        Files.writeString(file, "$noWord\n$blankLesson\n", StandardOpenOption.APPEND)

        val outcome: Outcome<Set<BriefKey>> = draftedUnder(runs)

        assertEquals(Outcome.Success(setOf(give)), outcome)
    }

    @Test
    fun `a record of another prompt or another model drafted nothing for this one`() {
        val nine: Instant = Instant.parse("2026-12-04T09:00:00Z")
        recordRun(HYDROGEN, PromptId("draft-later-frame-2"), nine, drafted(give, "Give it."))
        recordRun(ModelId("gemini-4-helium"), firstPrompt, nine.plusSeconds(3_600), drafted(take, "Take it."))

        val outcome: Outcome<Set<BriefKey>> = draftedUnder(runs)

        assertEquals(Outcome.Success(emptySet<BriefKey>()), outcome)
    }

    @Test
    fun `a content review record and a missing directory drafted nothing`() {
        val review: String = """{"line":"header","candidate":"gemini-4-hydrogen","prompt":"draft-later-frame-1"}"""
        Files.writeString(runs.resolve("20261204T080000Z-gemini-4-hydrogen-draft-later-frame-1.jsonl"), review + "\n")

        val outcomes: List<Outcome<Set<BriefKey>>> = listOf(runs, runs.resolve("absent")).map { directory: Path ->
            draftedUnder(directory)
        }

        assertEquals(List(2) { Outcome.Success(emptySet<BriefKey>()) }, outcomes)
    }

    @Test
    fun `a record whose last line is not JSON is read without that line`() {
        recordRun(HYDROGEN, firstPrompt, Instant.parse("2026-12-04T09:00:00Z"), drafted(give, "Give it."))
        val file: Path = runs.resolve("20261204T090000Z-gemini-4-hydrogen-draft-later-frame-1.jsonl")
        Files.writeString(file, "{\"line\":\"ent", StandardOpenOption.APPEND)

        val outcome: Outcome<Set<BriefKey>> = draftedUnder(runs)

        assertEquals(Outcome.Success(setOf(give)), outcome)
    }

    @Test
    fun `a record cut off inside a character is read without its last line`() {
        recordRun(HYDROGEN, firstPrompt, Instant.parse("2026-12-04T09:00:00Z"), drafted(give, "Give it."))
        val file: Path = runs.resolve("20261204T090000Z-gemini-4-hydrogen-draft-later-frame-1.jsonl")
        val upToTheAccent: ByteArray = "{\"line\":\"entry\",\"drafts\":[\"Café".toByteArray()
        Files.write(file, upToTheAccent.copyOf(upToTheAccent.size - 1), StandardOpenOption.APPEND)

        val outcome: Outcome<Set<BriefKey>> = draftedUnder(runs)

        assertEquals(Outcome.Success(setOf(give)), outcome)
    }

    @Test
    fun `a line that is not JSON before a record's last is unreadable, naming the file and the line`() {
        recordRun(HYDROGEN, firstPrompt, Instant.parse("2026-12-04T09:00:00Z"), drafted(give, "Give it."))
        val file: Path = runs.resolve("20261204T090000Z-gemini-4-hydrogen-draft-later-frame-1.jsonl")
        val (header: String, entry: String, end: String) = Files.readAllLines(file)
        Files.write(file, listOf(header, entry.dropLast(1), end))

        val outcome: Outcome<Set<BriefKey>> = draftedUnder(runs)

        assertEquals(Outcome.Failure(DraftingFailure.RecordUnreadable(file.toString(), "line 2 is not JSON")), outcome)
    }
}
