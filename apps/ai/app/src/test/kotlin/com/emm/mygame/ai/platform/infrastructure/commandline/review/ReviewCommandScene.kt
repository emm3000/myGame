package com.emm.mygame.ai.platform.infrastructure.commandline.review

import com.emm.mygame.ai.contentreview.application.RunContentReview
import com.emm.mygame.ai.contentreview.domain.ModelVerdict
import com.emm.mygame.ai.contentreview.infrastructure.DatasetReader
import com.emm.mygame.ai.contentreview.infrastructure.JsonLinesReviewRecorder
import com.emm.mygame.ai.contentreview.infrastructure.ReviewPromptReader
import com.emm.mygame.ai.contentreview.infrastructure.datasetNode
import com.emm.mygame.ai.contentreview.infrastructure.exampleNode
import com.emm.mygame.ai.platform.infrastructure.commandline.CANDIDATE
import com.emm.mygame.ai.platform.infrastructure.commandline.ClockWait
import com.emm.mygame.ai.platform.infrastructure.commandline.CommandLine
import com.emm.mygame.ai.platform.infrastructure.commandline.FIXTURE_LIMITS
import com.emm.mygame.ai.platform.infrastructure.commandline.MovableClock
import com.emm.mygame.ai.platform.infrastructure.commandline.ScriptedVerdictModel
import com.emm.mygame.ai.platform.infrastructure.commandline.TEST_PROMPT_ID
import com.emm.mygame.ai.platform.infrastructure.commandline.TEST_PROMPT_TEMPLATE
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RetryPolicy
import com.emm.mygame.ai.run.infrastructure.JsonLinesRecord
import com.emm.mygame.ai.run.infrastructure.PromptReader
import com.emm.mygame.ai.run.infrastructure.TEST_JSON
import com.emm.mygame.ai.run.infrastructure.runRecordFailures
import tools.jackson.databind.node.ObjectNode
import java.io.ByteArrayOutputStream
import java.io.PrintStream
import java.net.URLClassLoader
import java.nio.file.Files
import java.nio.file.Path
import java.time.Duration
import java.time.Instant

class ReviewCommandScene(root: Path, answers: List<Outcome<ModelVerdict>> = emptyList()) {
    private val printedOut: ByteArrayOutputStream = ByteArrayOutputStream()
    private val printedErrors: ByteArrayOutputStream = ByteArrayOutputStream()
    private val clock: MovableClock = MovableClock(Instant.parse("2026-12-03T10:00:00Z"))

    val model: ScriptedVerdictModel = ScriptedVerdictModel(answers) { output }
    val checkout: Path = Files.createDirectories(root.resolve("checkout"))
    val runs: Path = checkout.resolve("apps/ai/runs")
    val datasets: Path = Files.createDirectories(root.resolve("datasets"))
    private val prompts: Path = Files.createDirectories(root.resolve("classpath/prompts"))

    val output: String
        get() = printedOut.toString(Charsets.UTF_8)

    val errors: String
        get() = printedErrors.toString(Charsets.UTF_8)

    private val commandLine: CommandLine

    init {
        Files.createDirectories(checkout.resolve(".git"))
        Files.writeString(prompts.resolve("$TEST_PROMPT_ID.txt"), TEST_PROMPT_TEMPLATE)
        val wait = ClockWait(clock)
        commandLine = CommandLine(
            errors = PrintStream(printedErrors, true, Charsets.UTF_8),
            commands = mapOf(
                "run" to ReviewCommand(
                    prompts = ReviewPromptReader(
                        PromptReader(URLClassLoader(arrayOf(prompts.parent.toUri().toURL()), null)),
                    ),
                    datasets = DatasetReader(TEST_JSON),
                    review = RunContentReview(
                        FIXTURE_LIMITS,
                        clock,
                        model,
                        wait,
                        JsonLinesReviewRecorder(JsonLinesRecord(runs, TEST_JSON, runRecordFailures)),
                    ),
                    retryPolicyOf = { retryCount: Int ->
                        RetryPolicy(
                            count = retryCount,
                            defaultWait = Duration.ofSeconds(1),
                            longestWait = Duration.ofSeconds(5),
                        )
                    },
                    output = PrintStream(printedOut, true, Charsets.UTF_8),
                    errors = PrintStream(printedErrors, true, Charsets.UTF_8),
                ),
            ),
        )
    }

    fun datasetOf(vararg labels: String): Path {
        val examples: List<ObjectNode> =
            labels.mapIndexed { index: Int, label: String -> exampleNode("home-${index + 1}", label) }
        val file: Path = datasets.resolve("content-review-v1.json")
        val dataset: String = TEST_JSON.writeValueAsString(datasetNode("content-review", 1, *examples.toTypedArray()))
        Files.writeString(file, dataset)
        return file
    }

    fun command(arguments: List<String>): Int = commandLine.run(arguments)

    fun run(arguments: List<String>): Int = commandLine.run(listOf("run") + arguments)

    fun flags(dataset: Path, vararg overrides: Pair<String, String>): List<String> {
        val chosen: Map<String, String> = completeFlags(dataset) + overrides.toMap()
        return chosen.flatMap { (flag: String, value: String) -> listOf(flag, value) }
    }

    fun completeFlags(dataset: Path): Map<String, String> = linkedMapOf(
        "--dataset" to dataset.toString(),
        "--prompt" to TEST_PROMPT_ID,
        "--model" to CANDIDATE,
        "--cap-requests" to "10",
        "--cap-tokens" to "5000",
        "--retries" to "1",
        "--max-completion-tokens" to "100",
        "--reasoning-effort" to "low",
        "--seed" to "7",
        "--temperature" to "0.0",
        "--top-p" to "1.0",
    )
}
