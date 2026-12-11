package com.emm.mygame.ai.drafting.application

import com.emm.mygame.ai.contentreview.application.failed
import com.emm.mygame.ai.contentreview.application.okAnswer
import com.emm.mygame.ai.contentreview.domain.Verdict
import com.emm.mygame.ai.contentreview.domain.VerdictRequest
import com.emm.mygame.ai.contentreview.domain.answerOf
import com.emm.mygame.ai.drafting.domain.EarlierJudgeRecord
import com.emm.mygame.ai.drafting.domain.FrameKey
import com.emm.mygame.ai.drafting.domain.JudgeEntry
import com.emm.mygame.ai.drafting.domain.JudgeHeader
import com.emm.mygame.ai.drafting.domain.JudgedBefore
import com.emm.mygame.ai.drafting.domain.JudgingRecord
import com.emm.mygame.ai.drafting.domain.WordId
import com.emm.mygame.ai.run.domain.ANSWER_TIME
import com.emm.mygame.ai.run.domain.CLOCK_STEP_BACK
import com.emm.mygame.ai.run.domain.GPT_OSS_120B
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.PromptId
import com.emm.mygame.ai.run.domain.TokenUsage
import com.emm.mygame.ai.run.domain.RequestsAndTokens
import com.emm.mygame.ai.run.domain.RunEnd
import com.emm.mygame.ai.run.domain.RunFailure
import com.emm.mygame.ai.run.domain.TEN_O_CLOCK
import com.emm.mygame.ai.run.domain.ledgerOf
import com.emm.mygame.ai.run.domain.parametersOfFourThousandTokensARequest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.Duration

private const val TOKENS_TO_JUDGE_GIVE: Long = 3_994
private const val TOKENS_TO_JUDGE_TAKE: Long = 3_993

class JudgeGatedDraftsTest {
    private val give = draftOf("give", "Give it back.")
    private val take = draftOf("take", "Take a seat.")
    private val keep = draftOf("keep", "Keep the change.")

    private fun recordOf(outcome: Outcome<JudgingRecord>): JudgingRecord = (outcome as Outcome.Success).value

    private fun promptsSent(scene: JudgingScene): List<String> = scene.model.requests.map(VerdictRequest::prompt)

    @Test
    fun `a draft the gate failed sends nothing and is recorded with its failures`() {
        val scene = JudgingScene(listOf(okAnswer()))

        scene.execute(judgingRun(gateFailed(give, "frame rule at home-3: back"), passed(take)))

        assertEquals(listOf("Review: Take a seat."), promptsSent(scene))
        val expected = JudgeEntry.GateFailed(give, listOf("frame rule at home-3: back"))
        assertEquals(expected, scene.recorder.entries.first())
    }

    @Test
    fun `each row the gate passed is sent once through the judge, rendered by the prompt, and ok keeps its draft`() {
        val scene = JudgingScene(listOf(okAnswer(), answerOf(Verdict.GapFit)))

        val record: JudgingRecord = recordOf(scene.execute(judgingRun(passed(give), passed(take))))

        val parameters = parametersOfFourThousandTokensARequest()
        val expectedRequests: List<VerdictRequest> = listOf(
            VerdictRequest(GPT_OSS_120B, "Review: Give it back.", parameters),
            VerdictRequest(GPT_OSS_120B, "Review: Take a seat.", parameters),
        )
        assertEquals(expectedRequests, scene.model.requests)
        assertEquals(listOf(give), record.kept)
        assertEquals(listOf(RunEnd.Complete), scene.recorder.ends)
    }

    @Test
    fun `a cause or an answer off the schema drops the draft and the run goes on`() {
        val offSchema = failed(RunFailure.AnswerOffSchema(GPT_OSS_120B, TokenUsage.WithUsage(80)))
        val scene = JudgingScene(listOf(answerOf(Verdict.NotSpeech), offSchema, okAnswer()))

        val record: JudgingRecord = recordOf(scene.execute(judgingRun(passed(give), passed(take), passed(keep))))

        assertEquals(listOf(keep), record.kept)
        assertEquals(3, scene.model.requests.size)
        assertEquals(RunEnd.Complete, record.end)
    }

