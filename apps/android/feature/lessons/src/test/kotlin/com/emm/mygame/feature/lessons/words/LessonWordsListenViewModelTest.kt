package com.emm.mygame.feature.lessons.words

import com.emm.mygame.core.model.learning.FrameSpan
import com.emm.mygame.core.model.learning.overview.LearnerSnapshot
import com.emm.mygame.core.testing.FakeLearningRepository
import com.emm.mygame.core.testing.FakePhoneVoice
import com.emm.mygame.core.testing.FakeLearnerRepository
import com.emm.mygame.core.testing.MainDispatcherRule
import com.emm.mygame.feature.lessons.learnerLessonOf
import com.emm.mygame.feature.lessons.learnerOf
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class LessonWordsListenViewModelTest {

    @get:Rule
    val mainDispatcherRule: MainDispatcherRule = MainDispatcherRule()

    private val learner: FakeLearnerRepository = FakeLearnerRepository()

    private val learning: FakeLearningRepository = FakeLearningRepository()

    private val spannedHome: LearnerSnapshot.WordReading = homeWord.copy(
        frame = listOf(
            FrameSpan(text = "This ", support = null),
            FrameSpan(text = "is", support = null),
            FrameSpan(text = " my home.", support = null),
        ),
    )

    private val read: LearnerSnapshot =
        learnerOf(lessons = listOf(learnerLessonOf(readings = listOf(spannedHome, waterWord))))

    @Test
    fun `Listen says the word, then its frame's spans joined as the api sent them`() = runTest {
        val voice: FakePhoneVoice = FakePhoneVoice(canSpeak = true)
        val viewModel: LessonWordsViewModel = lessonWordsReadingFrom(learner, learning, read, voice = voice)

        viewModel.onIntent(LessonWordsIntent.ListenTapped)
        runCurrent()

        assertEquals(listOf(listOf("home", "This is my home.")), voice.said)
    }

    @Test
    fun `listening reads nothing from the api`() = runTest {
        val viewModel: LessonWordsViewModel = lessonWordsReadingFrom(learner, learning, read)
        val learnerReads: Int = learner.readCount
        val reviewReads: Int = learning.readCount

        viewModel.onIntent(LessonWordsIntent.ListenTapped)
        runCurrent()

        assertEquals(listOf(learnerReads, reviewReads), listOf(learner.readCount, learning.readCount))
    }

    @Test
    fun `listening answers no review`() = runTest {
        val viewModel: LessonWordsViewModel = lessonWordsReadingFrom(learner, learning, read)

        viewModel.onIntent(LessonWordsIntent.ListenTapped)
        runCurrent()

        assertEquals(emptyList<FakeLearningRepository.AnswerRequest>(), learning.answers)
    }

    @Test
    fun `Listen is ready while the phone can speak US English`() = runTest {
        val viewModel: LessonWordsViewModel =
            lessonWordsReadingFrom(learner, learning, read, voice = FakePhoneVoice(canSpeak = true))

        assertTrue(readingOf(viewModel).voice.canListen)
    }

    @Test
    fun `a phone that cannot speak US English leaves Listen blocked`() = runTest {
        val viewModel: LessonWordsViewModel =
            lessonWordsReadingFrom(learner, learning, read, voice = FakePhoneVoice(canSpeak = false))

        assertFalse(readingOf(viewModel).voice.canListen)
    }

    @Test
    fun `Listen turns blocked when the phone's voice fails to start`() = runTest {
        val voice: FakePhoneVoice = FakePhoneVoice(canSpeak = true)
        val viewModel: LessonWordsViewModel = lessonWordsReadingFrom(learner, learning, read, voice = voice)

        voice.hold(canSpeak = false)
        runCurrent()

        assertFalse(readingOf(viewModel).voice.canListen)
    }

    @Test
    fun `the next word stops the voice`() = runTest {
        val voice: FakePhoneVoice = FakePhoneVoice(canSpeak = true)
        val viewModel: LessonWordsViewModel = lessonWordsReadingFrom(learner, learning, read, voice = voice)
        viewModel.onIntent(LessonWordsIntent.ListenTapped)

        viewModel.onIntent(LessonWordsIntent.NextWordTapped)
        runCurrent()

        assertFalse("the voice still speaks", voice.isSpeaking)
    }

    @Test
    fun `hiding the screen stops the voice`() = runTest {
        val voice: FakePhoneVoice = FakePhoneVoice(canSpeak = true)
        val viewModel: LessonWordsViewModel = lessonWordsReadingFrom(learner, learning, read, voice = voice)
        viewModel.onIntent(LessonWordsIntent.ListenTapped)

        viewModel.onIntent(LessonWordsIntent.ScreenHidden)
        runCurrent()

        assertFalse("the voice still speaks", voice.isSpeaking)
    }
}
