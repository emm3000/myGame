package com.emm.mygame.feature.school.words

import com.emm.mygame.core.model.town.TownReadResult
import com.emm.mygame.core.model.town.TownSnapshot
import com.emm.mygame.core.testing.FakeLearningRepository
import com.emm.mygame.core.testing.FakePhoneRecorder
import com.emm.mygame.core.testing.FakePhoneVoice
import com.emm.mygame.core.testing.FakeTownRepository
import com.emm.mygame.core.testing.MainDispatcherRule
import com.emm.mygame.feature.school.lessonOf
import com.emm.mygame.feature.school.readInstant
import com.emm.mygame.feature.school.slotOf
import com.emm.mygame.feature.school.townOf
import com.emm.mygame.core.ui.voice.VoiceControlsState.Sounding
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class LessonWordsSoundingViewModelTest {

    @get:Rule
    val mainDispatcherRule: MainDispatcherRule = MainDispatcherRule()

    private val towns: FakeTownRepository = FakeTownRepository()

    private val learning: FakeLearningRepository = FakeLearningRepository()

    private val voice: FakePhoneVoice = FakePhoneVoice(canSpeak = true)

    private val recorder: FakePhoneRecorder = FakePhoneRecorder(isAllowed = true)

    private val town: TownSnapshot = townOf(lessons = listOf(lessonOf(readings = listOf(homeWord, waterWord))))

    private fun TestScope.readingWithTake(shown: TownSnapshot = town): LessonWordsViewModel {
        recorder.holdTake("This is my home.")
        return lessonWordsReadingFrom(towns, learning, shown, voice = voice, recorder = recorder)
    }

    private fun TestScope.voiceSounding(shown: TownSnapshot = town): LessonWordsViewModel {
        val viewModel: LessonWordsViewModel = readingWithTake(shown)
        tap(viewModel, LessonWordsIntent.ListenTapped)
        voice.startSounding()
        runCurrent()
        return viewModel
    }

    private fun TestScope.takeSounding(shown: TownSnapshot = town): LessonWordsViewModel {
        val viewModel: LessonWordsViewModel = readingWithTake(shown)
        tap(viewModel, LessonWordsIntent.PlayTakeTapped)
        return viewModel
    }

    private fun TestScope.tap(viewModel: LessonWordsViewModel, intent: LessonWordsIntent) {
        viewModel.onIntent(intent)
        runCurrent()
    }

    private fun TestScope.readAtLessonEnd(readings: List<TownSnapshot.WordReading>) {
        val ended: TownSnapshot = townOf(lessons = listOf(lessonOf(readings = readings)))
        towns.answerRead(TownReadResult.Read(ended.copy(readAt = readInstant + 150.seconds)))
        learning.answerRead(readReviewsOf())
        advanceTimeBy(150.seconds)
        runCurrent()
    }

    @Test
    fun `Listen shows its mark once the voice sounds`() = runTest {
        assertEquals(Sounding.Voice, readingOf(voiceSounding()).voice.sounding)
    }

    @Test
    fun `Listen shows no mark before the voice sounds`() = runTest {
        val viewModel: LessonWordsViewModel = readingWithTake()

        tap(viewModel, LessonWordsIntent.ListenTapped)

        assertNull(readingOf(viewModel).voice.sounding)
    }

    @Test
    fun `a second tap on Listen before the voice sounds asks again`() = runTest {
        val viewModel: LessonWordsViewModel = readingWithTake()

        tap(viewModel, LessonWordsIntent.ListenTapped)
        tap(viewModel, LessonWordsIntent.ListenTapped)

        assertEquals(2, voice.said.size)
    }

    @Test
    fun `Listen clears its mark when the voice ends`() = runTest {
        val viewModel: LessonWordsViewModel = voiceSounding()

        voice.finish()
        runCurrent()

        assertNull(readingOf(viewModel).voice.sounding)
    }

    @Test
    fun `Play yours shows its mark while the take sounds`() = runTest {
        assertEquals(Sounding.Take, readingOf(takeSounding()).voice.sounding)
    }

    @Test
    fun `Play yours clears its mark when the take ends`() = runTest {
        val viewModel: LessonWordsViewModel = takeSounding()

        recorder.finishPlaying()
        runCurrent()

        assertNull(readingOf(viewModel).voice.sounding)
    }

    @Test
    fun `a tap on Listen while the voice sounds stops it`() = runTest {
        val viewModel: LessonWordsViewModel = voiceSounding()

        tap(viewModel, LessonWordsIntent.ListenTapped)

        assertFalse("the voice still speaks", voice.isSpeaking)
    }

    @Test
    fun `a tap on Listen while the voice sounds clears the mark at once`() = runTest {
        val viewModel: LessonWordsViewModel = voiceSounding()

        viewModel.onIntent(LessonWordsIntent.ListenTapped)

        assertNull(readingOf(viewModel).voice.sounding)
    }

    @Test
    fun `a tap on Play yours while the take sounds stops it`() = runTest {
        val viewModel: LessonWordsViewModel = takeSounding()

        tap(viewModel, LessonWordsIntent.PlayTakeTapped)

        assertFalse("the take still plays", recorder.isPlaying)
    }

    @Test
    fun `a tap on Play yours while the take sounds clears the mark before the recorder answers`() = runTest {
        val viewModel: LessonWordsViewModel = takeSounding()
        recorder.pauseQueue()

        viewModel.onIntent(LessonWordsIntent.PlayTakeTapped)

        assertNull(readingOf(viewModel).voice.sounding)
    }

    @Test
    fun `Listen stops the take`() = runTest {
        val viewModel: LessonWordsViewModel = takeSounding()

        tap(viewModel, LessonWordsIntent.ListenTapped)

        assertEquals(listOf(false, true), listOf(recorder.isPlaying, voice.isSpeaking))
    }

    @Test
    fun `Play yours stops the voice`() = runTest {
        val viewModel: LessonWordsViewModel = voiceSounding()

        tap(viewModel, LessonWordsIntent.PlayTakeTapped)

        assertEquals(listOf(false, true), listOf(voice.isSpeaking, recorder.isPlaying))
    }

    @Test
    fun `Record stops the voice before the microphone is allowed`() = runTest {
        recorder.allow(isAllowed = false)
        val viewModel: LessonWordsViewModel = voiceSounding()

        tap(viewModel, LessonWordsIntent.RecordTapped)

        assertEquals(listOf(false, null), listOf(voice.isSpeaking, readingOf(viewModel).voice.sounding))
    }

    @Test
    fun `Record stops the take before the microphone is allowed`() = runTest {
        recorder.allow(isAllowed = false)
        val viewModel: LessonWordsViewModel = takeSounding()

        tap(viewModel, LessonWordsIntent.RecordTapped)

        assertEquals(listOf(false, null), listOf(recorder.isPlaying, readingOf(viewModel).voice.sounding))
    }

    @Test
    fun `Record clears the take's mark before the recorder answers`() = runTest {
        val viewModel: LessonWordsViewModel = takeSounding()
        recorder.pauseQueue()

        tap(viewModel, LessonWordsIntent.RecordTapped)

        assertNull(readingOf(viewModel).voice.sounding)
    }

    @Test
    fun `Next word clears the voice's mark`() = runTest {
        val viewModel: LessonWordsViewModel = voiceSounding()

        tap(viewModel, LessonWordsIntent.NextWordTapped)

        assertNull(readingOf(viewModel).voice.sounding)
    }

    @Test
    fun `Next word clears the take's mark`() = runTest {
        val viewModel: LessonWordsViewModel = takeSounding()

        tap(viewModel, LessonWordsIntent.NextWordTapped)

        assertNull(readingOf(viewModel).voice.sounding)
    }

    @Test
    fun `hiding the screen clears the voice's mark`() = runTest {
        val viewModel: LessonWordsViewModel = voiceSounding()

        tap(viewModel, LessonWordsIntent.ScreenHidden)

        assertNull(readingOf(viewModel).voice.sounding)
    }

    @Test
    fun `hiding the screen clears the take's mark`() = runTest {
        val viewModel: LessonWordsViewModel = takeSounding()

        tap(viewModel, LessonWordsIntent.ScreenHidden)

        assertNull(readingOf(viewModel).voice.sounding)
    }

    @Test
    fun `a read that keeps the word keeps the voice's mark`() = runTest {
        val viewModel: LessonWordsViewModel = voiceSounding(town.copy(lessonSlot = slotOf()))

        readAtLessonEnd(readings = listOf(homeWord, waterWord))

        assertEquals(Sounding.Voice, readingOf(viewModel).voice.sounding)
    }

    @Test
    fun `a read that changes the word shown clears the voice's mark`() = runTest {
        val viewModel: LessonWordsViewModel = voiceSounding(town.copy(lessonSlot = slotOf()))

        readAtLessonEnd(readings = listOf(waterWord))

        assertEquals(listOf(waterWord, null), listOf(readingOf(viewModel).word, readingOf(viewModel).voice.sounding))
    }

    @Test
    fun `a read that changes the word shown stops the take`() = runTest {
        val viewModel: LessonWordsViewModel = takeSounding(town.copy(lessonSlot = slotOf()))

        readAtLessonEnd(readings = listOf(waterWord))

        assertEquals(listOf(false, null), listOf(recorder.isPlaying, readingOf(viewModel).voice.sounding))
    }
}
