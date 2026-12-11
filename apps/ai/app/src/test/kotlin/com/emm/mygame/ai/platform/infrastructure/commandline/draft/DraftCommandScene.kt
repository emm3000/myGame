package com.emm.mygame.ai.platform.infrastructure.commandline.draft

import com.emm.mygame.ai.drafting.application.DraftLaterFrames
import com.emm.mygame.ai.drafting.domain.DraftModel
import com.emm.mygame.ai.drafting.domain.DraftRecorder
import com.emm.mygame.ai.drafting.domain.DraftRequest
import com.emm.mygame.ai.drafting.domain.ModelDrafts
import com.emm.mygame.ai.drafting.infrastructure.BriefReader
import com.emm.mygame.ai.drafting.infrastructure.DraftPromptReader
import com.emm.mygame.ai.drafting.infrastructure.DraftRecording
import com.emm.mygame.ai.drafting.infrastructure.DraftedBriefsReader
import com.emm.mygame.ai.drafting.infrastructure.DraftsFile
import com.emm.mygame.ai.drafting.infrastructure.briefJson
import com.emm.mygame.ai.platform.infrastructure.commandline.ClockWait
import com.emm.mygame.ai.platform.infrastructure.commandline.CommandLine
import com.emm.mygame.ai.platform.infrastructure.commandline.DRAFTER
import com.emm.mygame.ai.platform.infrastructure.commandline.FIXTURE_LIMITS
import com.emm.mygame.ai.platform.infrastructure.commandline.MovableClock
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.TokenUsage
import com.emm.mygame.ai.run.domain.RetryPolicy
import com.emm.mygame.ai.run.domain.Vendor
import com.emm.mygame.ai.run.infrastructure.PromptReader
import com.emm.mygame.ai.run.infrastructure.TEST_JSON
import java.io.ByteArrayOutputStream
import java.io.PrintStream
import java.net.URLClassLoader
import java.nio.file.Files
import java.nio.file.Path
import java.time.Duration
import java.time.Instant

class ScriptedDraftModel(
    private val answers: List<Outcome<ModelDrafts>>,
    private val clock: MovableClock,
    private val onRequest: (Int) -> Unit,
    private val printedSoFar: () -> String,
) : DraftModel {
    override val vendor: Vendor = Vendor("Google")
    val requests: MutableList<DraftRequest> = mutableListOf()
    var printedBeforeFirstCall: String? = null
        private set

    override fun draftsOn(request: DraftRequest): Outcome<ModelDrafts> {
        if (requests.isEmpty()) printedBeforeFirstCall = printedSoFar()
        requests += request
        onRequest(requests.size)
        clock.moveTo(clock.instant().plusSeconds(3))
        return answers[requests.size - 1]
    }
}

fun drafting(vararg sentences: String): Outcome<ModelDrafts> =
    Outcome.Success(ModelDrafts(sentences.toList(), ModelId(DRAFTER), TokenUsage.WithUsage(tokens = 400)))

class DraftCommandScene(
    root: Path,
    answers: List<Outcome<ModelDrafts>> = emptyList(),
    onRequest: (Int) -> Unit = {},
) {
    private val printedOut: ByteArrayOutputStream = ByteArrayOutputStream()
    private val printedErrors: ByteArrayOutputStream = ByteArrayOutputStream()
    private val clock: MovableClock = MovableClock(Instant.parse("2026-12-04T09:00:00Z"))
    private val prompts: Path = Files.createDirectories(root.resolve("classpath/prompts"))

    val model: ScriptedDraftModel = ScriptedDraftModel(answers, clock, onRequest) { output }
    val checkout: Path = Files.createDirectories(root.resolve("checkout"))
    val runs: Path = checkout.resolve("apps/ai/runs")
    val briefs: Path = root.resolve("briefs.json")

    val output: String
        get() = printedOut.toString(Charsets.UTF_8)

    val errors: String
        get() = printedErrors.toString(Charsets.UTF_8)

    private val commandLine: CommandLine

    init {
        Files.createDirectories(checkout.resolve(".git"))
        Files.writeString(prompts.resolve("draft-test.txt"), "Draft for {{lemma}}.")
        Files.writeString(briefs, "[${briefJson("give", "home-3")}, ${briefJson("take", "home-4")}]")
        val wait = ClockWait(clock)
        val json = TEST_JSON
        val classpath = URLClassLoader(arrayOf(prompts.parent.toUri().toURL()), null)
        commandLine = CommandLine(
            errors = PrintStream(printedErrors, true, Charsets.UTF_8),
            commands = mapOf(
                "draft" to DraftCommand(
                    sources = DraftSources(
                        prompts = DraftPromptReader(PromptReader(classpath)),
                        briefs = BriefReader(json),
                    ),
                    runs = runs,
                    draftingWith = { recordTo: Path, recorder: DraftRecorder ->
                        val earlierRecords = DraftedBriefsReader(recordTo, json)
                        DraftLaterFrames(FIXTURE_LIMITS, clock, model, wait, recorder, earlierRecords)
                    },
                    recording = DraftRecording(json, DraftsFile(json)),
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

    fun draft(vararg overrides: Pair<String, String>): Int = draftWith(completeFlags() + overrides.toMap())

    fun draftWith(flags: Map<String, String>): Int =
        commandLine.run(listOf("draft") + flags.flatMap { (flag: String, value: String) -> listOf(flag, value) })

    fun completeFlags(): Map<String, String> = linkedMapOf(
        "--briefs" to briefs.toString(),
        "--prompt" to "draft-test",
        "--model" to DRAFTER,
        "--cap-requests" to "10",
        "--cap-tokens" to "300000",
        "--retries" to "0",
        "--max-output-tokens" to "10000",
        "--thinking-level" to "medium",
        "--seed" to "7",
        "--temperature" to "1.0",
        "--top-p" to "0.95",
        "--drafts-to" to runs.resolve("drafts.json").toString(),
    )
}
