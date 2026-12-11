package com.emm.mygame.ai.platform.infrastructure.commandline.judge

import com.emm.mygame.ai.contentreview.domain.ModelVerdict
import com.emm.mygame.ai.contentreview.infrastructure.ReviewPromptReader
import com.emm.mygame.ai.drafting.application.JudgeGatedDrafts
import com.emm.mygame.ai.drafting.domain.JudgeRecorder
import com.emm.mygame.ai.drafting.infrastructure.DraftsFile
import com.emm.mygame.ai.drafting.infrastructure.GatedDraftReader
import com.emm.mygame.ai.drafting.infrastructure.JudgeRecording
import com.emm.mygame.ai.drafting.infrastructure.JudgedRowsReader
import com.emm.mygame.ai.drafting.infrastructure.gateFailedJson
import com.emm.mygame.ai.drafting.infrastructure.gatePassedJson
import com.emm.mygame.ai.drafting.infrastructure.gatedDraftsJson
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
import com.emm.mygame.ai.run.infrastructure.PromptReader
import com.emm.mygame.ai.run.infrastructure.TEST_JSON
import java.io.ByteArrayOutputStream
import java.io.PrintStream
import java.net.URLClassLoader
import java.nio.file.Files
import java.nio.file.Path
import java.time.Duration
import java.time.Instant

class JudgeCommandScene(root: Path, answers: List<Outcome<ModelVerdict>> = emptyList()) {
    private val printedOut: ByteArrayOutputStream = ByteArrayOutputStream()
    private val printedErrors: ByteArrayOutputStream = ByteArrayOutputStream()
    private val clock: MovableClock = MovableClock(Instant.parse("2026-12-05T09:00:00Z"))
    private val prompts: Path = Files.createDirectories(root.resolve("classpath/prompts"))

    val model: ScriptedVerdictModel = ScriptedVerdictModel(answers) { output }
    val checkout: Path = Files.createDirectories(root.resolve("checkout"))
    val runs: Path = checkout.resolve("apps/ai/runs")
    val rows: Path = root.resolve("gated-drafts.json")

    val output: String
        get() = printedOut.toString(Charsets.UTF_8)

    val errors: String
        get() = printedErrors.toString(Charsets.UTF_8)

    private val commandLine: CommandLine

    init {
        Files.createDirectories(checkout.resolve(".git"))
        Files.writeString(prompts.resolve("$TEST_PROMPT_ID.txt"), TEST_PROMPT_TEMPLATE)
        Files.writeString(
            rows,
            gatedDraftsJson(
                gatePassedJson("give", "home-3", "Give it back."),
                gateFailedJson("keep", "home-3", "Keep the change.", "frame rule at home-3: change"),
                gatePassedJson("take", "home-4", "Take a seat."),
            ),
        )
        val wait = ClockWait(clock)
        val json = TEST_JSON
        commandLine = CommandLine(
            errors = PrintStream(printedErrors, true, Charsets.UTF_8),
            commands = mapOf(
                "judge" to JudgeCommand(
                    sources = JudgeSources(
                        prompts = ReviewPromptReader(
                            PromptReader(URLClassLoader(arrayOf(prompts.parent.toUri().toURL()), null)),
                        ),
                        gatedDrafts = GatedDraftReader(json),
                    ),
                    judgingWith = { recordTo: Path, recorder: JudgeRecorder ->
                        JudgeGatedDrafts(FIXTURE_LIMITS, clock, model, wait, recorder, JudgedRowsReader(recordTo, json))
                    },
                    recording = JudgeRecording(json, DraftsFile(json)),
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

    fun judge(vararg overrides: Pair<String, String>): Int = judgeWith(completeFlags() + overrides.toMap())

    fun judgeWith(flags: Map<String, String>): Int {
        clock.moveTo(clock.instant().plusSeconds(60))
        return commandLine.run(listOf("judge") + flags.flatMap { (flag: String, value: String) -> listOf(flag, value) })
    }

    fun completeFlags(): Map<String, String> = linkedMapOf(
        "--rows" to rows.toString(),
        "--prompt" to TEST_PROMPT_ID,
        "--model" to CANDIDATE,
        "--cap-requests" to "30",
        "--cap-tokens" to "100000",
        "--retries" to "0",
        "--max-completion-tokens" to "100",
        "--reasoning-effort" to "low",
        "--seed" to "7",
        "--temperature" to "0.0",
        "--top-p" to "1.0",
        "--record-to" to runs.toString(),
        "--kept-to" to runs.resolve("kept.json").toString(),
    )
}
