package com.emm.mygame.ai.sentencefeedback.infrastructure

import com.emm.mygame.ai.platform.infrastructure.commandline.ClockWait
import com.emm.mygame.ai.platform.infrastructure.commandline.MovableClock
import com.emm.mygame.ai.run.domain.LimitTable
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.ModelLimits
import com.emm.mygame.ai.run.domain.ModelParameters
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.PromptId
import com.emm.mygame.ai.run.domain.ReasoningEffort
import com.emm.mygame.ai.run.domain.RequestsAndTokens
import com.emm.mygame.ai.run.domain.RetryPolicy
import com.emm.mygame.ai.run.domain.RunEnd
import com.emm.mygame.ai.run.domain.RunHeader
import com.emm.mygame.ai.run.domain.RunPlan
import com.emm.mygame.ai.run.domain.SpendLedger
import com.emm.mygame.ai.run.domain.Vendor
import com.emm.mygame.ai.run.infrastructure.PromptReader
import com.emm.mygame.ai.run.infrastructure.TEST_JSON
import com.emm.mygame.ai.run.infrastructure.productionLimitTable
import com.emm.mygame.ai.sentencefeedback.application.AnswerSentence
import com.emm.mygame.ai.sentencefeedback.application.RunSentenceFeedback
import com.emm.mygame.ai.sentencefeedback.application.SentenceFeedbackRun
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackCandidate
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackDataset
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackEntry
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackExample
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackLabel
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackModel
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackPrompt
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackRecord
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackRecorder
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackRequest
import com.emm.mygame.ai.sentencefeedback.domain.ModelFeedback
import com.emm.mygame.ai.sentencefeedback.domain.SentenceFeedback
import com.emm.mygame.ai.sentencefeedback.domain.SentenceReading
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.fail
import java.nio.file.Path
import java.time.Duration
import java.time.Instant
import java.time.InstantSource
import kotlin.io.path.readText

private const val MOST_SENTENCE_CHARACTERS: Int = 200

private val folder: Path = Path.of(System.getProperty("mygame.ai.datasets")).resolve("sentence-feedback")

private val oneMinute: Duration = Duration.ofMinutes(1)

private val groqModel = ModelId("openai/gpt-oss-120b")

private val promptReader = FeedbackPromptReader(PromptReader(CommittedSentenceFeedbackTest::class.java.classLoader))

private val statedParameters = ModelParameters(
    maxCompletionTokens = 512,
    reasoningEffort = ReasoningEffort.Low,
    seed = 7,
    temperature = 0.0,
    topP = 1.0,
)

class CommittedSentenceFeedbackTest {
    private val jflegV1: FeedbackDataset by lazy { datasetIn("jfleg-v1.json") }

    private val jflegV2: FeedbackDataset by lazy { datasetIn("jfleg-v2.json") }

    private val jflegV3: FeedbackDataset by lazy { datasetIn("jfleg-v3.json") }

    private val jflegV4: FeedbackDataset by lazy { datasetIn("jfleg-v4.json") }

    private val prompt: FeedbackPrompt = promptOf("sentence-feedback-3")

    private val limits: LimitTable = productionLimitTable

    private val candidate = FeedbackCandidate(model = groqModel, prompt = prompt, parameters = statedParameters)

    @Test
    fun `jfleg-v1 holds 40 corrected and 20 natural examples`() {
        assertEquals(mapOf(FeedbackLabel.Corrected to 40, FeedbackLabel.Natural to 20), labelCountsOf(jflegV1))
    }

    @Test
    fun `jfleg-v2 holds 40 corrected and 18 natural examples`() {
        assertEquals(mapOf(FeedbackLabel.Corrected to 40, FeedbackLabel.Natural to 18), labelCountsOf(jflegV2))
    }

    @Test
    fun `jfleg-v3 holds 40 corrected examples of the dev split, then 20 natural ones of the test split`() {
        val expected: List<Pair<String, FeedbackLabel>> = correctedOfDevThenNaturalOfTest(40, 20)

        assertEquals(expected, splitsAndLabelsOf(jflegV3))
    }

