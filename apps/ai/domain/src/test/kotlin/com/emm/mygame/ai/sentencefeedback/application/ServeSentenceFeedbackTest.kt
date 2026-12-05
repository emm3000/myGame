package com.emm.mygame.ai.sentencefeedback.application

import com.emm.mygame.ai.contentreview.domain.PromptId
import com.emm.mygame.ai.run.domain.GPT_OSS_120B
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RequestEnd
import com.emm.mygame.ai.run.domain.RequestsAndTokens
import com.emm.mygame.ai.run.domain.RunFailure
import com.emm.mygame.ai.run.domain.groqLimitTable
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackCandidate
import com.emm.mygame.ai.sentencefeedback.domain.ModelFeedback
import com.emm.mygame.ai.sentencefeedback.domain.SentenceFeedback
import com.emm.mygame.ai.sentencefeedback.domain.SentenceFeedbackFailure
import com.emm.mygame.ai.sentencefeedback.domain.ServedAnswer
import com.emm.mygame.ai.sentencefeedback.domain.answered
import com.emm.mygame.ai.sentencefeedback.domain.feedbackCandidate
import com.emm.mygame.ai.sentencefeedback.domain.lowEffortParameters
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

private val servedCap = RequestsAndTokens(requests = 30, tokens = 45_000)

private fun candidateWithOutputCap(maxCompletionTokens: Int): FeedbackCandidate =
    feedbackCandidate().copy(parameters = lowEffortParameters.copy(maxCompletionTokens = maxCompletionTokens))

private fun admitted(
    model: ScriptedFeedbackModel,
    candidate: FeedbackCandidate = feedbackCandidate(),
    cap: RequestsAndTokens = servedCap,
): ServeSentenceFeedback {
    val admission: Outcome<ServeSentenceFeedback> =
        ServeSentenceFeedback.admitted(candidate, cap, groqLimitTable(), AnswerSentence(model))
    return (admission as Outcome.Success).value
}

private fun usage(prompt: Long?, cached: Long?, completion: Long?): Outcome<ModelFeedback> = Outcome.Success(
    ModelFeedback(
        feedback = SentenceFeedback.Natural,
        servedModel = GPT_OSS_120B,
        usage = RequestEnd.WithUsage(300),
        promptTokens = prompt,
        cachedTokens = cached,
        completionTokens = completion,
    ),
)

private fun servedFeedbackOf(served: Outcome<ServedAnswer>): Outcome<SentenceFeedback> = when (served) {
    is Outcome.Failure -> served
    is Outcome.Success -> Outcome.Success(served.value.feedback)
}

class ServeSentenceFeedbackTest {
    @Test
    fun `refuses to start when a request with 200 one-byte characters passes 1 500 tokens`() {
        val candidate: FeedbackCandidate = candidateWithOutputCap(maxCompletionTokens = 1_270)

        val admission: Outcome<ServeSentenceFeedback> = ServeSentenceFeedback.admitted(
            candidate,
            servedCap,
            groqLimitTable(),
            AnswerSentence(ScriptedFeedbackModel(emptyList())),
        )

        assertEquals(
            Outcome.Failure(SentenceFeedbackFailure.LongestRequestPastMost(most = 1_501, bound = 1_500)),
            admission,
        )
    }

    @Test
    fun `starts when the prompt with 200 one-byte characters and the output cap make 1 500 tokens`() {
        val candidate: FeedbackCandidate = candidateWithOutputCap(maxCompletionTokens = 1_269)

        val admission: Outcome<ServeSentenceFeedback> = ServeSentenceFeedback.admitted(
            candidate,
            servedCap,
            groqLimitTable(),
            AnswerSentence(ScriptedFeedbackModel(emptyList())),
        )

        assertEquals(candidate, (admission as Outcome.Success).value.candidate)
    }

    @Test
    fun `answers the sentence with the candidate's ids and the answer's three token counts`() {
        val model = ScriptedFeedbackModel(listOf(answered(SentenceFeedback.Corrected("I like coffee."))))

        val served: Outcome<ServedAnswer> = admitted(model).execute("I likes coffee.")

        val expected = ServedAnswer(
            feedback = SentenceFeedback.Corrected("I like coffee."),
            model = GPT_OSS_120B,
            prompt = PromptId("sentence-feedback-1"),
            servedModel = GPT_OSS_120B,
            promptTokens = 250,
            cachedTokens = 0,
            completionTokens = 50,
        )
        assertEquals(Outcome.Success(expected), served)
        assertEquals(listOf("Check the sentence.\nSentence:\nI likes coffee.\n"), model.prompts)
    }

    @Test
    fun `refuses a blank sentence before it is sent`() {
        val model = ScriptedFeedbackModel(emptyList())

        val served: Outcome<ServedAnswer> = admitted(model).execute(" \n ")

        assertEquals(Outcome.Failure(SentenceFeedbackFailure.SentenceRefused.Blank), served)
        assertEquals(emptyList<String>(), model.prompts)
    }

