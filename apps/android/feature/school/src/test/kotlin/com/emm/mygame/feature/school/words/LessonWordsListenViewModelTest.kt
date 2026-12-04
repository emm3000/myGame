package com.emm.mygame.feature.school.words

import com.emm.mygame.core.model.learning.FrameSpan
import com.emm.mygame.core.model.town.TownSnapshot
import com.emm.mygame.core.testing.FakeLearningRepository
import com.emm.mygame.core.testing.FakePhoneVoice
import com.emm.mygame.core.testing.FakeTownRepository
import com.emm.mygame.core.testing.MainDispatcherRule
import com.emm.mygame.feature.school.lessonOf
import com.emm.mygame.feature.school.townOf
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

    private val towns: FakeTownRepository = FakeTownRepository()

    private val learning: FakeLearningRepository = FakeLearningRepository()

    private val spannedHome: TownSnapshot.WordReading = homeWord.copy(
        frame = listOf(
            FrameSpan(text = "This ", support = null),
            FrameSpan(text = "is", support = null),
            FrameSpan(text = " my home.", support = null),
        ),
    )

    private val town: TownSnapshot = townOf(lessons = listOf(lessonOf(readings = listOf(spannedHome, waterWord))))

    @Test
    fun `Listen says the word, then its frame's spans joined as the api sent them`() = runTest {
        val voice: FakePhoneVoice = FakePhoneVoice(canSpeak = true)
        val viewModel: LessonWordsViewModel = lessonWordsReadingFrom(towns, learning, town, voice = voice)

        viewModel.onIntent(LessonWordsIntent.ListenTapped)
        runCurrent()

        assertEquals(listOf(listOf("home", "This is my home.")), voice.said)
    }

    @Test
    fun `listening reads nothing from the api`() = runTest {
        val viewModel: LessonWordsViewModel = lessonWordsReadingFrom(towns, learning, town)
        val townReads: Int = towns.readCount
        val reviewReads: Int = learning.readCount

        viewModel.onIntent(LessonWordsIntent.ListenTapped)
        runCurrent()

        assertEquals(listOf(townReads, reviewReads), listOf(towns.readCount, learning.readCount))
    }

    @Test
    fun `listening answers no review`() = runTest {
        val viewModel: LessonWordsViewModel = lessonWordsReadingFrom(towns, learning, town)

        viewModel.onIntent(LessonWordsIntent.ListenTapped)
        runCurrent()

        assertEquals(emptyList<FakeLearningRepository.AnswerRequest>(), learning.answers)
    }

    @Test
    fun `Listen is ready while the phone can speak US English`() = runTest {
        val viewModel: LessonWordsViewModel =
            lessonWordsReadingFrom(towns, learning, town, voice = FakePhoneVoice(canSpeak = true))

        assertTrue(readingOf(viewModel).canListen)
    }

    @Test
    fun `a phone that cannot speak US English leaves Listen blocked`() = runTest {
        val viewModel: LessonWordsViewModel =
            lessonWordsReadingFrom(towns, learning, town, voice = FakePhoneVoice(canSpeak = false))

        assertFalse(readingOf(viewModel).canListen)
    }

    @Test
    fun `Listen turns blocked when the phone's voice fails to start`() = runTest {
        val voice: FakePhoneVoice = FakePhoneVoice(canSpeak = true)
        val viewModel: LessonWordsViewModel = lessonWordsReadingFrom(towns, learning, town, voice = voice)

        voice.hold(canSpeak = false)
        runCurrent()

        assertFalse(readingOf(viewModel).canListen)
    }
}