    @Test
    fun `jfleg-v4 holds 40 corrected examples of the dev split, then 14 natural ones of the test split`() {
        val expected: List<Pair<String, FeedbackLabel>> = correctedOfDevThenNaturalOfTest(40, 14)

        assertEquals(expected, splitsAndLabelsOf(jflegV4))
    }

    @Test
    fun `each sentence is 200 characters or shorter and holds four references`() {
        val datasets: List<FeedbackDataset> = listOf(jflegV1, jflegV2, jflegV3, jflegV4)

        val long: List<String> = datasets.idsWhere { example -> example.sentence.length > MOST_SENTENCE_CHARACTERS }
        val notFour: List<String> = datasets.idsWhere { example -> example.references.size != 4 }

        assertEquals(emptyList<String>(), long)
        assertEquals(emptyList<String>(), notFour)
    }

    @Test
    fun `each example sits in its group under the reading, every reference changing it or none`() {
        val datasets: List<FeedbackDataset> = listOf(jflegV1, jflegV2, jflegV3, jflegV4)

        val outOfGroup: List<String> = datasets.idsWhere { example: FeedbackExample ->
            val changes: List<Boolean> = example.references.map { reference: String ->
                SentenceReading.of(reference) != SentenceReading.of(example.sentence)
            }
            when (example.label) {
                FeedbackLabel.Corrected -> !changes.all { change -> change }
                FeedbackLabel.Natural -> changes.any { change -> change }
            }
        }

        assertEquals(emptyList<String>(), outOfGroup)
    }

    @Test
    fun `jfleg-v2 shares no id and no sentence with jfleg-v1`() {
        assertEquals(emptyList<String>(), jflegV2.idsSharedWith(listOf(jflegV1)))
        assertEquals(emptyList<String>(), jflegV2.idsOfSentencesSharedWith(listOf(jflegV1)))
    }

    @Test
    fun `jfleg-v3 shares no id and no sentence with jfleg-v1 or jfleg-v2`() {
        assertEquals(emptyList<String>(), jflegV3.idsSharedWith(listOf(jflegV1, jflegV2)))
        assertEquals(emptyList<String>(), jflegV3.idsOfSentencesSharedWith(listOf(jflegV1, jflegV2)))
    }

    @Test
    fun `jfleg-v4 shares no id and no sentence with jfleg-v1, jfleg-v2 or jfleg-v3`() {
        assertEquals(emptyList<String>(), jflegV4.idsSharedWith(listOf(jflegV1, jflegV2, jflegV3)))
        assertEquals(emptyList<String>(), jflegV4.idsOfSentencesSharedWith(listOf(jflegV1, jflegV2, jflegV3)))
    }

    @Test
    fun `the folder's licence names JFLEG's authors and CC BY-NC-SA 4`() {
        val licence: String = folder.resolve("LICENSE.md").readText()

        listOf("Courtney Napoles", "Keisuke Sakaguchi", "Joel Tetreault", "(CC BY-NC-SA 4.0)").forEach { name ->
            assertTrue(licence.contains(name), "the licence names $name")
        }
    }

    @Test
    fun `the run of sentence-feedback-1 over jfleg-v1 at 512 completion tokens fits 100 000 tokens at the Groq row`() {
        val firstCandidate: FeedbackCandidate = candidate.copy(prompt = promptOf("sentence-feedback-1"))
        val plan = RunPlan(
            candidateCalls = jflegV1.examples.map { example -> firstCandidate.callOn(example.sentence) },
            retryCount = 0,
            candidateCap = RequestsAndTokens(requests = 60, tokens = 100_000),
        )

        assertTrue(plan.admit(limits, Vendor("Groq")) is Outcome.Success, "the plan is admitted under the cap")
    }

