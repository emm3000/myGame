package com.emm.mygame.feature.lessons.words.aloud

import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.testing.FakeLearnerRepository
import com.emm.mygame.core.testing.FakePhoneRecorder
import com.emm.mygame.core.testing.FakePhoneVoice
import com.emm.mygame.core.testing.FakeSentenceFeedbackRepository
import com.emm.mygame.core.testing.MainDispatcherRule
import com.emm.mygame.feature.lessons.learnerLessonOf
import com.emm.mygame.feature.lessons.learnerOf
import com.emm.mygame.feature.lessons.words.LessonWordsIntent
import com.emm.mygame.feature.lessons.words.LessonWordsUiState
import com.emm.mygame.feature.lessons.words.LessonWordsViewModel
import com.emm.mygame.feature.lessons.words.homeWord
import com.emm.mygame.feature.lessons.words.lessonWordsReadingFrom
import com.emm.mygame.feature.lessons.words.waterWord
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class OutLoudViewModelTest {

    @get:Rule
    val mainDispatcherRule: MainDispatcherRule = MainDispatcherRule()

    private val learner: FakeLearnerRepository = FakeLearnerRepository()

    private val feedback: FakeSentenceFeedbackRepository = FakeSentenceFeedbackRepository()

    private val voice: FakePhoneVoice = FakePhoneVoice(canSpeak = true)

    private val recorder: FakePhoneRecorder = FakePhoneRecorder(isAllowed = true)

    private val read: LearnerSnapshot =
        learnerOf(lessons = listOf(learnerLessonOf(readings = listOf(homeWord, waterWord))))

    private fun TestScope.atTheLastWord(): LessonWordsViewModel {
        val viewModel: LessonWordsViewModel =
            lessonWordsReadingFrom(learner, read, feedback = feedback, voice = voice, recorder = recorder)
        tap(viewModel, LessonWordsIntent.NextWordTapped)
        return viewModel
    }

    private fun TestScope.outLoudAfter(vararg intents: LessonWordsIntent): LessonWordsViewModel {
        val viewModel: LessonWordsViewModel = atTheLastWord()
        tap(viewModel, LessonWordsIntent.OutLoudTapped, *intents)
        return viewModel
    }

    private fun TestScope.tap(viewModel: LessonWordsViewModel, vararg intents: LessonWordsIntent) {
        intents.forEach(viewModel::onIntent)
        runCurrent()
    }

    private fun outLoud(viewModel: LessonWordsViewModel): LessonWordsUiState.OutLoud? =
        viewModel.state.value as? LessonWordsUiState.OutLoud

    private fun requests(): Map<String, Int> = mapOf(
        "learner reads" to learner.readCount,
        "lesson starts" to learner.lessonStarts.size,
        "sentence checks" to feedback.checks.size,
    )

    @Test
    fun `the last word leads to Out loud`() = runTest {
        val viewModel: LessonWordsViewModel = atTheLastWord()

        tap(viewModel, LessonWordsIntent.OutLoudTapped)

        assertEquals(homeWord, outLoud(viewModel)?.word)
    }

    @Test
    fun `saying the sentence shows it`() = runTest {
        val viewModel: LessonWordsViewModel = outLoudAfter(LessonWordsIntent.SaidTapped)

        assertEquals(true, outLoud(viewModel)?.isSentenceShown)
    }

    @Test
    fun `the next sentence waits to be said`() = runTest {
        val viewModel: LessonWordsViewModel =
            outLoudAfter(LessonWordsIntent.SaidTapped, LessonWordsIntent.NextWordTapped)

        assertEquals(waterWord to false, outLoud(viewModel)?.let { it.word to it.isSentenceShown })
    }

    @Test
    fun `Listen says nothing while the sentence still lacks its word`() = runTest {
        outLoudAfter(LessonWordsIntent.ListenTapped)

        assertEquals(emptyList<List<String>>(), voice.said)
    }

    @Test
    fun `Listen says the whole sentence and no word before it`() = runTest {
        outLoudAfter(LessonWordsIntent.SaidTapped, LessonWordsIntent.ListenTapped)

        assertEquals(listOf(listOf("This is my home.")), voice.said)
    }

    @Test
    fun `the second part sends no request but an own sentence's`() = runTest {
        val viewModel: LessonWordsViewModel = atTheLastWord()
        val requestsBefore: Map<String, Int> = requests()

        tap(viewModel, LessonWordsIntent.OutLoudTapped, LessonWordsIntent.SaidTapped, LessonWordsIntent.ListenTapped)
        tap(viewModel, LessonWordsIntent.RecordTapped, LessonWordsIntent.StopTapped, LessonWordsIntent.PlayTakeTapped)
        tap(viewModel, LessonWordsIntent.NextWordTapped, LessonWordsIntent.QuietSwitched(isQuiet = true))
        val requestsWithoutSentence: Map<String, Int> = requests()
        tap(viewModel, LessonWordsIntent.OwnSentenceOpened, LessonWordsIntent.OwnSentenceChanged("I drink cold water."))
        tap(viewModel, LessonWordsIntent.CheckSentenceTapped)

        assertEquals(
            listOf(waterWord.id, requestsBefore, requestsBefore + ("sentence checks" to 1)),
            listOf(outLoud(viewModel)?.word?.id, requestsWithoutSentence, requests()),
        )
    }

    @Test
    fun `with I can't talk now on, each sentence is shown at once and nothing sounds before a tap`() = runTest {
        val viewModel: LessonWordsViewModel = outLoudAfter(LessonWordsIntent.QuietSwitched(isQuiet = true))
        val firstShown: Boolean? = outLoud(viewModel)?.isSentenceShown
        tap(viewModel, LessonWordsIntent.NextWordTapped)
        val nextShown: Boolean? = outLoud(viewModel)?.isSentenceShown
        val saidBeforeTap: List<List<String>> = voice.said

        tap(viewModel, LessonWordsIntent.ListenTapped)

        assertEquals(
            listOf(true, true, emptyList<List<String>>(), listOf(listOf("I drink water."))),
            listOf(firstShown, nextShown, saidBeforeTap, voice.said),
        )
    }

    @Test
    fun `turning I can't talk now off hides a sentence not said yet`() = runTest {
        val viewModel: LessonWordsViewModel = outLoudAfter(
            LessonWordsIntent.QuietSwitched(isQuiet = true),
            LessonWordsIntent.QuietSwitched(isQuiet = false),
        )

        assertEquals(false, outLoud(viewModel)?.isSentenceShown)
    }

    @Test
    fun `turning I can't talk now on ends the running take and holds it`() = runTest {
        outLoudAfter(
            LessonWordsIntent.SaidTapped,
            LessonWordsIntent.RecordTapped,
            LessonWordsIntent.QuietSwitched(isQuiet = true),
        )

        assertFalse("the microphone is still open", recorder.isRecording)
        assertTrue("the take is lost", "This is my home." in recorder.heldFrames)
    }
}
