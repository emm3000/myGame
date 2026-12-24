package com.emm.mygame.feature.lessons.text

import app.cash.turbine.test
import com.emm.mygame.core.model.learning.texts.TextResult
import com.emm.mygame.core.testing.FakePhoneRecorder
import com.emm.mygame.core.testing.FakePhoneVoice
import com.emm.mygame.core.testing.FakeTextRepository
import com.emm.mygame.core.testing.MainDispatcherRule
import com.emm.mygame.core.ui.voice.VoiceControlsState
import com.emm.mygame.core.ui.voice.VoiceControlsState.Recorder
import com.emm.mygame.core.ui.voice.VoiceControlsState.Sounding
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class LessonsTextVoiceViewModelTest {

    @get:Rule
    val mainDispatcher: MainDispatcherRule = MainDispatcherRule()

    private val texts: FakeTextRepository = FakeTextRepository()

    private val voice: FakePhoneVoice = FakePhoneVoice(canSpeak = true)

    private val recorder: FakePhoneRecorder = FakePhoneRecorder(isAllowed = true)

    @Test
    fun `nothing is open when the text is first drawn`() = runTest {
        assertNull(readingOf(reading()).open)
    }

    @Test
    fun `Say it opens its sentence`() = runTest {
        assertEquals(1, readingOf(openOn(HOUSE_SENTENCE)).openIndex)
    }

    @Test
    fun `a second tap on Say it closes the sentence`() = runTest {
        val viewModel: LessonsTextViewModel = openOn(RIVER_SENTENCE)
        assertEquals(RIVER_SENTENCE, readingOf(viewModel).open?.text)

        send(viewModel, LessonsTextIntent.SayTapped(RIVER_SENTENCE))

        assertNull(readingOf(viewModel).open)
    }

    @Test
    fun `opening a second sentence closes the first`() = runTest {
        val viewModel: LessonsTextViewModel = openOn(RIVER_SENTENCE)

        send(viewModel, LessonsTextIntent.SayTapped(HOUSE_SENTENCE))

        assertEquals(HOUSE_SENTENCE, readingOf(viewModel).open?.text)
    }

    @Test
    fun `opening a second sentence keeps the first one's running take`() = runTest {
        val viewModel: LessonsTextViewModel = recordingOn(RIVER_SENTENCE)

        send(viewModel, LessonsTextIntent.SayTapped(HOUSE_SENTENCE))

        assertEquals(false to setOf(RIVER_SENTENCE), recorder.isRecording to recorder.heldFrames)
    }

    @Test
    fun `a word tap leaves the open sentence open`() = runTest {
        val viewModel: LessonsTextViewModel = openOn(RIVER_SENTENCE)

        send(viewModel, LessonsTextIntent.WordTapped(houseTap))

        assertEquals(RIVER_SENTENCE, readingOf(viewModel).open?.text)
    }

    @Test
    fun `a word tap leaves a running take recording`() = runTest {
        val viewModel: LessonsTextViewModel = recordingOn(RIVER_SENTENCE)

        send(viewModel, LessonsTextIntent.WordTapped(houseTap))

        assertTrue("the take ended", recorder.isRecording)
    }

    @Test
    fun `opening a sentence leaves the tapped word's support open`() = runTest {
        val viewModel: LessonsTextViewModel = reading()
        send(viewModel, LessonsTextIntent.WordTapped(houseTap))

        send(viewModel, LessonsTextIntent.SayTapped(RIVER_SENTENCE))

        assertEquals(RIVER_SENTENCE to houseTap, readingOf(viewModel).let { it.open?.text to it.tapped })
    }

    @Test
    fun `Listen says the sentence alone`() = runTest {
        send(openOn(RIVER_SENTENCE), LessonsTextIntent.ListenTapped)

        assertEquals(listOf(listOf(RIVER_SENTENCE)), voice.said)
    }

    @Test
    fun `Listen draws its mark while the voice sounds`() = runTest {
        assertEquals(Sounding.Voice, voiceOf(speakingOn(RIVER_SENTENCE)).sounding)
    }

    @Test
    fun `Listen during a take speaks only after the microphone closed`() = runTest {
        val viewModel: LessonsTextViewModel = recordingOn(RIVER_SENTENCE)
        recorder.pauseQueue()
        send(viewModel, LessonsTextIntent.ListenTapped)
        val saidBeforeItClosed: Int = voice.said.size

        recorder.resumeQueue()
        runCurrent()

        assertEquals(0 to 1, saidBeforeItClosed to voice.said.size)
    }

    @Test
    fun `a sentence's take states 15 seconds as its longest`() = runTest {
        recordingOn(RIVER_SENTENCE)

        assertEquals(listOf(15.seconds), recorder.longests)
    }

    @Test
    fun `Stop keeps the take`() = runTest {
        val viewModel: LessonsTextViewModel = recordingOn(RIVER_SENTENCE)

        send(viewModel, LessonsTextIntent.StopTapped)

        assertEquals(setOf(RIVER_SENTENCE) to true, recorder.heldFrames to voiceOf(viewModel).hasTake)
    }

    @Test
    fun `a sentence with a kept take offers Play yours when it opens`() = runTest {
        recorder.holdTake(RIVER_SENTENCE)

        assertTrue("no take is held", voiceOf(openOn(RIVER_SENTENCE)).hasTake)
    }

    @Test
    fun `Play yours plays the sentence's take`() = runTest {
        recorder.holdTake(RIVER_SENTENCE)

        send(openOn(RIVER_SENTENCE), LessonsTextIntent.PlayTakeTapped)

        assertEquals(listOf(1), recorder.played)
    }

    @Test
    fun `hiding the text keeps the running take`() = runTest {
        val viewModel: LessonsTextViewModel = recordingOn(RIVER_SENTENCE)

        send(viewModel, LessonsTextIntent.ScreenHidden)

        assertEquals(false to setOf(RIVER_SENTENCE), recorder.isRecording to recorder.heldFrames)
    }

    @Test
    fun `hiding the text stops its voice`() = runTest {
        val viewModel: LessonsTextViewModel = speakingOn(RIVER_SENTENCE)

        send(viewModel, LessonsTextIntent.ScreenHidden)

        assertFalse("the voice still speaks", voice.isSpeaking)
    }

    @Test
    fun `hiding the text leaves the voice another screen started after it`() = runTest {
        val viewModel: LessonsTextViewModel = speakingOn(RIVER_SENTENCE)
        voice.say(listOf("home", "This is my home."))

        send(viewModel, LessonsTextIntent.ScreenHidden)

        assertTrue("the voice stopped", voice.isSpeaking)
    }

    @Test
    fun `hiding the text before the microphone closed drops the sentence Listen asked for`() = runTest {
        val viewModel: LessonsTextViewModel = recordingOn(RIVER_SENTENCE)
        recorder.pauseQueue()
        send(viewModel, LessonsTextIntent.ListenTapped)

        send(viewModel, LessonsTextIntent.ScreenHidden)
        recorder.resumeQueue()
        runCurrent()

        assertEquals(emptyList<List<String>>(), voice.said)
    }

    @Test
    fun `Record asks for the microphone the phone has not allowed`() = runTest {
        recorder.allow(isAllowed = false)
        val viewModel: LessonsTextViewModel = openOn(RIVER_SENTENCE)

        viewModel.effects.test {
            send(viewModel, LessonsTextIntent.RecordTapped)

            assertEquals(LessonsTextEffect.AskToRecord, awaitItem())
        }
    }

    @Test
    fun `a microphone granted at the text starts the take`() = runTest {
        val viewModel: LessonsTextViewModel = askingOn(RIVER_SENTENCE)
        recorder.allow(isAllowed = true)

        send(viewModel, LessonsTextIntent.RecordAnswered(isGranted = true))

        assertTrue("the microphone is closed", recorder.isRecording)
    }

    @Test
    fun `a microphone granted while the text is hidden starts no take`() = runTest {
        val viewModel: LessonsTextViewModel = askingOn(RIVER_SENTENCE)
        assertEquals(Recorder.Asking, voiceOf(viewModel).recorder)
        send(viewModel, LessonsTextIntent.ScreenHidden)
        recorder.allow(isAllowed = true)

        send(viewModel, LessonsTextIntent.RecordAnswered(isGranted = true))

        assertEquals(0, recorder.takeCount)
    }

    @Test
    fun `a refused microphone stays refused at the next sentence`() = runTest {
        val viewModel: LessonsTextViewModel = refusedOn(RIVER_SENTENCE)

        send(viewModel, LessonsTextIntent.SayTapped(HOUSE_SENTENCE))

        assertEquals(Recorder.Denied, voiceOf(viewModel).recorder)
    }

    @Test
    fun `a refusal clears when the text is shown again with the microphone allowed`() = runTest {
        val viewModel: LessonsTextViewModel = refusedOn(RIVER_SENTENCE)
        send(viewModel, LessonsTextIntent.ScreenHidden)
        recorder.allow(isAllowed = true)

        send(viewModel, LessonsTextIntent.ScreenShown)

        assertEquals(Recorder.Ready, voiceOf(viewModel).recorder)
    }

    @Test
    fun `the settings link of a refused microphone opens the phone's settings`() = runTest {
        val viewModel: LessonsTextViewModel = refusedOn(RIVER_SENTENCE)

        viewModel.effects.test {
            assertEquals(LessonsTextEffect.AskToRecord, awaitItem())
            send(viewModel, LessonsTextIntent.RecordSettingsTapped)

            assertEquals(LessonsTextEffect.OpenRecordSettings, awaitItem())
        }
    }

    private fun TestScope.reading(): LessonsTextViewModel {
        texts.answerText(TextResult.Read(courseText))
        return lessonsTextViewModelOf(texts, voice, recorder)
    }

    private fun TestScope.openOn(sentence: String): LessonsTextViewModel {
        val viewModel: LessonsTextViewModel = reading()
        send(viewModel, LessonsTextIntent.SayTapped(sentence))
        return viewModel
    }

    private fun TestScope.recordingOn(sentence: String): LessonsTextViewModel {
        val viewModel: LessonsTextViewModel = openOn(sentence)
        send(viewModel, LessonsTextIntent.RecordTapped)
        assertTrue("the microphone is closed", recorder.isRecording)
        return viewModel
    }

    private fun TestScope.speakingOn(sentence: String): LessonsTextViewModel {
        val viewModel: LessonsTextViewModel = openOn(sentence)
        send(viewModel, LessonsTextIntent.ListenTapped)
        voice.startSounding()
        runCurrent()
        assertTrue("the voice is silent", voice.isSpeaking)
        return viewModel
    }

    private fun TestScope.askingOn(sentence: String): LessonsTextViewModel {
        recorder.allow(isAllowed = false)
        val viewModel: LessonsTextViewModel = openOn(sentence)
        send(viewModel, LessonsTextIntent.RecordTapped)
        return viewModel
    }

    private fun TestScope.refusedOn(sentence: String): LessonsTextViewModel {
        val viewModel: LessonsTextViewModel = askingOn(sentence)
        send(viewModel, LessonsTextIntent.RecordAnswered(isGranted = false))
        return viewModel
    }

    private fun TestScope.send(viewModel: LessonsTextViewModel, intent: LessonsTextIntent) {
        viewModel.onIntent(intent)
        runCurrent()
    }

    private fun readingOf(viewModel: LessonsTextViewModel): LessonsTextUiState.Reading =
        viewModel.state.value as LessonsTextUiState.Reading

    private fun voiceOf(viewModel: LessonsTextViewModel): VoiceControlsState =
        checkNotNull(readingOf(viewModel).open) { "no sentence is open" }.voice
}
