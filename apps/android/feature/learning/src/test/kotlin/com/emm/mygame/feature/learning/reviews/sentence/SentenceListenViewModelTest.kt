package com.emm.mygame.feature.learning.reviews.sentence

import com.emm.mygame.core.model.learning.DueReview
import com.emm.mygame.core.model.learning.ReviewAnswerResult
import com.emm.mygame.core.model.learning.ReviewVerdict
import com.emm.mygame.core.model.learning.SentenceGrade
import com.emm.mygame.core.testing.FakeLearningRepository
import com.emm.mygame.core.testing.FakePhoneVoice
import com.emm.mygame.core.testing.MainDispatcherRule
import com.emm.mygame.feature.learning.reviews.ReviewIntent
import com.emm.mygame.feature.learning.reviews.ReviewUiState
import com.emm.mygame.feature.learning.reviews.ReviewViewModel
import com.emm.mygame.feature.learning.reviews.dueNow
import com.emm.mygame.feature.learning.reviews.firstReadAt
import com.emm.mygame.feature.learning.reviews.homeRecall
import com.emm.mygame.feature.learning.reviews.openReview
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SentenceListenViewModelTest {

    @get:Rule
    val mainDispatcher: MainDispatcherRule = MainDispatcherRule()

    private val learning: FakeLearningRepository = FakeLearningRepository()

    private val speakingVoice: FakePhoneVoice = FakePhoneVoice(canSpeak = true)

    private val waitingComparison: DueReview.Sentence = homeSentence.copy(comparison = homeComparison)

    private val close: ReviewVerdict = ReviewVerdict.Close(word = "home", gloss = "casa", dueAt = firstReadAt)

    private val missed: ReviewVerdict = ReviewVerdict.Wrong(word = "home", gloss = "casa", dueAt = firstReadAt)

    private val correct: ReviewVerdict =
        ReviewVerdict.Correct(word = "home", gloss = "casa", dueAt = firstReadAt, retainedLesson = null)

    private val sameSentence: ReviewVerdict = ReviewVerdict.Correct(
        word = "home",
        gloss = "casa",
        dueAt = firstReadAt,
        retainedLesson = null,
        frame = WHOLE_FRAME,
    )

    private val rightRecall: ReviewVerdict = ReviewVerdict.Correct(
        word = "home",
        gloss = "casa",
        dueAt = firstReadAt,
        retainedLesson = null,
        frame = RECALLED_FRAME,
    )

    private val missedRecall: ReviewVerdict =
        ReviewVerdict.Wrong(word = "home", gloss = "casa", dueAt = firstReadAt, frame = RECALLED_FRAME)

    @Test
    fun `Listen at a comparison says the frame alone, its spans joined as the api sent them`() = runTest {
        val viewModel: ReviewViewModel = reviewOf(waitingComparison)

        listen(viewModel)

        assertEquals(listOf(listOf(WHOLE_FRAME)), speakingVoice.said)
    }

    @Test
    fun `Listen says the frame at the comparison of a sentence just typed`() = runTest {
        val viewModel: ReviewViewModel = reviewOf(homeSentence)
        write(viewModel, TYPED_SENTENCE)
        check(viewModel, ReviewVerdict.Comparison(homeComparison))

        listen(viewModel)

        assertEquals(listOf(listOf(WHOLE_FRAME)), speakingVoice.said)
    }

    @Test
    fun `Listen is drawn sounding while the voice says the frame`() = runTest {
        val viewModel: ReviewViewModel = reviewOf(waitingComparison)

        startListening(viewModel)

        assertTrue("Listen is drawn quiet", listenOf(viewModel).isSounding)
    }

    @Test
    fun `a close sentence's verdict says the frame again`() = runTest {
        val viewModel: ReviewViewModel = reviewOf(waitingComparison)
        listen(viewModel)
        grade(viewModel, SentenceGrade.Close)
        rate(close)

        listen(viewModel)

        assertEquals(ReviewUiState.ReviewStep.Close, reviewingOf(viewModel).step)
        assertEquals(listOf(listOf(WHOLE_FRAME), listOf(WHOLE_FRAME)), speakingVoice.said)
    }

    @Test
    fun `a missed word's verdict says the frame again`() = runTest {
        val viewModel: ReviewViewModel = reviewOf(waitingComparison)
        listen(viewModel)
        grade(viewModel, SentenceGrade.Missed)
        rate(missed)

        listen(viewModel)

        assertEquals(ReviewUiState.ReviewStep.Wrong(correct = "home"), reviewingOf(viewModel).step)
        assertEquals(listOf(listOf(WHOLE_FRAME), listOf(WHOLE_FRAME)), speakingVoice.said)
    }

    @Test
    fun `the grade stops the voice`() = runTest {
        val viewModel: ReviewViewModel = reviewOf(waitingComparison)
        startListening(viewModel)

        grade(viewModel, SentenceGrade.Close)

        assertEquals(listOf(listOf(WHOLE_FRAME)), speakingVoice.said)
        assertFalse("the voice still speaks", speakingVoice.isSpeaking)
    }

    @Test
    fun `Listen is drawn quiet while a grade sent over the voice is checked`() = runTest {
        val viewModel: ReviewViewModel = reviewOf(waitingComparison)
        startListening(viewModel)
        assertTrue("Listen is drawn quiet before the grade", listenOf(viewModel).isSounding)

        grade(viewModel, SentenceGrade.Close)

        assertEquals(ReviewUiState.ReviewStep.Checking, reviewingOf(viewModel).step)
        assertFalse("Listen is drawn sounding", listenOf(viewModel).isSounding)
    }

    @Test
    fun `Listen is drawn quiet on the verdict of a grade sent over the voice`() = runTest {
        val viewModel: ReviewViewModel = reviewOf(waitingComparison)
        startListening(viewModel)
        assertTrue("Listen is drawn quiet before the grade", listenOf(viewModel).isSounding)

        grade(viewModel, SentenceGrade.Close)
        rate(close)

        assertEquals(ReviewUiState.ReviewStep.Close, reviewingOf(viewModel).step)
        assertFalse("Listen is drawn sounding", listenOf(viewModel).isSounding)
    }

    @Test
    fun `leaving a sounding comparison stops the voice`() = runTest {
        val viewModel: ReviewViewModel = reviewOf(waitingComparison)
        startListening(viewModel)

        viewModel.onIntent(ReviewIntent.ScreenHidden)

        assertEquals(listOf(listOf(WHOLE_FRAME)), speakingVoice.said)
        assertFalse("the voice still speaks", speakingVoice.isSpeaking)
    }

    @Test
    fun `Listen is drawn quiet on coming back to a comparison left sounding`() = runTest {
        val viewModel: ReviewViewModel = reviewOf(waitingComparison)
        startListening(viewModel)
        assertTrue("Listen is drawn quiet before leaving", listenOf(viewModel).isSounding)

        viewModel.onIntent(ReviewIntent.ScreenHidden)
        viewModel.onIntent(ReviewIntent.ScreenShown)
        runCurrent()

        assertFalse("Listen is drawn sounding", listenOf(viewModel).isSounding)
    }

    @Test
    fun `the next card stops the voice of a graded sentence`() = runTest {
        val viewModel: ReviewViewModel = reviewOf(waitingComparison)
        grade(viewModel, SentenceGrade.Close)
        rate(close, next = waitingComparison)
        startListening(viewModel)

        viewModel.onIntent(ReviewIntent.NextTapped)
        runCurrent()

        assertEquals(listOf(listOf(WHOLE_FRAME)), speakingVoice.said)
        assertFalse("Listen is drawn sounding", listenOf(viewModel).isSounding)
    }

    @Test
    fun `a phone that cannot speak blocks Listen at a comparison`() = runTest {
        val viewModel: ReviewViewModel = reviewOf(waitingComparison, voice = FakePhoneVoice(canSpeak = false))

        assertFalse("Listen is offered", listenOf(viewModel).canListen)
    }

    @Test
    fun `a voice that fails to start blocks Listen at a comparison`() = runTest {
        val viewModel: ReviewViewModel = reviewOf(waitingComparison)

        speakingVoice.hold(canSpeak = false)
        runCurrent()

        assertFalse("Listen is offered", listenOf(viewModel).canListen)
    }

    @Test
    fun `the grade answers on a phone that cannot speak`() = runTest {
        val viewModel: ReviewViewModel = reviewOf(waitingComparison, voice = FakePhoneVoice(canSpeak = false))

        grade(viewModel, SentenceGrade.Missed)
        rate(missed)

        assertEquals(
            listOf(FakeLearningRepository.GradeRequest(homeSentence.wordId, SentenceGrade.Missed)),
            learning.grades,
        )
        assertEquals(ReviewUiState.ReviewStep.Wrong(correct = "home"), reviewingOf(viewModel).step)
    }

    @Test
    fun `a sentence says nothing while it is read`() = runTest {
        val viewModel: ReviewViewModel = reviewOf(homeSentence)

        listen(viewModel)

        assertEquals(emptyList<List<String>>(), speakingVoice.said)
    }

    @Test
    fun `a sentence says nothing while it is typed`() = runTest {
        val viewModel: ReviewViewModel = reviewOf(homeSentence)
        write(viewModel, TYPED_SENTENCE)

        listen(viewModel)

        assertEquals(emptyList<List<String>>(), speakingVoice.said)
    }

    @Test
    fun `a sentence says nothing while it waits for its comparison`() = runTest {
        val viewModel: ReviewViewModel = reviewOf(homeSentence)
        write(viewModel, TYPED_SENTENCE)
        viewModel.onIntent(ReviewIntent.CheckTapped)
        runCurrent()

        listen(viewModel)

        assertEquals(ReviewUiState.ReviewStep.Checking, reviewingOf(viewModel).step)
        assertEquals(emptyList<List<String>>(), speakingVoice.said)
    }

    @Test
    fun `a same sentence's verdict says its frame alone`() = runTest {
        val viewModel: ReviewViewModel = reviewOf(homeSentence)
        write(viewModel, SAME_SENTENCE)
        check(viewModel, sameSentence)

        listen(viewModel)

        assertTrue("the sentence is not rated", reviewingOf(viewModel).isRated)
        assertEquals(listOf(listOf(WHOLE_FRAME)), speakingVoice.said)
    }

    @Test
    fun `a same sentence says nothing until its verdict is drawn`() = runTest {
        val viewModel: ReviewViewModel = reviewOf(homeSentence)
        write(viewModel, SAME_SENTENCE)
        viewModel.onIntent(ReviewIntent.CheckTapped)
        learning.answerReview(ReviewAnswerResult.Answered(sameSentence))
        runCurrent()

        listen(viewModel)

        assertEquals(ReviewUiState.ReviewStep.Checking, reviewingOf(viewModel).step)
        assertEquals(emptyList<List<String>>(), speakingVoice.said)
    }

    @Test
    fun `a same sentence's verdict with no frame says nothing`() = runTest {
        val viewModel: ReviewViewModel = reviewOf(homeSentence)
        write(viewModel, SAME_SENTENCE)
        check(viewModel, correct)

        listen(viewModel)

        assertEquals(ReviewUiState.ReviewStep.Correct(retainedLesson = null), reviewingOf(viewModel).step)
        assertEquals(emptyList<List<String>>(), speakingVoice.said)
    }

    @Test
    fun `the next card stops the voice of a same sentence`() = runTest {
        val viewModel: ReviewViewModel = reviewOf(homeSentence)
        write(viewModel, SAME_SENTENCE)
        check(viewModel, sameSentence)
        startListening(viewModel)
        assertTrue("the voice is silent before the next card", speakingVoice.isSpeaking)

        viewModel.onIntent(ReviewIntent.NextTapped)
        runCurrent()

        assertEquals(homeRecall.wordId, reviewingOf(viewModel).card.wordId)
        assertFalse("the voice still speaks", speakingVoice.isSpeaking)
    }

    @Test
    fun `a phone that cannot speak blocks Listen at a same sentence's verdict`() = runTest {
        val viewModel: ReviewViewModel = reviewOf(homeSentence, voice = FakePhoneVoice(canSpeak = false))
        write(viewModel, SAME_SENTENCE)
        check(viewModel, sameSentence)

        assertEquals(WHOLE_FRAME, reviewingOf(viewModel).verdictFrame)
        assertFalse("Listen is offered", listenOf(viewModel).canListen)
    }

    @Test
    fun `a right recall's verdict says its whole frame alone`() = runTest {
        val viewModel: ReviewViewModel = recalled("home", rightRecall)

        listen(viewModel)

        assertTrue("the recall is not rated", reviewingOf(viewModel).isRated)
        assertEquals(listOf(listOf(RECALLED_FRAME)), speakingVoice.said)
    }

    @Test
    fun `a missed recall's verdict says its whole frame alone`() = runTest {
        val viewModel: ReviewViewModel = recalled("house", missedRecall)

        listen(viewModel)

        assertTrue("the recall is not rated", reviewingOf(viewModel).isRated)
        assertEquals(listOf(listOf(RECALLED_FRAME)), speakingVoice.said)
    }

    @Test
    fun `a recall's verdict says nothing by itself`() = runTest {
        val viewModel: ReviewViewModel = recalled("home", rightRecall)

        assertEquals(RECALLED_FRAME, reviewingOf(viewModel).verdictFrame)
        assertEquals(emptyList<List<String>>(), speakingVoice.said)
    }

    @Test
    fun `a recall's verdict with no frame says nothing`() = runTest {
        val viewModel: ReviewViewModel = recalled("home", correct)

        listen(viewModel)

        assertTrue("the recall is not rated", reviewingOf(viewModel).isRated)
        assertEquals(emptyList<List<String>>(), speakingVoice.said)
    }

    @Test
    fun `a recall says nothing while it waits for its answer`() = runTest {
        val viewModel: ReviewViewModel = reviewOf(homeRecall)
        viewModel.onIntent(ReviewIntent.AnswerChanged("home"))

        listen(viewModel)

        assertEquals(emptyList<List<String>>(), speakingVoice.said)
    }

    @Test
    fun `a recall that slips once says nothing`() = runTest {
        val viewModel: ReviewViewModel = reviewOf(homeRecall)
        viewModel.onIntent(ReviewIntent.AnswerChanged("hoem"))
        viewModel.onIntent(ReviewIntent.CheckTapped)
        learning.answerReview(ReviewAnswerResult.Answered(ReviewVerdict.NearMiss))
        runCurrent()

        listen(viewModel)

        assertEquals(ReviewUiState.ReviewStep.NearMiss, reviewingOf(viewModel).step)
        assertEquals(emptyList<List<String>>(), speakingVoice.said)
    }

    @Test
    fun `Listen is drawn sounding while the voice says a recall's frame`() = runTest {
        val viewModel: ReviewViewModel = recalled("home", rightRecall)

        startListening(viewModel)

        assertTrue("Listen is drawn quiet", recallListenOf(viewModel).isSounding)
    }

    @Test
    fun `a voice that fails to start blocks Listen at a recall's verdict`() = runTest {
        val viewModel: ReviewViewModel = recalled("home", rightRecall)

        speakingVoice.hold(canSpeak = false)
        runCurrent()

        assertFalse("Listen is offered", recallListenOf(viewModel).canListen)
    }

    @Test
    fun `the next card stops the voice of a recall`() = runTest {
        val viewModel: ReviewViewModel = recalled("home", rightRecall, next = homeSentence)
        startListening(viewModel)
        assertTrue("the voice is silent before the next card", speakingVoice.isSpeaking)

        viewModel.onIntent(ReviewIntent.NextTapped)
        runCurrent()

        assertTrue("the next card is not dealt", reviewingOf(viewModel).card is ReviewUiState.ReviewCard.Sentence)
        assertFalse("the voice still speaks", speakingVoice.isSpeaking)
    }

    private fun TestScope.recalled(
        typed: String,
        verdict: ReviewVerdict,
        next: DueReview = homeRecall,
    ): ReviewViewModel {
        val viewModel: ReviewViewModel = reviewOf(homeRecall)
        viewModel.onIntent(ReviewIntent.AnswerChanged(typed))
        viewModel.onIntent(ReviewIntent.CheckTapped)
        rate(verdict, next)
        return viewModel
    }

    private fun TestScope.reviewOf(due: DueReview, voice: FakePhoneVoice = speakingVoice): ReviewViewModel {
        val viewModel: ReviewViewModel = openReview(learning, voice = voice)
        learning.answerRead(dueNow(due))
        runCurrent()
        return viewModel
    }

    private fun write(viewModel: ReviewViewModel, sentence: String) {
        viewModel.onIntent(ReviewIntent.WriteTapped)
        viewModel.onIntent(ReviewIntent.AnswerChanged(sentence))
    }

    private fun TestScope.check(viewModel: ReviewViewModel, verdict: ReviewVerdict) {
        viewModel.onIntent(ReviewIntent.CheckTapped)
        rate(verdict)
    }

    private fun TestScope.grade(viewModel: ReviewViewModel, grade: SentenceGrade) {
        viewModel.onIntent(ReviewIntent.GradeTapped(grade))
        runCurrent()
    }

    private fun TestScope.rate(verdict: ReviewVerdict, next: DueReview = homeRecall) {
        learning.answerReview(ReviewAnswerResult.Answered(verdict))
        if (verdict !is ReviewVerdict.Comparison) learning.answerRead(dueNow(next))
        runCurrent()
    }

    private fun TestScope.listen(viewModel: ReviewViewModel) {
        viewModel.onIntent(ReviewIntent.ListenTapped)
        runCurrent()
    }

    private fun TestScope.startListening(viewModel: ReviewViewModel) {
        listen(viewModel)
        speakingVoice.startSounding()
        runCurrent()
    }

    private fun listenOf(viewModel: ReviewViewModel): ReviewUiState.ListenState =
        (reviewingOf(viewModel).card as ReviewUiState.ReviewCard.Sentence).listen

    private fun recallListenOf(viewModel: ReviewViewModel): ReviewUiState.ListenState =
        (reviewingOf(viewModel).card as ReviewUiState.ReviewCard.Recall).listen

    private fun reviewingOf(viewModel: ReviewViewModel): ReviewUiState.Reviewing =
        viewModel.state.value as ReviewUiState.Reviewing

    private companion object {
        const val WHOLE_FRAME: String = "When do you go home?"

        const val RECALLED_FRAME: String = "She goes home at six."

        const val SAME_SENTENCE: String = "when do you go home"
    }
}
