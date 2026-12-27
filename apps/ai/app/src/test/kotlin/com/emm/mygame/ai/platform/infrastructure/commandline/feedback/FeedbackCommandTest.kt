package com.emm.mygame.ai.platform.infrastructure.commandline.feedback

import com.emm.mygame.ai.platform.infrastructure.commandline.CANDIDATE
import com.emm.mygame.ai.platform.infrastructure.commandline.ClockWait
import com.emm.mygame.ai.platform.infrastructure.commandline.EXIT_USAGE
import com.emm.mygame.ai.platform.infrastructure.commandline.FIXTURE_LIMITS
import com.emm.mygame.ai.platform.infrastructure.commandline.MovableClock
import com.emm.mygame.ai.platform.infrastructure.commandline.answering
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.ModelLimits
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.TokenUsage
import com.emm.mygame.ai.run.domain.RetryPolicy
import com.emm.mygame.ai.run.domain.Vendor
import com.emm.mygame.ai.run.infrastructure.JsonLinesRecord
import com.emm.mygame.ai.run.infrastructure.PromptReader
import com.emm.mygame.ai.run.infrastructure.TEST_JSON
import com.emm.mygame.ai.run.infrastructure.runRecordFailures
import com.emm.mygame.ai.sentencefeedback.application.AnswerSentence
import com.emm.mygame.ai.sentencefeedback.application.RunSentenceFeedback
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackModel
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackRequest
import com.emm.mygame.ai.sentencefeedback.domain.ModelFeedback
import com.emm.mygame.ai.sentencefeedback.domain.SentenceFeedback
import com.emm.mygame.ai.sentencefeedback.infrastructure.FeedbackDatasetReader
import com.emm.mygame.ai.sentencefeedback.infrastructure.FeedbackPromptReader
import com.emm.mygame.ai.sentencefeedback.infrastructure.JsonLinesFeedbackRecorder
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.ByteArrayOutputStream
import java.io.PrintStream
import java.nio.file.Files
import java.nio.file.Path
import java.time.Duration
import java.time.Instant

private val committedDataset: Path =
    Path.of(System.getProperty("mygame.ai.datasets")).resolve("sentence-feedback").resolve("jfleg-v1.json")

private val kindDataset: String = """
    {
      "name": "jfleg",
      "version": 4,
      "examples": [
        ${exampleOf("closer", "I need two ticket.", "I need two tickets.", "corrected")},
        ${exampleOf("as-far", "She have a car.", "She has a car.", "corrected")},
        ${exampleOf("lost", "Him the go of.", "He goes there.", "corrected")},
        ${exampleOf("fine", "The library opens at nine.", "The library opens at nine.", "natural")}
      ]
    }
""".trimIndent()

private fun exampleOf(id: String, sentence: String, reference: String, label: String): String =
    """{"id": "$id", "sentence": "$sentence", "references": ["$reference"], "label": "$label"}"""

private fun kindAnswerTo(prompt: String): SentenceFeedback = when {
    "I need two ticket." in prompt -> SentenceFeedback.Corrected("I need two tickets.")
    "She have a car." in prompt -> SentenceFeedback.Corrected("She have a bike.")
    "Him the go of." in prompt -> SentenceFeedback.Unclear
    else -> SentenceFeedback.Natural
}

private class AnsweringBy(private val answerTo: (prompt: String) -> SentenceFeedback) : FeedbackModel {
    override val vendor: Vendor = Vendor("Groq")

    override fun feedbackOn(request: FeedbackRequest, limits: ModelLimits): Outcome<ModelFeedback> = Outcome.Success(
        ModelFeedback(
            feedback = answerTo(request.prompt),
            servedModel = ModelId(CANDIDATE),
            usage = TokenUsage.WithUsage(tokens = 300),
            promptTokens = 200,
            cachedTokens = 128,
            completionTokens = 100,
        ),
    )
}

class FeedbackCommandTest {
    @TempDir
    lateinit var root: Path

    private val printed: ByteArrayOutputStream = ByteArrayOutputStream()

    private fun command(answerTo: (prompt: String) -> SentenceFeedback): FeedbackCommand {
        val clock = MovableClock(Instant.parse("2026-12-04T10:00:00Z"))
        return FeedbackCommand(
            prompts = FeedbackPromptReader(PromptReader(javaClass.classLoader)),
            datasets = FeedbackDatasetReader(TEST_JSON),
            feedback = RunSentenceFeedback(
                limits = FIXTURE_LIMITS,
                clock = clock,
                answering = AnswerSentence(AnsweringBy(answerTo)),
                wait = ClockWait(clock),
                recorder = JsonLinesFeedbackRecorder(JsonLinesRecord(root, TEST_JSON, runRecordFailures)),
            ),
            retryPolicyOf = { retryCount: Int ->
                RetryPolicy(
                    count = retryCount,
                    defaultWait = Duration.ofSeconds(10),
                    longestWait = Duration.ofSeconds(60),
                )
            },
            output = PrintStream(printed, true),
            errors = PrintStream(ByteArrayOutputStream(), true),
        )
    }

    private fun flags(dataset: Path): List<String> = listOf(
        "--dataset", dataset.toString(), "--prompt", "sentence-feedback-1", "--model", CANDIDATE,
        "--cap-requests", "60", "--cap-tokens", "100000", "--retries", "0", "--max-completion-tokens", "512",
        "--reasoning-effort", "low", "--seed", "7", "--temperature", "0", "--top-p", "1",
    )

    @Test
    fun `a complete run prints the three counts beside the bar and whether it cleared, and exits 0`() {
        val exit: Int = command { SentenceFeedback.Natural }.run(flags(committedDataset))

        val lines: List<String> = printed.toString().lines()
        assertEquals(0, exit)
        assertTrue("missed 40, the bar at most 4" in lines, printed.toString())
        assertTrue("good corrections 0, the bar at least 28" in lines, printed.toString())
        assertTrue("left alone 20, the bar at least 14" in lines, printed.toString())
        assertTrue("cached tokens 7680" in lines, printed.toString())
        assertTrue("not cleared" in lines, printed.toString())
    }

    @Test
    fun `a run over jfleg-v4 prints its three counts beside their bar, then the two counts with no bar`() {
        val dataset: Path = Files.writeString(root.resolve("jfleg-v4.json"), kindDataset)

        val exit: Int = command(::kindAnswerTo).run(flags(dataset))

        val counts: List<String> = printed.toString().lines().filter { line: String -> "bar" in line }
        assertEquals(0, exit)
        assertEquals(
            listOf(
                "missed 0, the bar at most 4",
                "caught 2, the bar at least 28",
                "left alone 1, the bar at least 11",
                "good corrections 1, no bar",
                "unclear answers to corrected examples 1, no bar",
            ),
            counts,
        )
    }

    @Test
    fun `a missing flag is refused with the usage exit`() {
        assertEquals(EXIT_USAGE, command { SentenceFeedback.Natural }.run(flags(committedDataset).dropLast(2)))
    }
}
