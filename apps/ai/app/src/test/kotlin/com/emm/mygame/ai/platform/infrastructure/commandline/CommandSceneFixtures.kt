package com.emm.mygame.ai.platform.infrastructure.commandline

import com.emm.mygame.ai.contentreview.domain.ModelVerdict
import com.emm.mygame.ai.contentreview.domain.Verdict
import com.emm.mygame.ai.contentreview.domain.VerdictModel
import com.emm.mygame.ai.contentreview.domain.VerdictRequest
import com.emm.mygame.ai.run.domain.BytesPerToken
import com.emm.mygame.ai.run.domain.Limit
import com.emm.mygame.ai.run.domain.LimitTable
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.ModelLimits
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.TokenUsage
import com.emm.mygame.ai.run.domain.Vendor
import com.emm.mygame.ai.run.domain.Wait
import com.emm.mygame.ai.run.domain.WindowLimits
import java.time.Instant
import java.time.InstantSource

const val CANDIDATE: String = "openai/gpt-oss-120b"
const val DRAFTER: String = "gemini-4-hydrogen"
const val TEST_PROMPT_ID: String = "frame-only"
const val TEST_PROMPT_TEMPLATE: String = "Review {{frame}}."

val FIXTURE_LIMITS: LimitTable = LimitTable(
    models = mapOf(
        ModelId(CANDIDATE) to ModelLimits(
            vendor = Vendor("Groq"),
            perMinute = WindowLimits(requests = Limit.Of(count = 30), tokens = Limit.Of(count = 8_000)),
            perDay = WindowLimits(requests = Limit.Of(count = 1_000), tokens = Limit.Of(count = 200_000)),
            bytesPerToken = BytesPerToken.Unmeasured,
        ),
        ModelId(DRAFTER) to ModelLimits(
            vendor = Vendor("Google"),
            perMinute = WindowLimits(requests = Limit.Of(count = 5), tokens = Limit.Of(count = 250_000)),
            perDay = WindowLimits(requests = Limit.Of(count = 20), tokens = Limit.None),
            bytesPerToken = BytesPerToken.Unmeasured,
        ),
    ),
)

class MovableClock(private var now: Instant) : InstantSource {
    override fun instant(): Instant = now

    fun moveTo(instant: Instant) {
        if (instant.isAfter(now)) now = instant
    }
}

class ClockWait(private val clock: MovableClock) : Wait {
    override fun until(instant: Instant) {
        clock.moveTo(instant)
    }
}

class ScriptedVerdictModel(
    private val answers: List<Outcome<ModelVerdict>>,
    private val printedSoFar: () -> String,
) : VerdictModel {
    override val vendor: Vendor = Vendor("Groq")
    val requests: MutableList<VerdictRequest> = mutableListOf()
    var printedBeforeFirstCall: String? = null
        private set

    override fun verdictOn(request: VerdictRequest, limits: ModelLimits): Outcome<ModelVerdict> {
        if (requests.isEmpty()) printedBeforeFirstCall = printedSoFar()
        requests += request
        return answers[requests.size - 1]
    }
}

fun answering(verdict: Verdict): Outcome<ModelVerdict> = Outcome.Success(
    ModelVerdict(
        verdict = verdict,
        servedModel = ModelId(CANDIDATE),
        fingerprint = "fp_test",
        usage = TokenUsage.WithUsage(tokens = 40),
    ),
)
