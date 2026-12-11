package com.emm.mygame.ai.drafting.application

import com.emm.mygame.ai.drafting.domain.Brief
import com.emm.mygame.ai.drafting.domain.BriefKey
import com.emm.mygame.ai.drafting.domain.DraftEntry
import com.emm.mygame.ai.drafting.domain.DraftHeader
import com.emm.mygame.ai.drafting.domain.DraftRequest
import com.emm.mygame.ai.drafting.domain.DraftingFailure
import com.emm.mygame.ai.drafting.domain.ModelDrafts
import com.emm.mygame.ai.drafting.domain.briefFor
import com.emm.mygame.ai.drafting.domain.draftsAnswer
import com.emm.mygame.ai.run.domain.CLOCK_STEP_BACK
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.PromptId
import com.emm.mygame.ai.run.domain.RequestEnd
import com.emm.mygame.ai.run.domain.RequestsAndTokens
import com.emm.mygame.ai.run.domain.RunEnd
import com.emm.mygame.ai.run.domain.RunFailure
import com.emm.mygame.ai.run.domain.SpendLedger
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.Duration

class DraftLaterFramesTest {
    private val give: Brief = briefFor("give")
    private val take: Brief = briefFor("take")

    @Test
    fun `each brief is sent once, rendered through the prompt, and recorded with the drafts its answer gave`() {
        val giveAnswer: Outcome<ModelDrafts> =
            draftsAnswer(HYDROGEN, "Give me a minute.", "Give it here.", "I'll give it back.")
        val takeAnswer: Outcome<ModelDrafts> =
            draftsAnswer(HYDROGEN, "Take a seat.", "Take your time.", "I'll take it.")
        val scene = DraftingScene(listOf(giveAnswer, takeAnswer))

        val outcome: Outcome<RunEnd> = scene.execute(draftingRun(listOf(give, take)))

        val expectedRequests: List<DraftRequest> = listOf(
            DraftRequest(HYDROGEN, "Draft for give.", draftParameters()),
            DraftRequest(HYDROGEN, "Draft for take.", draftParameters()),
        )
        val expectedEntries: List<DraftEntry> = listOf(
            DraftEntry(give.key, giveAnswer, DRAFT_ANSWER_TIME),
            DraftEntry(take.key, takeAnswer, DRAFT_ANSWER_TIME),
        )
        assertEquals(Outcome.Success(RunEnd.Complete), outcome)
        assertEquals(expectedRequests, scene.model.requests)
        assertEquals(expectedEntries, scene.recorder.entries)
        assertEquals(listOf(RunEnd.Complete), scene.recorder.ends)
    }

    @Test
    fun `the header names the prompt, the parameters, the cap and the most before the first call`() {
        val scene = DraftingScene(listOf(draftsAnswer(HYDROGEN, "Give me a minute.", "Give it here.", "Give up.")))
        val cap = RequestsAndTokens(requests = 10, tokens = 300_000)

        scene.execute(draftingRun(listOf(give), ledger = SpendLedger(cap), retryCount = 1))

        val expected = DraftHeader(
            candidate = HYDROGEN,
            prompt = PromptId("draft-test"),
            start = DRAFTING_START,
            parameters = draftParameters(),
            candidateCap = cap,
            candidateMost = RequestsAndTokens(requests = 2, tokens = 2 * TOKENS_A_DRAFT_REQUEST),
            skipped = emptyList(),
        )
        assertEquals(listOf(expected), scene.recorder.headers)
    }

    @Test
    fun `a brief already drafted is not sent, not in the plan, and named as skipped`() {
        val run: DraftingRun = draftingRun(listOf(give, take))
        val answers: List<Outcome<ModelDrafts>> =
            listOf(draftsAnswer(HYDROGEN, "Take a seat.", "Take your time.", "I'll take it."))
        val scene = DraftingScene(answers, earlierRecords = listOf(draftedBy(run, give.key)))

        scene.execute(run)

        val header: DraftHeader = scene.recorder.headers.single()
        assertEquals(listOf("Draft for take."), scene.model.requests.map(DraftRequest::prompt))
        assertEquals(RequestsAndTokens(requests = 1, tokens = TOKENS_A_DRAFT_REQUEST), header.candidateMost)
        assertEquals(listOf(give.key), header.skipped)
        assertEquals(listOf(take.key), scene.recorder.entries.map(DraftEntry::brief))
    }

    @Test
    fun `a run whose every brief is drafted answers no brief left, sending and recording nothing`() {
        val run: DraftingRun = draftingRun(listOf(give))
        val scene = DraftingScene(earlierRecords = listOf(draftedBy(run, give.key)))

        val outcome: Outcome<RunEnd> = scene.execute(run)

        assertEquals(Outcome.Failure(DraftingFailure.NoBriefLeft(listOf(BriefKey("give", "home-3")))), outcome)
        assertEquals(emptyList<DraftRequest>(), scene.model.requests)
        assertEquals(emptyList<DraftHeader>(), scene.recorder.headers)
    }

