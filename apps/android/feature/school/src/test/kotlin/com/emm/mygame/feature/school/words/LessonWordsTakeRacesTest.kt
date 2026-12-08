package com.emm.mygame.feature.school.words

import androidx.lifecycle.viewModelScope
import com.emm.mygame.core.model.town.TownReadResult
import com.emm.mygame.core.model.town.TownSnapshot
import com.emm.mygame.core.testing.FakeLearningRepository
import com.emm.mygame.core.testing.FakePhoneRecorder
import com.emm.mygame.core.testing.FakePhoneVoice
import com.emm.mygame.core.testing.FakeTownRepository
import com.emm.mygame.core.testing.MainDispatcherRule
import com.emm.mygame.core.ui.voice.VoiceControlsState
import com.emm.mygame.feature.school.lessonOf
import com.emm.mygame.feature.school.townOf
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class LessonWordsTakeRacesTest {

    @get:Rule
    val mainDispatcherRule: MainDispatcherRule = MainDispatcherRule()

    private val towns: FakeTownRepository = FakeTownRepository()

    private val learning: FakeLearningRepository = FakeLearningRepository()

    private val voice: FakePhoneVoice = FakePhoneVoice(canSpeak = true)

    private val recorder: FakePhoneRecorder = FakePhoneRecorder(isAllowed = true)

    private val town: TownSnapshot = townOf(lessons = listOf(lessonOf(readings = listOf(homeWord, waterWord))))

    private fun TestScope.reading(): LessonWordsViewModel =
        lessonWordsReadingFrom(towns, learning, town, voice = voice, recorder = recorder)

    private fun TestScope.recording(): LessonWordsViewModel {
        val viewModel: LessonWordsViewModel = reading()
        tap(viewModel, LessonWordsIntent.RecordTapped)
        return viewModel
    }

    private fun TestScope.tap(viewModel: LessonWordsViewModel, vararg intents: LessonWordsIntent) {
        intents.forEach(viewModel::onIntent)
        runCurrent()
    }

    private fun TestScope.readingWithReadAhead(): LessonWordsViewModel {
        val viewModel: LessonWordsViewModel = reading()
        tap(viewModel, LessonWordsIntent.ScreenHidden, LessonWordsIntent.ScreenShown)
        return viewModel
    }

    private fun TestScope.answerReadWith(vararg readings: TownSnapshot.WordReading) {
        towns.answerRead(TownReadResult.Read(townOf(lessons = listOf(lessonOf(readings = readings.toList())))))
        learning.answerRead(readReviewsOf())
        runCurrent()
    }

    private fun TestScope.answerQueue() {
        recorder.resumeQueue()
        runCurrent()
    }

    @Test
    fun `a second tap on Record before the first starts opens one microphone`() = runTest {
        val viewModel: LessonWordsViewModel = reading()
        recorder.pauseQueue()

        tap(viewModel, LessonWordsIntent.RecordTapped, LessonWordsIntent.RecordTapped)
        answerQueue()

        assertEquals(1, recorder.takeCount)
    }

    @Test
    fun `a start that answers after Next word is dropped`() = runTest {
        val viewModel: LessonWordsViewModel = reading()
        recorder.pauseQueue()

        tap(viewModel, LessonWordsIntent.RecordTapped, LessonWordsIntent.NextWordTapped)
        answerQueue()

        assertEquals(
            listOf(false, emptySet<String>(), VoiceControlsState.Recorder.Ready),
            listOf(recorder.isRecording, recorder.heldFrames, readingOf(viewModel).voice.recorder),
        )
    }

    @Test
    fun `a start that answers after the screen left is dropped`() = runTest {
        val viewModel: LessonWordsViewModel = reading()
        recorder.pauseQueue()

        tap(viewModel, LessonWordsIntent.RecordTapped, LessonWordsIntent.ScreenHidden)
        answerQueue()

        assertEquals(listOf(false, emptySet<String>()), listOf(recorder.isRecording, recorder.heldFrames))
    }

    @Test
    fun `a start that answers after a read took its word is dropped`() = runTest {
        val viewModel: LessonWordsViewModel = readingWithReadAhead()
        recorder.pauseQueue()
        tap(viewModel, LessonWordsIntent.RecordTapped)

        answerReadWith(waterWord)
        answerQueue()

        assertEquals(
            listOf(waterWord, false, emptySet<String>(), VoiceControlsState.Recorder.Ready),
            listOf(
                readingOf(viewModel).word,
                recorder.isRecording,
                recorder.heldFrames,
                readingOf(viewModel).voice.recorder,
            ),
        )
    }

    @Test
    fun `a take that reaches its longest while it stops leaves the next take starting`() = runTest {
        val viewModel: LessonWordsViewModel = recording()
        recorder.pauseQueue()
        tap(viewModel, LessonWordsIntent.NextWordTapped, LessonWordsIntent.RecordTapped)

        recorder.reachLongest()
        answerQueue()

        assertEquals(
            listOf(true, VoiceControlsState.Recorder.Recording(left = 15.seconds)),
            listOf(recorder.isRecording, readingOf(viewModel).voice.recorder),
        )
    }

    @Test
    fun `a take the recorder failed while it stops leaves the next take starting`() = runTest {
        val viewModel: LessonWordsViewModel = recording()
        recorder.pauseQueue()
        tap(viewModel, LessonWordsIntent.NextWordTapped, LessonWordsIntent.RecordTapped)

        recorder.fail()
        answerQueue()

        assertEquals(
            listOf(true, VoiceControlsState.Recorder.Recording(left = 15.seconds)),
            listOf(recorder.isRecording, readingOf(viewModel).voice.recorder),
        )
    }

    @Test
    fun `a read that changes the word shown ends the running take, kept for its own frame`() = runTest {
        val viewModel: LessonWordsViewModel = readingWithReadAhead()
        tap(viewModel, LessonWordsIntent.RecordTapped)

        answerReadWith(waterWord)

        assertEquals(
            listOf(waterWord, false, setOf("This is my home."), false),
            listOf(
                readingOf(viewModel).word,
                recorder.isRecording,
                recorder.heldFrames,
                readingOf(viewModel).voice.hasTake,
            ),
        )
    }

    @Test
    fun `a read that changes the word shown draws Record before the recorder answers`() = runTest {
        val viewModel: LessonWordsViewModel = readingWithReadAhead()
        tap(viewModel, LessonWordsIntent.RecordTapped)
        recorder.pauseQueue()

        answerReadWith(waterWord)

        assertEquals(VoiceControlsState.Recorder.Ready, readingOf(viewModel).voice.recorder)
    }

    @Test
    fun `a read that keeps the word shown leaves its take recording`() = runTest {
        val viewModel: LessonWordsViewModel = readingWithReadAhead()
        tap(viewModel, LessonWordsIntent.RecordTapped)

        answerReadWith(homeWord)

        assertTrue("the take ended", recorder.isRecording)
    }

    @Test
    fun `a microphone granted after a read changed the word shown starts the take`() = runTest {
        recorder.allow(isAllowed = false)
        val viewModel: LessonWordsViewModel = readingWithReadAhead()
        tap(viewModel, LessonWordsIntent.RecordTapped)

        answerReadWith(waterWord)
        tap(viewModel, LessonWordsIntent.RecordAnswered(isGranted = true))

        assertTrue("the microphone is closed", recorder.isRecording)
    }

    @Test
    fun `a tap on Play yours while a take starts plays nothing`() = runTest {
        recorder.holdTake("This is my home.")
        val viewModel: LessonWordsViewModel = reading()
        recorder.pauseQueue()

        tap(viewModel, LessonWordsIntent.RecordTapped, LessonWordsIntent.PlayTakeTapped)
        answerQueue()

        assertEquals(emptyList<Int>(), recorder.played)
    }

    @Test
    fun `Stop stays drawn until the recorder answers`() = runTest {
        val viewModel: LessonWordsViewModel = recording()
        recorder.pauseQueue()

        tap(viewModel, LessonWordsIntent.StopTapped)

        assertEquals(VoiceControlsState.Recorder.Recording(left = 15.seconds), readingOf(viewModel).voice.recorder)
    }

    @Test
    fun `a take ended by Next word is kept when the view model is cleared before its file is written`() = runTest {
        val viewModel: LessonWordsViewModel = recording()
        recorder.pauseQueue()

        tap(viewModel, LessonWordsIntent.NextWordTapped)
        viewModel.viewModelScope.cancel()
        answerQueue()

        assertEquals(setOf("This is my home."), recorder.heldFrames)
    }

    @Test
    fun `a take ended by leaving the screen is kept when the view model is cleared before its file is written`() =
        runTest {
            val viewModel: LessonWordsViewModel = recording()
            recorder.pauseQueue()

            tap(viewModel, LessonWordsIntent.ScreenHidden)
            viewModel.viewModelScope.cancel()
            answerQueue()

            assertEquals(setOf("This is my home."), recorder.heldFrames)
        }

    @Test
    fun `a take is kept when the view model is cleared before the screen tells it left`() = runTest {
        val viewModel: LessonWordsViewModel = recording()

        viewModel.viewModelScope.cancel()
        tap(viewModel, LessonWordsIntent.ScreenHidden)

        assertEquals(setOf("This is my home."), recorder.heldFrames)
    }

    @Test
    fun `a start is dropped when the view model is cleared before the screen tells it left`() = runTest {
        val viewModel: LessonWordsViewModel = reading()
        recorder.pauseQueue()
        tap(viewModel, LessonWordsIntent.RecordTapped)

        viewModel.viewModelScope.cancel()
        tap(viewModel, LessonWordsIntent.ScreenHidden)
        answerQueue()

        assertFalse("the microphone is still open", recorder.isRecording)
    }
}