    @Test
    fun `refuses a sentence over 200 characters before it is sent`() {
        val model = ScriptedFeedbackModel(emptyList())

        val served: Outcome<ServedAnswer> = admitted(model).execute("a".repeat(201))

        assertEquals(
            Outcome.Failure(SentenceFeedbackFailure.SentenceRefused.OverMostCharacters(characters = 201, most = 200)),
            served,
        )
        assertEquals(emptyList<String>(), model.prompts)
    }

    @Test
    fun `counts a sentence's characters as code points, as the api does`() {
        val model = ScriptedFeedbackModel(listOf(answered(SentenceFeedback.Natural)))
        val sentence: String = "a" + "😀".repeat(100)

        val served: Outcome<ServedAnswer> = admitted(model).execute(sentence)

        assertEquals(Outcome.Success(SentenceFeedback.Natural), servedFeedbackOf(served))
        assertEquals(1, model.prompts.size)
    }

    @Test
    fun `refuses 201 code points of characters outside the basic plane as over 200`() {
        val model = ScriptedFeedbackModel(emptyList())

        val served: Outcome<ServedAnswer> = admitted(model).execute("😀".repeat(201))

        assertEquals(
            Outcome.Failure(SentenceFeedbackFailure.SentenceRefused.OverMostCharacters(characters = 201, most = 200)),
            served,
        )
    }

    @Test
    fun `sends a sentence of multi-byte characters whose request passes 1 500 tokens, reserved at its bytes`() {
        val model = ScriptedFeedbackModel(listOf(answered(SentenceFeedback.Natural)))
        val serve: ServeSentenceFeedback = admitted(
            model,
            candidateWithOutputCap(maxCompletionTokens = 1_269),
            cap = RequestsAndTokens(requests = 30, tokens = 1_700),
        )

        val served: Outcome<ServedAnswer> = serve.execute("é".repeat(200))

        assertEquals(Outcome.Success(SentenceFeedback.Natural), servedFeedbackOf(served))
        assertEquals(1, model.prompts.size)
    }

    @Test
    fun `refuses a request past the cap's requests before it is sent`() {
        val model = ScriptedFeedbackModel(listOf(answered(SentenceFeedback.Natural)))
        val serve: ServeSentenceFeedback =
            admitted(model, cap = RequestsAndTokens(requests = 1, tokens = 45_000))
        serve.execute("I like coffee.")

        val served: Outcome<ServedAnswer> = serve.execute("I like tea.")

        assertEquals(RunFailure.CapReached::class, (served as Outcome.Failure).failure::class)
        assertEquals(1, model.prompts.size)
    }

    @Test
    fun `refuses a request past the cap's tokens before it is sent`() {
        val model = ScriptedFeedbackModel(listOf(answered(SentenceFeedback.Natural)))
        val serve: ServeSentenceFeedback =
            admitted(model, cap = RequestsAndTokens(requests = 30, tokens = 1_000))
        serve.execute("I like coffee.")

        val served: Outcome<ServedAnswer> = serve.execute("a".repeat(200))

        assertEquals(
            Outcome.Failure(
                RunFailure.CapReached(
                    most = RequestsAndTokens(requests = 1, tokens = 743),
                    left = RequestsAndTokens(requests = 29, tokens = 700),
                ),
            ),
            served,
        )
        assertEquals(1, model.prompts.size)
    }

    @Test
    fun `gives back to the cap the tokens a request did not use`() {
        val model = ScriptedFeedbackModel(List(2) { answered(SentenceFeedback.Natural) })
        val serve: ServeSentenceFeedback =
            admitted(model, cap = RequestsAndTokens(requests = 30, tokens = 1_000))
        serve.execute("I like coffee.")

        val served: Outcome<ServedAnswer> = serve.execute("I like tea.")

        assertEquals(SentenceFeedback.Natural, (served as Outcome.Success).value.feedback)
    }

    @Test
    fun `a failure of the model leaves as it came, never retried`() {
        val unreachable: Outcome.Failure = Outcome.Failure(RunFailure.ModelUnreachable(GPT_OSS_120B))
        val model = ScriptedFeedbackModel(listOf(unreachable))

        val served: Outcome<ServedAnswer> = admitted(model).execute("I like coffee.")

        assertEquals(unreachable, served)
        assertEquals(1, model.prompts.size)
    }

    @Test
    fun `an answer that states no count of its tokens fails as usage unstated`() {
        val answers: List<Outcome<ModelFeedback>> =
            listOf(usage(null, 0, 50), usage(250, null, 50), usage(250, 0, null))
        val model = ScriptedFeedbackModel(answers)
        val serve: ServeSentenceFeedback = admitted(model)

        val served: List<Outcome<ServedAnswer>> = List(3) { serve.execute("I like coffee.") }

        assertEquals(List(3) { Outcome.Failure(SentenceFeedbackFailure.UsageUnstated) }, served)
    }
}
