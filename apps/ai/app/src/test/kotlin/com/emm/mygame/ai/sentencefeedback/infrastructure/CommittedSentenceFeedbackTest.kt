package com.emm.mygame.ai.sentencefeedback.infrastructure

import com.emm.mygame.ai.AiConfiguration
import com.emm.mygame.ai.contentreview.domain.ModelParameters
import com.emm.mygame.ai.contentreview.domain.PromptId
import com.emm.mygame.ai.contentreview.domain.ReasoningEffort
import com.emm.mygame.ai.contentreview.infrastructure.PromptReader
import com.emm.mygame.ai.contentreview.infrastructure.TEST_JSON
import com.emm.mygame.ai.run.domain.LimitTable
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RequestsAndTokens
import com.emm.mygame.ai.run.domain.RunPlan
import com.emm.mygame.ai.run.domain.Vendor
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackCandidate
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackDataset
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackExample
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackLabel
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackPrompt
import com.emm.mygame.ai.sentencefeedback.domain.SentenceReading
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.nio.file.Path
import kotlin.io.path.readText

private const val MOST_SENTENCE_CHARACTERS: Int = 200

private val folder: Path = Path.of(System.getProperty("mygame.ai.datasets")).resolve("sentence-feedback")

private val groqModel = ModelId("openai/gpt-oss-120b")

private val statedParameters = ModelParameters(
    maxCompletionTokens = 512,
    reasoningEffort = ReasoningEffort.Low,
    seed = 7,
    temperature = 0.0,
    topP = 1.0,
)

class CommittedSentenceFeedbackTest {
    private val dataset: FeedbackDataset =
        (FeedbackDatasetReader(TEST_JSON).read(folder.resolve("jfleg-v1.json")) as Outcome.Success).value

    private val prompt: FeedbackPrompt = (
        FeedbackPromptReader(PromptReader(javaClass.classLoader))
            .read(PromptId("sentence-feedback-1")) as Outcome.Success
        ).value

    private val limits: LimitTable = AiConfiguration().limitTable()

    private val candidate = FeedbackCandidate(model = groqModel, prompt = prompt, parameters = statedParameters)

    @Test
    fun `jfleg-v1 holds 40 corrected and 20 natural examples`() {
        val labels: Map<FeedbackLabel, Int> = dataset.examples.groupingBy(FeedbackExample::label).eachCount()

        assertEquals(mapOf(FeedbackLabel.Corrected to 40, FeedbackLabel.Natural to 20), labels)
    }

    @Test
    fun `each sentence is 200 characters or shorter and holds four references`() {
        val long: List<String> = dataset.examples
            .filter { example -> example.sentence.length > MOST_SENTENCE_CHARACTERS }
            .map { example -> example.id.value }
        val notFour: List<String> = dataset.examples.filter { example -> example.references.size != 4 }
            .map { example -> example.id.value }

        assertEquals(emptyList<String>(), long)
        assertEquals(emptyList<String>(), notFour)
    }

    @Test
    fun `each example sits in its group under the reading, every reference changing it or none`() {
        val outOfGroup: List<String> = dataset.examples.filter { example: FeedbackExample ->
            val changes: List<Boolean> = example.references.map { reference: String ->
                SentenceReading.of(reference) != SentenceReading.of(example.sentence)
            }
            when (example.label) {
                FeedbackLabel.Corrected -> !changes.all { change -> change }
                FeedbackLabel.Natural -> changes.any { change -> change }
            }
        }.map { example -> example.id.value }

        assertEquals(emptyList<String>(), outOfGroup)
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
            candidateCalls = dataset.examples.map { example -> candidate.callOn(example.sentence) },
            retryCount = 0,
            candidateCap = RequestsAndTokens(requests = 60, tokens = 100_000),
        )

        assertTrue(plan.admit(limits, Vendor("Groq")) is Outcome.Success, "the plan is admitted under the cap")
    }

    @Test
    fun `one request with a 200-character sentence is 1 500 tokens or fewer at the Groq row`() {
        val longest: String = "a".repeat(MOST_SENTENCE_CHARACTERS)

        val most: Long = limits.models.getValue(groqModel).mostOf(candidate.callOn(longest)).tokens

        assertTrue(most <= 1_500, "a request at its most is $most tokens")
    }

    @Test
    fun `the prompt states its fixed part and the schema before the sentence, which comes last`() {
        val template: String = prompt.template

        assertTrue(template.indexOf("\"kind\"") in 0 until template.indexOf("{{sentence}}"), "the schema comes first")
        assertEquals("{{sentence}}", template.trimEnd().takeLast("{{sentence}}".length))
    }
}
