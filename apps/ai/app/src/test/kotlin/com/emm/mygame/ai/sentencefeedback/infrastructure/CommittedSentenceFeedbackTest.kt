package com.emm.mygame.ai.sentencefeedback.infrastructure

import com.emm.mygame.ai.run.domain.LimitTable
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.ModelLimits
import com.emm.mygame.ai.run.domain.ModelParameters
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.PromptId
import com.emm.mygame.ai.run.domain.ReasoningEffort
import com.emm.mygame.ai.run.domain.RequestsAndTokens
import com.emm.mygame.ai.run.domain.RunPlan
import com.emm.mygame.ai.run.domain.Vendor
import com.emm.mygame.ai.run.infrastructure.PromptReader
import com.emm.mygame.ai.run.infrastructure.TEST_JSON
import com.emm.mygame.ai.run.infrastructure.productionLimitTable
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackCandidate
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackDataset
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackExample
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackLabel
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackPrompt
import com.emm.mygame.ai.sentencefeedback.domain.SentenceReading
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.fail
import java.nio.file.Path
import kotlin.io.path.readText

private const val MOST_SENTENCE_CHARACTERS: Int = 200

private val folder: Path = Path.of(System.getProperty("mygame.ai.datasets")).resolve("sentence-feedback")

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

    private val prompt: FeedbackPrompt = promptOf("sentence-feedback-1")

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
    fun `each sentence is 200 characters or shorter and holds four references`() {
        val datasets: List<FeedbackDataset> = listOf(jflegV1, jflegV2)

        val long: List<String> = datasets.idsWhere { example -> example.sentence.length > MOST_SENTENCE_CHARACTERS }
        val notFour: List<String> = datasets.idsWhere { example -> example.references.size != 4 }

        assertEquals(emptyList<String>(), long)
        assertEquals(emptyList<String>(), notFour)
    }

    @Test
    fun `each example sits in its group under the reading, every reference changing it or none`() {
        val outOfGroup: List<String> = listOf(jflegV1, jflegV2).idsWhere { example: FeedbackExample ->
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
        val v1Ids: Set<String> = jflegV1.examples.map { example -> example.id.value }.toSet()
        val v1Sentences: Set<String> = jflegV1.examples.map(FeedbackExample::sentence).toSet()

        val sharedIds: List<String> = listOf(jflegV2).idsWhere { example -> example.id.value in v1Ids }
        val sharedSentences: List<String> = listOf(jflegV2).idsWhere { example -> example.sentence in v1Sentences }

        assertEquals(emptyList<String>(), sharedIds)
        assertEquals(emptyList<String>(), sharedSentences)
    }

    @Test
    fun `the folder's licence names JFLEG's authors and CC BY-NC-SA 4`() {
        val licence: String = folder.resolve("LICENSE.md").readText()

        listOf("Courtney Napoles", "Keisuke Sakaguchi", "Joel Tetreault", "(CC BY-NC-SA 4.0)").forEach { name ->
            assertTrue(licence.contains(name), "the licence names $name")
        }
    }

    @Test
    fun `the run over jfleg-v1 at 512 completion tokens fits 100 000 tokens at the Groq row`() {
        val plan = RunPlan(
            candidateCalls = jflegV1.examples.map { example -> candidate.callOn(example.sentence) },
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

private fun List<FeedbackDataset>.idsWhere(isFound: (FeedbackExample) -> Boolean): List<String> =
    flatMap { dataset: FeedbackDataset ->
        val name: String = "${dataset.id.name}-v${dataset.id.version}"
        dataset.examples.filter(isFound).map { example -> "$name/${example.id.value}" }
    }
