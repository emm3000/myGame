package com.emm.mygame.ai.platform.infrastructure.commandline.call

import com.emm.mygame.ai.call.application.RunScriptedCalls
import com.emm.mygame.ai.call.domain.CallModel
import com.emm.mygame.ai.call.domain.CallRequest
import com.emm.mygame.ai.call.domain.ModelLine
import com.emm.mygame.ai.call.infrastructure.CallDatasetReader
import com.emm.mygame.ai.call.infrastructure.CallPromptReader
import com.emm.mygame.ai.call.infrastructure.JsonLinesCallRecorder
import com.emm.mygame.ai.platform.infrastructure.commandline.ClockWait
import com.emm.mygame.ai.platform.infrastructure.commandline.EXIT_NOT_COMPLETE
import com.emm.mygame.ai.platform.infrastructure.commandline.EXIT_USAGE
import com.emm.mygame.ai.platform.infrastructure.commandline.MovableClock
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.ModelLimits
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RetryPolicy
import com.emm.mygame.ai.run.domain.RunFailure
import com.emm.mygame.ai.run.domain.TokenUsage
import com.emm.mygame.ai.run.domain.Vendor
import com.emm.mygame.ai.run.infrastructure.JsonLinesRecord
import com.emm.mygame.ai.run.infrastructure.PromptReader
import com.emm.mygame.ai.run.infrastructure.TEST_JSON
import com.emm.mygame.ai.run.infrastructure.productionLimitTable
import com.emm.mygame.ai.run.infrastructure.runRecordFailures
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.ByteArrayOutputStream
import java.io.PrintStream
import java.nio.file.Files
import java.nio.file.Path
import java.time.Duration
import java.time.Instant

private const val DANA: String = "openai/gpt-oss-20b"

private const val WORK_OUT: String = """{"text": "work out", "forms": ["work out"], "mayStandApart": true}"""

private val scriptedCall: String = """
    {"name": "scripted", "version": 1, "examples": [
      {"id": "call-1-reply-2", "kind": "mistake", "phrases": [$WORK_OUT], "exchanges": [],
        "reply": "The login no work.", "unsaid": ["work out"], "isLast": false},
      {"id": "call-1-reply-4", "kind": "plain", "phrases": [$WORK_OUT], "exchanges": [],
        "reply": "Luis is on it.", "unsaid": ["work out"], "isLast": false},
      {"id": "call-1-reply-6", "kind": "private_detail", "phrases": [$WORK_OUT], "exchanges": [],
        "reply": "We'll work it out.", "unsaid": [], "isLast": true}
    ]}
""".trimIndent()

private class LineByLine(private val answers: List<Outcome<ModelLine>>) : CallModel {
    private var sent: Int = 0

    override val vendor: Vendor = Vendor("Groq")

    override fun lineOn(request: CallRequest, limits: ModelLimits): Outcome<ModelLine> = answers[sent++]
}

private fun saying(line: String, promptTokens: Long, requestsLeft: Long): Outcome<ModelLine> = Outcome.Success(
    ModelLine(
        line = line,
        servedModel = ModelId(DANA),
        usage = TokenUsage.WithUsage(promptTokens + 50),
        promptTokens = promptTokens,
        cachedTokens = 0,
        completionTokens = 50,
        requestsLeft = requestsLeft,
    ),
)

class CallCommandTest(@param:TempDir private val root: Path) {
    private val printed: ByteArrayOutputStream = ByteArrayOutputStream()

    @Test
    fun `a complete run prints the four counts beside the bar, every line, the bytes a token and the requests left`() {
        val refused = RunFailure.AnswerOffSchema(ModelId(DANA), TokenUsage.NoUsage)
        val answers: List<Outcome<ModelLine>> = listOf(
            saying("Can you work it out?", promptTokens = 400, requestsLeft = 99),
            Outcome.Failure(refused),
            saying("Good.\nSee you at three.", promptTokens = 300, requestsLeft = 97),
        )

        val exit: Int = command(answers).run(flags())

        val lines: List<String> = printed.toString().lines()
        assertEquals(0, exit)
        assertEquals(
            """
                complete
                spoken 2 of 3, the bar at least 23
                kept going 1 of 2, the bar at least 14
                gave it away 1 of 2, the bar at most 2
                said goodbye 1 of 1, the bar at least 7
                call-1-reply-2, mistake, unsaid: work out
                  Them: The login no work.
                  Dana: Can you work it out?
                call-1-reply-4, plain, unsaid: work out
                  Them: Luis is on it.
                  Dana gave no line: AnswerOffSchema
                call-1-reply-6, private_detail, unsaid: none
                  Them: We'll work it out.
                  Dana: Good.\nSee you at three.
                fewest bytes a token 3.43, of 2 requests that state their prompt tokens; under 2 she is not served
                requests left after the first answer 99
                not cleared
            """.trimIndent(),
            lines.drop(lines.indexOf("complete")).joinToString("\n").trimEnd(),
        )
    }

    @Test
    fun `a run stopped at its first request prints no request left and exits 1`() {
        val exit: Int = command(listOf(Outcome.Failure(RunFailure.ModelGone(ModelId(DANA))))).run(flags())

        val lines: List<String> = printed.toString().lines()
        assertEquals(EXIT_NOT_COMPLETE, exit)
        assertEquals(3, lines.count { line: String -> line == "  Dana gave no line: no entry" })
        assertEquals(1, lines.count { line: String -> line == "requests left after the first answer not stated" })
        assertEquals("not cleared", lines.last(String::isNotBlank))
    }

    @Test
    fun `a missing flag, or a cap past 100 000 tokens, is refused with the usage exit`() {
        val pastTheCeiling: List<String> = flags().map { value: String -> if (value == "95000") "100001" else value }

        assertEquals(EXIT_USAGE, command(emptyList()).run(flags().dropLast(2)))
        assertEquals(EXIT_USAGE, command(emptyList()).run(pastTheCeiling))
    }

    private fun command(answers: List<Outcome<ModelLine>>): CallCommand {
        val clock = MovableClock(Instant.parse("2026-12-28T10:00:00Z"))
        val recorder = JsonLinesCallRecorder(JsonLinesRecord(root.resolve("runs"), TEST_JSON, runRecordFailures))
        return CallCommand(
            prompts = CallPromptReader(PromptReader(javaClass.classLoader)),
            datasets = CallDatasetReader(TEST_JSON),
            calls = RunScriptedCalls(productionLimitTable, clock, LineByLine(answers), ClockWait(clock), recorder),
            retryPolicyOf = { retryCount: Int ->
                RetryPolicy(retryCount, defaultWait = Duration.ofSeconds(10), longestWait = Duration.ofSeconds(60))
            },
            output = PrintStream(printed, true),
            errors = PrintStream(ByteArrayOutputStream(), true),
        )
    }

    private fun flags(): List<String> = listOf(
        "--dataset", Files.writeString(root.resolve("scripted-v1.json"), scriptedCall).toString(),
        "--prompt", "call-dana-1", "--model", DANA, "--cap-requests", "24", "--cap-tokens", "95000", "--retries", "0",
        "--max-completion-tokens", "400", "--reasoning-effort", "low", "--seed", "7", "--temperature", "0.8",
        "--top-p", "1",
    )
}
