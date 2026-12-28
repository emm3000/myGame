package com.emm.mygame.feature.learning.call

import com.emm.mygame.core.model.learning.call.AnsweredCall
import com.emm.mygame.core.model.learning.call.CallAnswerResult
import com.emm.mygame.core.model.learning.call.CallId
import com.emm.mygame.core.model.learning.call.CallOfferResult
import com.emm.mygame.core.model.learning.call.CallPhrase
import com.emm.mygame.core.model.learning.call.CallRefusal
import com.emm.mygame.core.testing.FakeCallRepository
import com.emm.mygame.core.testing.MainDispatcherRule
import com.emm.mygame.core.testing.threeCallPhrases
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import kotlin.time.Instant

class CallViewModelTest {

    @get:Rule
    val mainDispatcherRule: MainDispatcherRule = MainDispatcherRule()

    private val calls: FakeCallRepository = FakeCallRepository()

    private val phrases: List<CallPhrase> = threeCallPhrases()

    private val offered: CallUiState = CallUiState.Offered(phrases, isAnswering = false)

    private val spentBudget: CallRefusal = CallRefusal.BudgetSpent(nextAt = Instant.parse("2026-12-28T09:00:00Z"))

    private val answered: AnsweredCall = AnsweredCall(CallId("call-1"), phrases.reversed(), firstLine = "Finally!")

    private fun TestScope.opened(offer: CallOfferResult = CallOfferResult.Offered(phrases)): CallViewModel {
        calls.answerOffer(offer)
        val viewModel = CallViewModel(calls)
        runCurrent()
        return viewModel
    }

    private fun TestScope.tap(viewModel: CallViewModel, intent: CallIntent) {
        viewModel.onIntent(intent)
        runCurrent()
    }

    private fun requests(): Pair<Int, Int> = calls.offerReadCount to calls.answerCount

    @Test
    fun `the page loads until the offer arrives`() = runTest {
        val viewModel = CallViewModel(calls)
        runCurrent()

        assertEquals(CallUiState.Loading to 1, viewModel.state.value to calls.offerReadCount)
    }

    @Test
    fun `opening the page draws the three phrases and sends the offer alone`() = runTest {
        val viewModel: CallViewModel = opened()

        assertEquals(offered to (1 to 0), viewModel.state.value to requests())
    }

    @Test
    fun `fewer than three phrases refuses the call`() = runTest {
        val viewModel: CallViewModel = opened(CallOfferResult.Refused(CallRefusal.TooFewPhrases))

        assertEquals(CallUiState.Refused(CallRefusal.TooFewPhrases), viewModel.state.value)
    }

    @Test
    fun `an offer that never arrives reads nothing again by itself`() = runTest {
        val viewModel: CallViewModel = opened(CallOfferResult.Unreachable)
        advanceUntilIdle()

        assertEquals(CallUiState.Unreachable to (1 to 0), viewModel.state.value to requests())
    }

    @Test
    fun `the retry reads the offer again`() = runTest {
        val viewModel: CallViewModel = opened(CallOfferResult.Unreachable)

        tap(viewModel, CallIntent.RetryTapped)
        val whileReading: CallUiState = viewModel.state.value
        calls.answerOffer(CallOfferResult.Offered(phrases))
        runCurrent()

        assertEquals(listOf(CallUiState.Loading, offered), listOf(whileReading, viewModel.state.value))
    }

    @Test
    fun `two taps on the retry read the offer once`() = runTest {
        val viewModel: CallViewModel = opened(CallOfferResult.Unreachable)

        tap(viewModel, CallIntent.RetryTapped)
        tap(viewModel, CallIntent.RetryTapped)

        assertEquals(2 to 0, requests())
    }

    @Test
    fun `Answer stores one call, however many taps`() = runTest {
        val viewModel: CallViewModel = opened()

        tap(viewModel, CallIntent.AnswerTapped)
        tap(viewModel, CallIntent.AnswerTapped)

        assertEquals(
            CallUiState.Offered(phrases, isAnswering = true) to (1 to 1),
            viewModel.state.value to requests(),
        )
    }

    @Test
    fun `an answered call holds its id, the phrases it asks for and its first line`() = runTest {
        val viewModel: CallViewModel = opened()
        calls.answerCall(CallAnswerResult.Answered(answered))

        tap(viewModel, CallIntent.AnswerTapped)

        assertEquals(CallUiState.Answered(answered), viewModel.state.value)
    }

    @Test
    fun `a budget spent since the page opened refuses the call at Answer`() = runTest {
        val viewModel: CallViewModel = opened()
        calls.answerCall(CallAnswerResult.Refused(spentBudget))

        tap(viewModel, CallIntent.AnswerTapped)

        assertEquals(CallUiState.Refused(spentBudget), viewModel.state.value)
    }

    @Test
    fun `an Answer with no network stores nothing more until it is tapped again`() = runTest {
        val viewModel: CallViewModel = opened()
        calls.answerCall(CallAnswerResult.Unreachable)
        tap(viewModel, CallIntent.AnswerTapped)
        val afterTheFailure: CallUiState = viewModel.state.value

        calls.answerOffer(CallOfferResult.Offered(phrases))
        tap(viewModel, CallIntent.RetryTapped)
        advanceUntilIdle()

        assertEquals(
            listOf(CallUiState.Unreachable, offered) to (2 to 1),
            listOf(afterTheFailure, viewModel.state.value) to requests(),
        )
    }
}