    @Test
    fun `a spent retry drops the draft, records it with the failure and stops the run`() {
        val unreachable = failed(RunFailure.ModelUnreachable(GPT_OSS_120B))
        val scene = JudgingScene(listOf(unreachable, unreachable))

        val record: JudgingRecord =
            recordOf(scene.execute(judgingRun(passed(give), passed(take), retryCount = 1)))

        val spent = RunFailure.RetriesSpent(1, RunFailure.ModelUnreachable(GPT_OSS_120B))
        assertEquals(listOf(JudgeEntry.Judged(give, Outcome.Failure(spent), ANSWER_TIME)), scene.recorder.entries)
        assertEquals(emptyList<Any>(), record.kept)
        assertEquals(listOf(RunEnd.Stopped(spent)), scene.recorder.ends)
        assertEquals(2, scene.model.requests.size)
    }

    @Test
    fun `any other failure drops the draft, records it with the failure and stops the run`() {
        val gone = RunFailure.ModelGone(GPT_OSS_120B)
        val scene = JudgingScene(listOf(failed(gone)))

        val record: JudgingRecord = recordOf(scene.execute(judgingRun(passed(give), passed(take))))

        assertEquals(listOf(JudgeEntry.Judged(give, Outcome.Failure(gone), ANSWER_TIME)), scene.recorder.entries)
        assertEquals(RunEnd.Stopped(gone), record.end)
        assertEquals(1, scene.model.requests.size)
    }

    @Test
    fun `the judge goes on past an answer off the schema and stops at the first failure that stops the run`() {
        val offSchema = RunFailure.AnswerOffSchema(GPT_OSS_120B, TokenUsage.WithUsage(80))
        val gone = RunFailure.ModelGone(GPT_OSS_120B)
        val scene = JudgingScene(listOf(failed(offSchema), failed(gone), okAnswer()))

        val record: JudgingRecord = recordOf(scene.execute(judgingRun(passed(give), passed(take), passed(keep))))

        val judged: List<JudgeEntry> = listOf(
            JudgeEntry.Judged(give, Outcome.Failure(offSchema), ANSWER_TIME),
            JudgeEntry.Judged(take, Outcome.Failure(gone), ANSWER_TIME),
        )
        assertEquals(judged, scene.recorder.entries)
        assertEquals(RunEnd.Stopped(gone), record.end)
        assertEquals(2, scene.model.requests.size)
    }

    @Test
    fun `two drafts with one word id and one frame are sent once and both carry its verdict`() {
        val giveLater = draftOf("give", "Give it back.", fromLessonId = "home-5")
        val scene = JudgingScene(listOf(okAnswer()))

        val record: JudgingRecord = recordOf(scene.execute(judgingRun(passed(give), passed(giveLater))))

        assertEquals(listOf("Review: Give it back."), promptsSent(scene))
        assertEquals(listOf(give, giveLater), record.kept)
        val most = RequestsAndTokens(requests = 1, tokens = TOKENS_TO_JUDGE_GIVE)
        assertEquals(most, scene.recorder.headers.single().judgeMost)
    }

    @Test
    fun `a row judged before is not sent, not in the plan, and named as skipped with that verdict`() {
        val judgedBefore = JudgedBefore(FrameKey(WordId("give"), "Give it back."), "gap_fit")
        val run: JudgingRun = judgingRun(passed(give), passed(take))
        val scene = JudgingScene(listOf(okAnswer()), earlierRecords = listOf(judgedBy(run, judgedBefore)))

        scene.execute(run)

        val header: JudgeHeader = scene.recorder.headers.single()
        assertEquals(listOf("Review: Take a seat."), promptsSent(scene))
        assertEquals(RequestsAndTokens(requests = 1, tokens = TOKENS_TO_JUDGE_TAKE), header.judgeMost)
        assertEquals(listOf(judgedBefore), header.skipped)
        assertEquals(listOf(take), scene.recorder.entries.map(JudgeEntry::draft))
    }

    @Test
    fun `a row two earlier records answered is skipped with the first record's answer`() {
        val first = JudgedBefore(FrameKey(WordId("give"), "Give it back."), "gap_fit")
        val second = JudgedBefore(FrameKey(WordId("give"), "Give it back."), "ok")
        val run: JudgingRun = judgingRun(passed(give), passed(take))
        val earlier: List<EarlierJudgeRecord> = listOf(judgedBy(run, first), judgedBy(run, second))
        val scene = JudgingScene(listOf(okAnswer()), earlierRecords = earlier)

        scene.execute(run)

        assertEquals(listOf(first), scene.recorder.headers.single().skipped)
    }

