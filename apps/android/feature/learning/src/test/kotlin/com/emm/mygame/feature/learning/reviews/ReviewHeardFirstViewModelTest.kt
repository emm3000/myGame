package com.emm.mygame.feature.learning.reviews

import com.emm.mygame.core.model.learning.DueReview
import com.emm.mygame.core.model.learning.FrameSpan
import com.emm.mygame.core.model.learning.ReviewAnswerResult
import com.emm.mygame.core.model.learning.ReviewVerdict
import com.emm.mygame.core.model.learning.WordSupport
import com.emm.mygame.core.model.placement.ChoiceId
import com.emm.mygame.core.testing.FakeLearningRepository
import com.emm.mygame.core.testing.FakePhoneVoice
import com.emm.mygame.core.testing.MainDispatcherRule
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import kotlin.time.Duration.Companion.minutes

class ReviewHeardFirstViewModelTest {

    @get:Rule
    val mainDispatcher: MainDispatcherRule = MainDispatcherRule()

    private val learning: FakeLearningRepository = FakeLearningRepository()

    private val speakingVoice: FakePhoneVoice = FakePhoneVoice(canSpeak = true)

    private val spannedSchool: DueReview.Recognition = schoolRecognition.copy(
        frame = listOf(
            FrameSpan(text = "The ", support = null),
            FrameSpan(text = "kids", support = kidsSupport),
            FrameSpan(text = " walk to school.", support = null),
        ),
    )

    private val rightSchool: ReviewVerdict = ReviewVerdict.Correct(
        word = "school",
        gloss = "escuela",
        dueAt = firstReadAt + 10.minutes,
        retainedLesson = null,
    )

    @Test
    fun `a phone that can speak keeps a recognition's word and frame out of sight`() = runTest {
        val viewModel: ReviewViewModel = reviewOf(spannedSchool)

        assertTrue("the word and the frame are in sight", reviewingOf(viewModel).isHeardFirst)
    }

    @Test
    fun `a choice is sent with the word and the frame still out of sight`() = runTest {
        val viewModel: ReviewViewModel = reviewOf(spannedSchool)

        answerSchool(viewModel)

        assertEquals(listOf(FakeLearningRepository.AnswerRequest(spannedSchool.wordId, "4e5f6a7b")), learning.answers)
        assertTrue("the word and the frame are in sight", reviewingOf(viewModel).isHeardFirst)
    }

    @Test
    fun `Listen says the word, then its frame's spans joined as the api sent them`() = runTest {
        val viewModel: ReviewViewModel = reviewOf(spannedSchool)

        viewModel.onIntent(ReviewIntent.ListenTapped)
        runCurrent()

        assertEquals(listOf(listOf("school", "The kids walk to school.")), speakingVoice.said)
    }

    @Test
    fun `Listen is drawn sounding while the voice sounds`() = runTest {
        val viewModel: ReviewViewModel = reviewOf(spannedSchool)

        startListening(viewModel)

        assertTrue("Listen is drawn quiet", listenOf(viewModel).isSounding)
    }

    @Test
    fun `a second tap on Listen stops the voice`() = runTest {
        val viewModel: ReviewViewModel = reviewOf(spannedSchool)
        startListening(viewModel)

        viewModel.onIntent(ReviewIntent.ListenTapped)
        runCurrent()

        assertFalse("the voice still speaks", speakingVoice.isSpeaking)
    }

    @Test
    fun `Listen says the word and its frame again once the voice ends`() = runTest {
        val viewModel: ReviewViewModel = reviewOf(spannedSchool)
        startListening(viewModel)
        speakingVoice.finish()

        viewModel.onIntent(ReviewIntent.ListenTapped)
        runCurrent()

        assertEquals(2, speakingVoice.said.size)
    }

    @Test
    fun `Show puts the word and the frame in sight`() = runTest {
        val viewModel: ReviewViewModel = reviewOf(spannedSchool)

        viewModel.onIntent(ReviewIntent.ShowTapped)

        assertFalse("the word and the frame are out of sight", reviewingOf(viewModel).isHeardFirst)
    }

    @Test
    fun `the rated verdict puts the word and the frame in sight`() = runTest {
        val viewModel: ReviewViewModel = reviewOf(spannedSchool)

        answerSchool(viewModel)
        rateSchool()

        assertTrue("the answer is not rated", reviewingOf(viewModel).isRated)
        assertFalse("the word and the frame are out of sight", reviewingOf(viewModel).isHeardFirst)
    }