    @Test
    fun `the run of sentence-feedback-2 over jfleg-v2 at 512 completion tokens fits 55 000 tokens at the Groq row`() {
        val secondCandidate = FeedbackCandidate(
            model = groqModel,
            prompt = promptOf("sentence-feedback-2"),
            parameters = statedParameters,
        )
        val plan = RunPlan(
            candidateCalls = jflegV2.examples.map { example -> secondCandidate.callOn(example.sentence) },
            retryCount = 0,
            candidateCap = RequestsAndTokens(requests = 58, tokens = 55_000),
        )

        val admitted: Outcome<RunPlan.Admitted> = plan.admit(limits, Vendor("Groq"))

        val groqRow: ModelLimits = limits.models.getValue(groqModel)
        val most = RequestsAndTokens(requests = 58, tokens = 53_158)
        assertEquals(Outcome.Success(RunPlan.Admitted(groqRow, most)), admitted)
    }

    @Test
    fun `the second look of sentence-feedback-3 over jfleg-v2 is admitted and sends at most 10 requests a minute`() {
        val secondLook: Look = lookOfTheThirdPromptOver(jflegV2)

        assertEquals(RequestsAndTokens(requests = 58, tokens = 53_158), secondLook.printedMost)
        assertEquals(RunEnd.Complete, secondLook.end)
        assertEquals(58, secondLook.sentAt.size)
        assertTrue(secondLook.mostInAMinute <= 10, "a minute holds ${secondLook.mostInAMinute} requests")
    }

    @Test
    fun `the first look of sentence-feedback-3 over jfleg-v3 is admitted and sends at most 10 requests a minute`() {
        val firstLook: Look = lookOfTheThirdPromptOver(jflegV3)

        assertEquals(RequestsAndTokens(requests = 60, tokens = 54_957), firstLook.printedMost)
        assertEquals(RunEnd.Complete, firstLook.end)
        assertEquals(60, firstLook.sentAt.size)
        assertTrue(firstLook.mostInAMinute <= 10, "a minute holds ${firstLook.mostInAMinute} requests")
    }

    @Test
    fun `the first look of sentence-feedback-3 over jfleg-v4 is admitted and sends at most 10 requests a minute`() {
        val firstLook: Look = lookOfTheThirdPromptOver(jflegV4)

        assertEquals(RequestsAndTokens(requests = 54, tokens = 49_380), firstLook.printedMost)
        assertEquals(RunEnd.Complete, firstLook.end)
        assertEquals(54, firstLook.sentAt.size)
        assertTrue(firstLook.mostInAMinute <= 10, "a minute holds ${firstLook.mostInAMinute} requests")
    }

    @Test
    fun `one request with a 200-character sentence is 1 500 tokens or fewer at the Groq row`() {
        val longest: String = "a".repeat(MOST_SENTENCE_CHARACTERS)

        val worstCase: Long = limits.models.getValue(groqModel).worstCaseOf(candidate.callOn(longest)).tokens

        assertTrue(worstCase <= 1_500, "a request at its most is $worstCase tokens")
    }

    @Test
    fun `the prompt states its fixed part and the schema before the sentence, which comes last`() {
        val template: String = prompt.template

        assertTrue(template.indexOf("\"kind\"") in 0 until template.indexOf("{{sentence}}"), "the schema comes first")
        assertEquals("{{sentence}}", template.trimEnd().takeLast("{{sentence}}".length))
    }

    private fun lookOfTheThirdPromptOver(dataset: FeedbackDataset): Look {
        val clock = MovableClock(Instant.parse("2026-12-25T10:00:00Z"))
        val model = NaturalAnswersNotingInstants(clock)
        val run = RunSentenceFeedback(limits, clock, AnswerSentence(model), ClockWait(clock), UnkeptRecord)
        var printedMost: RequestsAndTokens? = null

        val outcome: Outcome<FeedbackRecord> = run.execute(
            SentenceFeedbackRun(
                candidate = candidate,
                dataset = dataset,
                ledger = SpendLedger(RequestsAndTokens(requests = 60, tokens = 55_000)),
                retries = RetryPolicy(count = 0, defaultWait = oneMinute, longestWait = oneMinute),
            ),
        ) { header: RunHeader -> printedMost = header.candidateMost }

        return Look(printedMost, end = (outcome as Outcome.Success).value.end, sentAt = model.sentAt)
    }
}