    @Test
    fun `the header holds the most, retries counted, and the cap, admitted before the first call`() {
        val scene = JudgingScene(listOf(okAnswer(), okAnswer()))

        scene.execute(judgingRun(passed(give), passed(take), retryCount = 1))

        val expected = JudgeHeader(
            judge = GPT_OSS_120B,
            prompt = PromptId("content-review-1"),
            start = TEN_O_CLOCK,
            parameters = parametersOfFourThousandTokensARequest(),
            judgeCap = RequestsAndTokens(requests = 30, tokens = 100_000),
            judgeMost = RequestsAndTokens(requests = 4, tokens = 2 * (TOKENS_TO_JUDGE_GIVE + TOKENS_TO_JUDGE_TAKE)),
            skipped = emptyList(),
        )
        assertEquals(listOf(expected), scene.recorder.headers)
        assertEquals(listOf("plan", "header", "call"), scene.journal.events.take(3))
    }

    @Test
    fun `a plan over the cap sends nothing and records nothing`() {
        val scene = JudgingScene()
        val oneRequest = ledgerOf(requests = 1, tokens = 100_000)

        val outcome = scene.execute(judgingRun(passed(give), passed(take), ledger = oneRequest))

        val most = RequestsAndTokens(requests = 2, tokens = TOKENS_TO_JUDGE_GIVE + TOKENS_TO_JUDGE_TAKE)
        assertEquals(Outcome.Failure(RunFailure.OverCap(GPT_OSS_120B, most, oneRequest.cap)), outcome)
        assertEquals(0, scene.model.requests.size)
        assertEquals(emptyList<JudgeHeader>(), scene.recorder.headers)
    }

    @Test
    fun `a run whose every draft the gate failed sends nothing and records each one`() {
        val scene = JudgingScene()

        val record: JudgingRecord = recordOf(scene.execute(judgingRun(gateFailed(give, "schema"))))

        assertEquals(0, scene.model.requests.size)
        assertEquals(listOf(JudgeEntry.GateFailed(give, listOf("schema"))), scene.recorder.entries)
        assertEquals(RequestsAndTokens(requests = 0, tokens = 0), scene.recorder.headers.single().judgeMost)
        assertEquals(RunEnd.Complete, record.end)
    }

    @Test
    fun `an answer's usage gives back the tokens it did not use`() {
        val scene = JudgingScene(listOf(okAnswer(usage = TokenUsage.WithUsage(900))))
        val run: JudgingRun = judgingRun(passed(give))

        scene.execute(run)

        assertEquals(RequestsAndTokens(requests = 29, tokens = 100_000 - 900), run.ledger.left())
    }

    @Test
    fun `a rate limit waits its retry-after and asks again within the retry count`() {
        val rateLimited = failed(RunFailure.RateLimited(GPT_OSS_120B, Duration.ofSeconds(17)))
        val scene = JudgingScene(listOf(rateLimited, okAnswer()))

        val record: JudgingRecord = recordOf(scene.execute(judgingRun(passed(give), retryCount = 1)))

        assertEquals(2, scene.model.requests.size)
        assertEquals(TEN_O_CLOCK.plus(ANSWER_TIME).plusSeconds(17), scene.wait.instants[1])
        assertEquals(listOf(give), record.kept)
    }

    @Test
    fun `a retry wait past the longest drops the draft, records it with the failure and stops the run`() {
        val rateLimited = failed(RunFailure.RateLimited(GPT_OSS_120B, Duration.ofMinutes(6)))
        val scene = JudgingScene(listOf(rateLimited, okAnswer()))

        val record: JudgingRecord =
            recordOf(scene.execute(judgingRun(passed(give), passed(take), retryCount = 1)))

        val pastLongest = RunFailure.RetryWaitPastLongest(GPT_OSS_120B, Duration.ofMinutes(6), Duration.ofMinutes(5))
        val expected = JudgeEntry.Judged(give, Outcome.Failure(pastLongest), ANSWER_TIME)
        assertEquals(listOf(expected), scene.recorder.entries)
        assertEquals(RunEnd.Stopped(pastLongest), record.end)
        assertEquals(1, scene.model.requests.size)
    }

    @Test
    fun `a clock that steps back between a request and its answer records a zero latency`() {
        val scene = JudgingScene(listOf(okAnswer()), answerTime = CLOCK_STEP_BACK)

        val record: JudgingRecord = recordOf(scene.execute(judgingRun(passed(give))))

        assertEquals(RunEnd.Complete, record.end)
        assertEquals(listOf(JudgeEntry.Judged(give, okAnswer(), Duration.ZERO)), scene.recorder.entries)
    }
}