    @Test
    fun `a plan over the cap sends nothing and records nothing`() {
        val scene = DraftingScene()
        val oneRequest = SpendLedger(RequestsAndTokens(requests = 1, tokens = 300_000))

        val outcome: Outcome<RunEnd> = scene.execute(draftingRun(listOf(give, take), ledger = oneRequest))

        val most = RequestsAndTokens(requests = 2, tokens = 2 * TOKENS_A_DRAFT_REQUEST)
        assertEquals(Outcome.Failure(RunFailure.OverCap(HYDROGEN, most, oneRequest.cap)), outcome)
        assertEquals(emptyList<DraftRequest>(), scene.model.requests)
        assertEquals(emptyList<DraftHeader>(), scene.recorder.headers)
    }

    @Test
    fun `an answer off the schema is recorded as the brief's answer and the run goes on`() {
        val offSchema: Outcome.Failure = Outcome.Failure(RunFailure.AnswerOffSchema(HYDROGEN, RequestEnd.WithUsage(80)))
        val takeAnswer: Outcome<ModelDrafts> =
            draftsAnswer(HYDROGEN, "Take a seat.", "Take your time.", "I'll take it.")
        val scene = DraftingScene(listOf(offSchema, takeAnswer))

        val outcome: Outcome<RunEnd> = scene.execute(draftingRun(listOf(give, take)))

        assertEquals(Outcome.Success(RunEnd.Complete), outcome)
        assertEquals(listOf(offSchema, takeAnswer), scene.recorder.entries.map(DraftEntry::answer))
    }

    @Test
    fun `a rate limit waits its retry-after and asks again within the retry count`() {
        val rateLimited: Outcome.Failure = Outcome.Failure(RunFailure.RateLimited(HYDROGEN, Duration.ofSeconds(17)))
        val giveAnswer: Outcome<ModelDrafts> = draftsAnswer(HYDROGEN, "Give me a minute.", "Give it here.", "Give up.")
        val scene = DraftingScene(listOf(rateLimited, giveAnswer))

        val outcome: Outcome<RunEnd> = scene.execute(draftingRun(listOf(give), retryCount = 1))

        assertEquals(Outcome.Success(RunEnd.Complete), outcome)
        assertEquals(2, scene.model.requests.size)
        assertEquals(DRAFTING_START.plus(DRAFT_ANSWER_TIME).plusSeconds(17), scene.wait.instants[1])
        assertEquals(listOf(giveAnswer), scene.recorder.entries.map(DraftEntry::answer))
    }

    @Test
    fun `an unreachable model past the retry count stops the run, naming the last failure`() {
        val unreachable: Outcome.Failure = Outcome.Failure(RunFailure.ModelUnreachable(HYDROGEN))
        val scene = DraftingScene(listOf(unreachable, unreachable))

        val outcome: Outcome<RunEnd> = scene.execute(draftingRun(listOf(give, take), retryCount = 1))

        val stopped = RunEnd.Stopped(RunFailure.RetriesSpent(1, RunFailure.ModelUnreachable(HYDROGEN)))
        assertEquals(Outcome.Success(stopped), outcome)
        assertEquals(2, scene.model.requests.size)
        assertEquals(listOf(stopped), scene.recorder.ends)
    }

    @Test
    fun `a response naming another model stops the run, recorded as its end`() {
        val servedOther = RunFailure.ServedOtherModel(HYDROGEN, ModelId("gemini-4-helium"))
        val scene = DraftingScene(listOf(Outcome.Failure(servedOther)))

        val outcome: Outcome<RunEnd> = scene.execute(draftingRun(listOf(give, take)))

        assertEquals(Outcome.Success(RunEnd.Stopped(servedOther)), outcome)
        assertEquals(1, scene.model.requests.size)
        assertEquals(emptyList<DraftEntry>(), scene.recorder.entries)
    }

    @Test
    fun `each answer's usage settles its reservation, giving back the tokens it did not use`() {
        val ledger = SpendLedger(RequestsAndTokens(requests = 10, tokens = 300_000))
        val scene = DraftingScene(listOf(draftsAnswer(HYDROGEN, "Give me a minute.", "Give it here.", "Give up.")))

        scene.execute(draftingRun(listOf(give), ledger = ledger))

        assertEquals(RequestsAndTokens(requests = 9, tokens = 300_000 - 300), ledger.left())
    }

    @Test
    fun `a clock that steps back between a request and its answer records a zero latency`() {
        val giveAnswer: Outcome<ModelDrafts> = draftsAnswer(HYDROGEN, "Give me a minute.", "Give it here.", "Give up.")
        val scene = DraftingScene(listOf(giveAnswer), answerTime = CLOCK_STEP_BACK)

        val outcome: Outcome<RunEnd> = scene.execute(draftingRun(listOf(give)))

        assertEquals(Outcome.Success(RunEnd.Complete), outcome)
        assertEquals(listOf(DraftEntry(give.key, giveAnswer, Duration.ZERO)), scene.recorder.entries)
    }
}
