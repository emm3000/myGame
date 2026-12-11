package com.emm.mygame.ai.sentencefeedback.application

import com.emm.mygame.ai.run.domain.LimitTable
import com.emm.mygame.ai.run.domain.ModelLimits
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RequestsAndTokens
import com.emm.mygame.ai.run.domain.RunPlan
import com.emm.mygame.ai.run.domain.SpendLedger
import com.emm.mygame.ai.run.domain.usageOf
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackCandidate
import com.emm.mygame.ai.sentencefeedback.domain.ModelFeedback
import com.emm.mygame.ai.sentencefeedback.domain.SentenceFeedbackFailure
import com.emm.mygame.ai.sentencefeedback.domain.SentenceFeedbackFailure.SentenceRefused
import com.emm.mygame.ai.sentencefeedback.domain.ServedAnswer
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

const val MOST_SENTENCE_CHARACTERS: Int = 200
const val MOST_REQUEST_TOKENS: Long = 1_500

private val longestOneByteSentence: String = "x".repeat(MOST_SENTENCE_CHARACTERS)

class ServeSentenceFeedback private constructor(
    val candidate: FeedbackCandidate,
    val cap: RequestsAndTokens,
    val oneByteLongestRequestTokens: Long,
    private val modelLimits: ModelLimits,
    private val ledger: SpendLedger,
    private val answering: AnswerSentence,
) {
    private val spending: ReentrantLock = ReentrantLock()

    fun execute(sentence: String): Outcome<ServedAnswer> {
        val reservation: SpendLedger.Reservation = when (val reserved = reservationFor(sentence)) {
            is Outcome.Failure -> return reserved
            is Outcome.Success -> reserved.value
        }
        val answer: Outcome<ModelFeedback> = answering.execute(candidate, sentence, modelLimits)
        val settled: Outcome<Unit> = spending.withLock { reservation.settle(usageOf(answer)) }
        if (settled is Outcome.Failure) return settled
        return when (answer) {
            is Outcome.Failure -> answer
            is Outcome.Success -> servedOf(answer.value)
        }
    }

    private fun reservationFor(sentence: String): Outcome<SpendLedger.Reservation> {
        val mostTokens: Long = when (val read: Outcome<Long> = mostTokensOf(sentence)) {
            is Outcome.Failure -> return read
            is Outcome.Success -> read.value
        }
        return spending.withLock { ledger.reserve(mostTokens) }
    }

    private fun mostTokensOf(sentence: String): Outcome<Long> {
        if (sentence.isBlank()) return Outcome.Failure(SentenceRefused.Blank)
        val characters: Int = sentence.codePointCount(0, sentence.length)
        val overMost = SentenceRefused.OverMostCharacters(characters = characters, most = MOST_SENTENCE_CHARACTERS)
        if (characters > MOST_SENTENCE_CHARACTERS) return Outcome.Failure(overMost)
        return Outcome.Success(modelLimits.worstCaseOf(candidate.callOn(sentence)).tokens)
    }

    private fun servedOf(answer: ModelFeedback): Outcome<ServedAnswer> {
        val promptTokens: Long = answer.promptTokens ?: return Outcome.Failure(SentenceFeedbackFailure.UsageUnstated)
        val cachedTokens: Long = answer.cachedTokens ?: return Outcome.Failure(SentenceFeedbackFailure.UsageUnstated)
        val completionTokens: Long =
            answer.completionTokens ?: return Outcome.Failure(SentenceFeedbackFailure.UsageUnstated)
        return Outcome.Success(
            ServedAnswer(
                feedback = answer.feedback,
                model = candidate.model,
                prompt = candidate.prompt.id,
                servedModel = answer.servedModel,
                promptTokens = promptTokens,
                cachedTokens = cachedTokens,
                completionTokens = completionTokens,
            ),
        )
    }

    companion object {
        fun admitted(
            candidate: FeedbackCandidate,
            cap: RequestsAndTokens,
            limits: LimitTable,
            answering: AnswerSentence,
        ): Outcome<ServeSentenceFeedback> {
            val plan = RunPlan(
                candidateCalls = listOf(candidate.callOn(longestOneByteSentence)),
                retryCount = 0,
                candidateCap = cap,
            )
            val admitted: RunPlan.Admitted = when (val admission = plan.admit(limits, answering.vendor)) {
                is Outcome.Failure -> return admission
                is Outcome.Success -> admission.value
            }
            val mostTokens: Long = admitted.most.tokens
            if (mostTokens > MOST_REQUEST_TOKENS) {
                return Outcome.Failure(SentenceFeedbackFailure.LongestRequestPastMost(mostTokens, MOST_REQUEST_TOKENS))
            }
            val serve = ServeSentenceFeedback(
                candidate = candidate,
                cap = cap,
                oneByteLongestRequestTokens = mostTokens,
                modelLimits = admitted.modelLimits,
                ledger = SpendLedger(cap),
                answering = answering,
            )
            return Outcome.Success(serve)
        }
    }
}