    @Test
    fun `sending the answer stops the voice`() = runTest {
        val viewModel: ReviewViewModel = reviewOf(spannedSchool)
        startListening(viewModel)

        answerSchool(viewModel)

        assertFalse("the voice still speaks", speakingVoice.isSpeaking)
    }

    @Test
    fun `leaving the screen stops the voice`() = runTest {
        val viewModel: ReviewViewModel = reviewOf(spannedSchool)
        startListening(viewModel)

        viewModel.onIntent(ReviewIntent.ScreenHidden)

        assertFalse("the voice still speaks", speakingVoice.isSpeaking)
    }

    @Test
    fun `the next card stops the voice`() = runTest {
        val viewModel: ReviewViewModel = reviewOf(spannedSchool)
        answerSchool(viewModel)
        rateSchool()
        startListening(viewModel)

        viewModel.onIntent(ReviewIntent.NextTapped)

        assertFalse("the voice still speaks", speakingVoice.isSpeaking)
    }

    @Test
    fun `reading the reviews again stops the voice`() = runTest {
        val viewModel: ReviewViewModel = reviewOf(spannedSchool)
        answerSchool(viewModel)
        learning.answerReview(ReviewAnswerResult.Unreachable)
        runCurrent()
        startListening(viewModel)

        viewModel.onIntent(ReviewIntent.CheckTapped)

        assertFalse("the voice still speaks", speakingVoice.isSpeaking)
    }

    @Test
    fun `a phone that cannot speak shows the word and the frame at once`() = runTest {
        val viewModel: ReviewViewModel = reviewOf(spannedSchool, voice = FakePhoneVoice(canSpeak = false))

        assertFalse("the word and the frame are out of sight", reviewingOf(viewModel).isHeardFirst)
        assertFalse("Listen is offered", listenOf(viewModel).canListen)
    }

    @Test
    fun `a voice that fails to start shows the word and the frame`() = runTest {
        val viewModel: ReviewViewModel = reviewOf(spannedSchool)

        speakingVoice.hold(canSpeak = false)
        runCurrent()

        assertFalse("the word and the frame are out of sight", reviewingOf(viewModel).isHeardFirst)
        assertFalse("Listen is offered", listenOf(viewModel).canListen)
    }

    @Test
    fun `a voice that starts late keeps the shown word and frame in sight`() = runTest {
        val lateVoice: FakePhoneVoice = FakePhoneVoice(canSpeak = false)
        val viewModel: ReviewViewModel = reviewOf(spannedSchool, voice = lateVoice)

        lateVoice.hold(canSpeak = true)
        runCurrent()

        assertFalse("the word and the frame are out of sight", reviewingOf(viewModel).isHeardFirst)
        assertTrue("Listen is blocked", listenOf(viewModel).canListen)
    }

    @Test
    fun `a recall says nothing`() = runTest {
        val viewModel: ReviewViewModel = reviewOf(homeRecall)

        viewModel.onIntent(ReviewIntent.ListenTapped)
        runCurrent()

        assertEquals(emptyList<List<String>>(), speakingVoice.said)
    }

    private fun TestScope.reviewOf(due: DueReview, voice: FakePhoneVoice = speakingVoice): ReviewViewModel {
        val viewModel: ReviewViewModel = openReview(learning, voice = voice)
        learning.answerRead(dueNow(due))
        runCurrent()
        return viewModel
    }

    private fun TestScope.answerSchool(viewModel: ReviewViewModel) {
        viewModel.onIntent(ReviewIntent.ChoiceChosen(ChoiceId("4e5f6a7b")))
        viewModel.onIntent(ReviewIntent.CheckTapped)
        runCurrent()
    }

    private fun TestScope.rateSchool() {
        learning.answerReview(ReviewAnswerResult.Answered(rightSchool))
        learning.answerRead(dueNow(spannedSchool))
        runCurrent()
    }

    private fun TestScope.startListening(viewModel: ReviewViewModel) {
        viewModel.onIntent(ReviewIntent.ListenTapped)
        speakingVoice.startSounding()
        runCurrent()
    }

    private fun listenOf(viewModel: ReviewViewModel): ReviewUiState.ListenState =
        (reviewingOf(viewModel).card as ReviewUiState.ReviewCard.Recognition).listen

    private fun reviewingOf(viewModel: ReviewViewModel): ReviewUiState.Reviewing =
        viewModel.state.value as ReviewUiState.Reviewing

    private companion object {
        val kidsSupport: WordSupport = WordSupport(
            shown = WordSupport.Shown.Beside,
            text = "niños",
            language = WordSupport.Language.Spanish,
        )
    }
}
