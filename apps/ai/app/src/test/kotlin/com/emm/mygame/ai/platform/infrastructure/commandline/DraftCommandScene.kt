package com.emm.mygame.ai.platform.infrastructure.commandline

import com.emm.mygame.ai.contentreview.infrastructure.PromptReader
import com.emm.mygame.ai.contentreview.infrastructure.TEST_JSON
import com.emm.mygame.ai.drafting.application.DraftLaterFrames
import com.emm.mygame.ai.drafting.domain.DraftModel
import com.emm.mygame.ai.drafting.domain.DraftRequest
import com.emm.mygame.ai.drafting.domain.ModelDrafts
import com.emm.mygame.ai.drafting.infrastructure.BriefReader
import com.emm.mygame.ai.drafting.infrastructure.DraftPromptReader
import com.emm.mygame.ai.drafting.infrastructure.DraftedBriefsReader
import com.emm.mygame.ai.drafting.infrastructure.DraftsFile
import com.emm.mygame.ai.drafting.infrastructure.JsonLinesDraftRecorder
import com.emm.mygame.ai.drafting.infrastructure.briefJson
import com.emm.mygame.ai.run.domain.BytesPerToken
import com.emm.mygame.ai.run.domain.Limit
import com.emm.mygame.ai.run.domain.LimitTable
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.ModelLimits
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RequestEnd
import com.emm.mygame.ai.run.domain.Vendor
import com.emm.mygame.ai.run.domain.WindowLimits
import java.io.ByteArrayOutputStream
import java.io.PrintStream
import java.net.URLClassLoader
import java.nio.file.Files
import java.nio.file.Path
import java.time.Duration
import java.time.Instant
import java.time.LocalDate

const val DRAFTER: String = "gemini-4-hydrogen"

val DRAFTING_LIMITS: LimitTable = LimitTable(
    models = mapOf(
        ModelId(DRAFTER) to ModelLimits(
            vendor = Vendor("Google"),
            readOn = LocalDate.parse("2026-12-03"),
            perMinute = WindowLimits(requests = Limit.Of(count = 5), tokens = Limit.Of(count = 250_000)),
            perDay = WindowLimits(requests = Limit.Of(count = 20), tokens = Limit.None),
            bytesPerToken = BytesPerToken.Unmeasured,
        ),
    ),
)

class ScriptedDraftModel(
    private val answers: List<Outcome<ModelDrafts>>,
    private val clock: MovableClock,
    private val printedSoFar: () -> String,
) : DraftModel {
    val requests: MutableList<DraftRequest> = mutableListOf()
    var printedBeforeFirstCall: String? = null
        private set

    override fun draftsOn(request: DraftRequest): Outcome<ModelDrafts> {
        if (requests.isEmpty()) printedBeforeFirstCall = printedSoFar()
        requests += request
        clock.moveTo(clock.instant().plusSeconds(3))
        return answers[requests.size - 1]
    }
}

fun drafting(vararg sentences: String): Outcome<ModelDrafts> =
    Outcome.Success(ModelDrafts(sentences.toList(), ModelId(DRAFTER), RequestEnd.WithUsage(tokens = 400)))

class DraftCommandScene(root: Path, answers: List<Outcome<ModelDrafts>> = emptyList()) {
    private val printedOut: ByteArrayOutputStream = ByteArrayOutputStream()
    private val printedErrors: ByteArrayOutputStream = ByteArrayOutputStream()
    private val clock: MovableClock = MovableClock(Instant.parse("2026-12-04T09:00:00Z"))
    private val prompts: Path = Files.createDirectories(root.resolve("classpath/prompts"))

    val model: ScriptedDraftModel = ScriptedDraftModel(answers, clock) { output }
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
                        drafted = DraftedBriefsReader(json),
                    ),
                    recorderTo = { directory: Path -> JsonLinesDraftRecorder(directory, json) },
                    draftingRecordedBy = { recorder ->
                        DraftLaterFrames(DRAFTING_LIMITS, clock, model, wait, recorder)
                    },
                    draftsFile = DraftsFile(json),
                    waits = RunWaits(defaultRateLimitWait = Duration.ofSeconds(1), longestWait = Duration.ofSeconds(5)),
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
        "--record-to" to runs.toString(),
        "--drafts-to" to runs.resolve("drafts.json").toString(),
    )
}
