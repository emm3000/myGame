package com.emm.mygame.feature.school.words

import com.emm.mygame.core.model.learning.FrameSpan
import com.emm.mygame.core.model.learning.WordSupport
import com.emm.mygame.core.model.town.TownReadResult
import com.emm.mygame.core.model.town.TownSnapshot
import com.emm.mygame.core.testing.FakeLearningRepository
import com.emm.mygame.core.testing.FakePhoneVoice
import com.emm.mygame.core.testing.FakeTownRepository
import com.emm.mygame.core.testing.MainDispatcherRule
import com.emm.mygame.feature.school.lessonOf
import com.emm.mygame.feature.school.readInstant
import com.emm.mygame.feature.school.slotOf
import com.emm.mygame.feature.school.townOf
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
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

    private fun TestScope.listeningWhileStudying(voice: FakePhoneVoice): LessonWordsViewModel {
        val studying: TownSnapshot = town.copy(lessonSlot = slotOf())
        val viewModel: LessonWordsViewModel = lessonWordsReadingFrom(towns, learning, studying, voice = voice)
        viewModel.onIntent(LessonWordsIntent.ListenTapped)
        return viewModel
    }

    private fun TestScope.readAtLessonEnd(readings: List<TownSnapshot.WordReading>) {
        val ended: TownSnapshot = townOf(lessons = listOf(lessonOf(readings = readings)))
        towns.answerRead(TownReadResult.Read(ended.copy(readAt = readInstant + 150.seconds)))
        learning.answerRead(readReviewsOf())
        advanceTimeBy(150.seconds)
        runCurrent()
    }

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

        assertTrue(readingOf(viewModel).voice.canListen)
    }

    @Test
    fun `a phone that cannot speak US English leaves Listen blocked`() = runTest {
        val viewModel: LessonWordsViewModel =
            lessonWordsReadingFrom(towns, learning, town, voice = FakePhoneVoice(canSpeak = false))

        assertFalse(readingOf(viewModel).voice.canListen)
    }

    @Test
    fun `Listen turns blocked when the phone's voice fails to start`() = runTest {
        val voice: FakePhoneVoice = FakePhoneVoice(canSpeak = true)
        val viewModel: LessonWordsViewModel = lessonWordsReadingFrom(towns, learning, town, voice = voice)

        voice.hold(canSpeak = false)
        runCurrent()

        assertFalse(readingOf(viewModel).voice.canListen)
    }

    @Test
    fun `the next word stops the voice`() = runTest {
        val voice: FakePhoneVoice = FakePhoneVoice(canSpeak = true)
        val viewModel: LessonWordsViewModel = lessonWordsReadingFrom(towns, learning, town, voice = voice)
        viewModel.onIntent(LessonWordsIntent.ListenTapped)

        viewModel.onIntent(LessonWordsIntent.NextWordTapped)
        runCurrent()

        assertFalse("the voice still speaks", voice.isSpeaking)
    }

    @Test
    fun `hiding the screen stops the voice`() = runTest {
        val voice: FakePhoneVoice = FakePhoneVoice(canSpeak = true)
        val viewModel: LessonWordsViewModel = lessonWordsReadingFrom(towns, learning, town, voice = voice)
        viewModel.onIntent(LessonWordsIntent.ListenTapped)

        viewModel.onIntent(LessonWordsIntent.ScreenHidden)
        runCurrent()

        assertFalse("the voice still speaks", voice.isSpeaking)
    }

    @Test
    fun `a read that changes the word shown stops the voice`() = runTest {
        val voice: FakePhoneVoice = FakePhoneVoice(canSpeak = true)
        val viewModel: LessonWordsViewModel = listeningWhileStudying(voice)

        readAtLessonEnd(readings = listOf(waterWord))

        assertEquals(listOf(waterWord, false), listOf(readingOf(viewModel).word, voice.isSpeaking))
    }

    @Test
    fun `a read that leaves no word to show stops the voice`() = runTest {
        val voice: FakePhoneVoice = FakePhoneVoice(canSpeak = true)
        val viewModel: LessonWordsViewModel = listeningWhileStudying(voice)

        readAtLessonEnd(readings = emptyList())

        assertTrue("a word is still shown", viewModel.state.value is LessonWordsUiState.NothingToRead)
        assertFalse("the voice still speaks", voice.isSpeaking)
    }

    @Test
    fun `a read that keeps the word and fades its support leaves the voice speaking`() = runTest {
        val voice: FakePhoneVoice = FakePhoneVoice(canSpeak = true)
        val viewModel: LessonWordsViewModel = listeningWhileStudying(voice)
        val fadedHome: TownSnapshot.WordReading =
            spannedHome.copy(support = spannedHome.support?.copy(shown = WordSupport.Shown.OnTap))

        readAtLessonEnd(readings = listOf(fadedHome, waterWord))

        assertEquals(listOf(fadedHome, true), listOf(readingOf(viewModel).word, voice.isSpeaking))
    }
}