private class Look(val printedMost: RequestsAndTokens?, val end: RunEnd, val sentAt: List<Instant>) {
    val mostInAMinute: Int = sentAt.maxOf { first: Instant ->
        sentAt.count { sent: Instant -> sent >= first && sent < first.plus(oneMinute) }
    }
}

private class NaturalAnswersNotingInstants(private val clock: InstantSource) : FeedbackModel {
    private val _sentAt: MutableList<Instant> = mutableListOf()
    val sentAt: List<Instant> get() = _sentAt

    override val vendor: Vendor = Vendor("Groq")

    override fun feedbackOn(request: FeedbackRequest, limits: ModelLimits): Outcome<ModelFeedback> {
        _sentAt += clock.instant()
        return answeredWith(SentenceFeedback.Natural)
    }
}

private object UnkeptRecord : FeedbackRecorder {
    override fun recordHeader(header: RunHeader): Outcome<Unit> = Outcome.Success(Unit)

    override fun recordEntry(entry: FeedbackEntry): Outcome<Unit> = Outcome.Success(Unit)

    override fun recordEnd(end: RunEnd): Outcome<Unit> = Outcome.Success(Unit)
}

private fun promptOf(id: String): FeedbackPrompt =
    when (val read: Outcome<FeedbackPrompt> = promptReader.read(PromptId(id))) {
        is Outcome.Success -> read.value
        is Outcome.Failure -> fail("the prompt $id is unreadable: ${read.failure}")
    }

private fun datasetIn(fileName: String): FeedbackDataset =
    when (val read: Outcome<FeedbackDataset> = FeedbackDatasetReader(TEST_JSON).read(folder.resolve(fileName))) {
        is Outcome.Success -> read.value
        is Outcome.Failure -> fail("$fileName is unreadable: ${read.failure}")
    }

private fun labelCountsOf(dataset: FeedbackDataset): Map<FeedbackLabel, Int> =
    dataset.examples.groupingBy(FeedbackExample::label).eachCount()

private fun splitsAndLabelsOf(dataset: FeedbackDataset): List<Pair<String, FeedbackLabel>> =
    dataset.examples.map { example -> example.id.value.substringBefore('-') to example.label }

private fun correctedOfDevThenNaturalOfTest(correctedCount: Int, naturalCount: Int): List<Pair<String, FeedbackLabel>> =
    List(correctedCount) { "dev" to FeedbackLabel.Corrected } + List(naturalCount) { "test" to FeedbackLabel.Natural }

private fun List<FeedbackDataset>.idsWhere(isFound: (FeedbackExample) -> Boolean): List<String> =
    flatMap { dataset: FeedbackDataset ->
        val name: String = "${dataset.id.name}-v${dataset.id.version}"
        dataset.examples.filter(isFound).map { example -> "$name/${example.id.value}" }
    }

private fun FeedbackDataset.idsSharedWith(earlier: List<FeedbackDataset>): List<String> {
    val earlierIds: Set<String> = earlier.flatMap(FeedbackDataset::examples).map { example -> example.id.value }.toSet()
    return listOf(this).idsWhere { example -> example.id.value in earlierIds }
}

private fun FeedbackDataset.idsOfSentencesSharedWith(earlier: List<FeedbackDataset>): List<String> {
    val earlierExamples: List<FeedbackExample> = earlier.flatMap(FeedbackDataset::examples)
    val earlierReadings: Set<SentenceReading> =
        earlierExamples.map { example -> SentenceReading.of(example.sentence) }.toSet()
    return listOf(this).idsWhere { example -> SentenceReading.of(example.sentence) in earlierReadings }
}
