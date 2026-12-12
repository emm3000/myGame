package com.emm.mygame.feature.today

import app.cash.turbine.test
import com.emm.mygame.core.model.learning.FrameSpan
import com.emm.mygame.core.model.learning.KeepGoingResult
import com.emm.mygame.core.model.learning.KeepGoingSpan
import com.emm.mygame.core.model.learning.KeepGoingWord
import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.model.learning.overview.LearnerNextStep
import com.emm.mygame.core.model.learning.overview.LearnerReadResult
import com.emm.mygame.core.model.town.TownReadResult
import com.emm.mygame.core.testing.FakeKeepGoingRepository
import com.emm.mygame.core.testing.FakeLearnerRepository
import com.emm.mygame.core.testing.FakePhoneRecorder
import com.emm.mygame.core.testing.FakePhoneVoice
import com.emm.mygame.core.testing.FakeReportRepository
import com.emm.mygame.core.testing.FakeTownRepository
import com.emm.mygame.core.testing.MainDispatcherRule
import com.emm.mygame.core.ui.ReadingSpan
import com.emm.mygame.core.ui.voice.VoiceControlsState
import com.emm.mygame.core.ui.voice.VoiceControlsState.Recorder
import com.emm.mygame.core.ui.voice.VoiceControlsState.Sounding
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class TodaySentenceVoiceViewModelTest {

    @get:Rule
    val mainDispatcher: MainDispatcherRule = MainDispatcherRule()

    private val learner: FakeLearnerRepository = FakeLearnerRepository()

    private val towns: FakeTownRepository = FakeTownRepository()

    private val frames: FakeKeepGoingRepository = FakeKeepGoingRepository()

    private val voice: FakePhoneVoice = FakePhoneVoice(canSpeak = true)

    private val recorder: FakePhoneRecorder = FakePhoneRecorder(isAllowed = true)

    @Test
    fun `nothing is open when Today first shows the list`() = runTest {
        assertNull(framesOf(listing(RIVER, HOME)).open)
    }

    @Test
    fun `Say it opens its sentence`() = runTest {
        val viewModel: TodayViewModel = listing(RIVER, HOME)

        send(viewModel, TodayIntent.SayTapped(HOME))

        assertEquals(1, framesOf(viewModel).openIndex)
    }

    @Test
    fun `opening a sentence plays no sound`() = runTest {
        recorder.holdTake(RIVER)

        openOn(RIVER)

        assertEquals(emptyList<List<String>>() to emptyList<Int>(), voice.said to recorder.played)
    }

    @Test
    fun `a second tap on Say it closes the sentence`() = runTest {
        val viewModel: TodayViewModel = openOn(RIVER)

        send(viewModel, TodayIntent.SayTapped(RIVER))

        assertNull(framesOf(viewModel).open)
    }

    @Test
    fun `closing the sentence keeps its running take`() = runTest {
        val viewModel: TodayViewModel = recordingOn(RIVER)

        send(viewModel, TodayIntent.SayTapped(RIVER))

        assertEquals(false to setOf(RIVER), recorder.isRecording to recorder.heldFrames)
    }

    @Test
    fun `opening a second sentence closes the first`() = runTest {
        val viewModel: TodayViewModel = openOn(RIVER)

        send(viewModel, TodayIntent.SayTapped(HOME))

        assertEquals(HOME, framesOf(viewModel).open?.text)
    }

    @Test
    fun `opening a second sentence keeps the first one's running take`() = runTest {
        val viewModel: TodayViewModel = recordingOn(RIVER)

        send(viewModel, TodayIntent.SayTapped(HOME))

        assertEquals(
            listOf(false, setOf(RIVER), Recorder.Ready, false),
            listOf(recorder.isRecording, recorder.heldFrames, voiceOf(viewModel).recorder, voiceOf(viewModel).hasTake),
        )
    }

    @Test
    fun `opening a second sentence stops the voice and clears its mark`() = runTest {
        val viewModel: TodayViewModel = speakingOn(RIVER)

        send(viewModel, TodayIntent.SayTapped(HOME))

        assertEquals(listOf(false, null), listOf(voice.isSpeaking, voiceOf(viewModel).sounding))
    }

    @Test
    fun `opening a second sentence stops the take that plays`() = runTest {
        recorder.holdTake(RIVER)
        val viewModel: TodayViewModel = openOn(RIVER)
        send(viewModel, TodayIntent.PlayTakeTapped)

        send(viewModel, TodayIntent.SayTapped(HOME))

        assertFalse("the take still plays", recorder.isPlaying)
    }

    @Test
    fun `Play yours during a take plays the new take`() = runTest {
        recorder.holdTake(RIVER)
        val viewModel: TodayViewModel = recordingOn(RIVER)

        send(viewModel, TodayIntent.PlayTakeTapped)

        assertEquals(listOf(2), recorder.played)
    }

    @Test
    fun `opening a second sentence before the microphone closed drops the take Play yours asked for`() = runTest {
        recorder.holdTake(RIVER)
        val viewModel: TodayViewModel = recordingOn(RIVER)
        recorder.pauseQueue()

        send(viewModel, TodayIntent.PlayTakeTapped)
        send(viewModel, TodayIntent.SayTapped(HOME))
        recorder.resumeQueue()
        runCurrent()

        assertEquals(emptyList<Int>(), recorder.played)
    }

    @Test
    fun `a word tap leaves the open sentence open`() = runTest {
        val viewModel: TodayViewModel = openOn(RIVER)

        send(viewModel, TodayIntent.FrameWordTapped(ReadingSpan(sentence = 1, span = 0)))

        assertEquals(RIVER, framesOf(viewModel).open?.text)
    }

    @Test
    fun `a word tap leaves a running take recording`() = runTest {
        val viewModel: TodayViewModel = recordingOn(RIVER)

        send(viewModel, TodayIntent.FrameWordTapped(ReadingSpan(sentence = 1, span = 0)))

        assertTrue("the take ended", recorder.isRecording)
    }

    @Test
    fun `Listen says the sentence alone`() = runTest {
        speakingOn(RIVER)

        assertEquals(listOf(listOf(RIVER)), voice.said)
    }

    @Test
    fun `a frame recorded at the lesson's word reading offers Play yours`() = runTest {
        recorder.holdTake(RIVER)

        assertTrue("no take is held", voiceOf(openOn(RIVER)).hasTake)
    }

    @Test
    fun `a frame recorded at the lesson while its sentence stayed open offers Play yours on return`() = runTest {
        val viewModel: TodayViewModel = openOn(RIVER)
        send(viewModel, TodayIntent.ScreenHidden)
        recorder.holdTake(RIVER)

        returnTo(viewModel, RIVER, HOME)

        assertTrue("no take is held", voiceOf(viewModel).hasTake)
    }

    @Test
    fun `a reread that lists the open sentence elsewhere keeps it open`() = runTest {
        val viewModel: TodayViewModel = openOn(RIVER)
        send(viewModel, TodayIntent.ScreenHidden)

        returnTo(viewModel, HOME, RIVER)

        assertEquals(RIVER to 1, framesOf(viewModel).open?.text to framesOf(viewModel).openIndex)
    }

    @Test
    fun `a reread without the open sentence leaves nothing open`() = runTest {
        val viewModel: TodayViewModel = openOn(RIVER)
        send(viewModel, TodayIntent.ScreenHidden)

        returnTo(viewModel, HOME)

        assertNull(framesOf(viewModel).open)
    }

    @Test
    fun `a reread without the open sentence keeps its running take`() = runTest {
        val viewModel: TodayViewModel = openOn(RIVER)
        send(viewModel, TodayIntent.ScreenHidden)
        send(viewModel, TodayIntent.ScreenShown)
        send(viewModel, TodayIntent.RecordTapped)

        answerFrames(HOME)

        assertEquals(false to setOf(RIVER), recorder.isRecording to recorder.heldFrames)
    }

    @Test
    fun `a reread that lists the open sentence leaves its take recording`() = runTest {
        val viewModel: TodayViewModel = openOn(RIVER)
        send(viewModel, TodayIntent.ScreenHidden)
        send(viewModel, TodayIntent.ScreenShown)
        send(viewModel, TodayIntent.RecordTapped)

        answerFrames(HOME, RIVER)

        assertTrue("the take ended", recorder.isRecording)
    }

    @Test
    fun `hiding Today keeps the running take`() = runTest {
        val viewModel: TodayViewModel = recordingOn(RIVER)

        send(viewModel, TodayIntent.ScreenHidden)

        assertEquals(false to setOf(RIVER), recorder.isRecording to recorder.heldFrames)
    }

    @Test
    fun `hiding Today stops the voice and clears its mark`() = runTest {
        val viewModel: TodayViewModel = speakingOn(RIVER)

        send(viewModel, TodayIntent.ScreenHidden)

        assertEquals(listOf(false, null), listOf(voice.isSpeaking, voiceOf(viewModel).sounding))
    }

    @Test
    fun `losing Read more keeps the running take`() = runTest {
        recordingOn(RIVER)

        holdLearnerWith(reviewsDue)

        assertEquals(false to setOf(RIVER), recorder.isRecording to recorder.heldFrames)
    }

    @Test
    fun `losing Read more stops the voice`() = runTest {
        speakingOn(RIVER)

        holdLearnerWith(reviewsDue)

        assertFalse("the voice still speaks", voice.isSpeaking)
    }

    @Test
    fun `nothing is open when Read more comes back`() = runTest {
        val viewModel: TodayViewModel = openOn(RIVER)
        holdLearnerWith(reviewsDue)

        holdLearnerWith(caughtUp)

        assertNull(framesOf(viewModel).open)
    }

    @Test
    fun `losing Read more while Today is hidden leaves another screen's voice speaking`() = runTest {
        val viewModel: TodayViewModel = openOn(RIVER)
        send(viewModel, TodayIntent.ScreenHidden)
        voice.say(listOf("home", HOME))

        holdLearnerWith(reviewsDue)

        assertTrue("the voice stopped", voice.isSpeaking)
    }

    @Test
    fun `hiding Today leaves the voice another screen started after Today's`() = runTest {
        val viewModel: TodayViewModel = openOn(RIVER)
        send(viewModel, TodayIntent.ListenTapped)
        voice.say(listOf("home", HOME))

        send(viewModel, TodayIntent.ScreenHidden)

        assertTrue("the voice stopped", voice.isSpeaking)
    }

    @Test
    fun `hiding Today leaves the take another screen started playing after Today's`() = runTest {
        recorder.holdTake(RIVER)
        val viewModel: TodayViewModel = openOn(RIVER)
        send(viewModel, TodayIntent.PlayTakeTapped)
        recorder.play(RIVER)

        send(viewModel, TodayIntent.ScreenHidden)

        assertTrue("the take stopped", recorder.isPlaying)
    }

    @Test
    fun `losing Read more leaves another screen's voice speaking`() = runTest {
        openOn(RIVER)
        voice.say(listOf("home", HOME))

        holdLearnerWith(reviewsDue)

        assertTrue("the voice stopped", voice.isSpeaking)
    }

    @Test
    fun `Record asks for the microphone the phone has not allowed`() = runTest {
        recorder.allow(isAllowed = false)
        val viewModel: TodayViewModel = openOn(RIVER)

        viewModel.effects.test {
            send(viewModel, TodayIntent.RecordTapped)

            assertEquals(TodayEffect.AskToRecord, awaitItem())
        }
    }

    @Test
    fun `a refused microphone stays refused at the next sentence`() = runTest {
        val viewModel: TodayViewModel = refusedOn(RIVER)

        send(viewModel, TodayIntent.SayTapped(HOME))

        assertEquals(Recorder.Denied, voiceOf(viewModel).recorder)
    }

    @Test
    fun `a refusal clears when Today is shown again with the microphone allowed`() = runTest {
        val viewModel: TodayViewModel = refusedOn(RIVER)
        send(viewModel, TodayIntent.ScreenHidden)
        recorder.allow(isAllowed = true)

        returnTo(viewModel, RIVER, HOME)

        assertEquals(Recorder.Ready, voiceOf(viewModel).recorder)
    }

    @Test
    fun `the settings link of a refused microphone opens the phone's settings`() = runTest {
        val viewModel: TodayViewModel = refusedOn(RIVER)

        viewModel.effects.test {
            assertEquals(TodayEffect.AskToRecord, awaitItem())
            send(viewModel, TodayIntent.RecordSettingsTapped)

            assertEquals(TodayEffect.OpenRecordSettings, awaitItem())
        }
    }

    @Test
    fun `a microphone granted while Today is hidden but not left starts the take once it is shown`() = runTest {
        val viewModel: TodayViewModel = askingOn(RIVER)
        send(viewModel, TodayIntent.ScreenHidden)
        recorder.allow(isAllowed = true)
        send(viewModel, TodayIntent.RecordAnswered(isGranted = true))

        send(viewModel, TodayIntent.ScreenShown)

        assertTrue("the microphone is closed", recorder.isRecording)
    }

    @Test
    fun `a microphone granted after the player left Today starts no take on return`() = runTest {
        val viewModel: TodayViewModel = askingOn(RIVER)
        send(viewModel, TodayIntent.ScreenHidden)
        send(viewModel, TodayIntent.ScreenLeft)
        recorder.allow(isAllowed = true)

        send(viewModel, TodayIntent.ScreenShown)

        assertEquals(0, recorder.takeCount)
    }

    @Test
    fun `an answer that reaches Today on return, after the player left it, starts no take`() = runTest {
        val viewModel: TodayViewModel = askingOn(RIVER)
        send(viewModel, TodayIntent.ScreenHidden)
        send(viewModel, TodayIntent.ScreenLeft)
        recorder.allow(isAllowed = true)

        send(viewModel, TodayIntent.RecordAnswered(isGranted = true))
        send(viewModel, TodayIntent.ScreenShown)

        assertEquals(0, recorder.takeCount)
    }

    @Test
    fun `listening, recording and playing ask the api nothing`() = runTest {
        val viewModel: TodayViewModel = openOn(RIVER)
        val readsBefore: Pair<Int, Int> = frames.reads to towns.readCount

        listOf(
            TodayIntent.ListenTapped,
            TodayIntent.RecordTapped,
            TodayIntent.StopTapped,
            TodayIntent.PlayTakeTapped,
        ).forEach { intent: TodayIntent -> send(viewModel, intent) }

        assertEquals(readsBefore, frames.reads to towns.readCount)
    }

    private fun TestScope.listing(vararg sentences: String): TodayViewModel {
        learner.answerRead(LearnerReadResult.Read(newLearner(nextStep = caughtUp)))
        towns.answerRead(TownReadResult.Read(newTown()))
        frames.answerFrames(KeepGoingResult.Read(sentences.map(::wordWith)))
        val viewModel: TodayViewModel =
            todayViewModelOf(learner, towns, FakeReportRepository(), frames, voice = voice, recorder = recorder)
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) {
            try {
                awaitCancellation()
            } finally {
                viewModel.onIntent(TodayIntent.ScreenHidden)
            }
        }
        send(viewModel, TodayIntent.ScreenShown)
        return viewModel
    }

    private fun TestScope.openOn(sentence: String): TodayViewModel {
        val viewModel: TodayViewModel = listing(RIVER, HOME)
        send(viewModel, TodayIntent.SayTapped(sentence))
        return viewModel
    }

    private fun TestScope.recordingOn(sentence: String): TodayViewModel {
        val viewModel: TodayViewModel = openOn(sentence)
        send(viewModel, TodayIntent.RecordTapped)
        assertTrue("the microphone is closed", recorder.isRecording)
        return viewModel
    }

    private fun TestScope.speakingOn(sentence: String): TodayViewModel {
        val viewModel: TodayViewModel = openOn(sentence)
        send(viewModel, TodayIntent.ListenTapped)
        voice.startSounding()
        runCurrent()
        assertEquals(Sounding.Voice, voiceOf(viewModel).sounding)
        return viewModel
    }

    private fun TestScope.askingOn(sentence: String): TodayViewModel {
        recorder.allow(isAllowed = false)
        val viewModel: TodayViewModel = openOn(sentence)
        send(viewModel, TodayIntent.RecordTapped)
        return viewModel
    }

    private fun TestScope.refusedOn(sentence: String): TodayViewModel {
        val viewModel: TodayViewModel = askingOn(sentence)
        send(viewModel, TodayIntent.RecordAnswered(isGranted = false))
        return viewModel
    }

    private fun TestScope.returnTo(viewModel: TodayViewModel, vararg sentences: String) {
        send(viewModel, TodayIntent.ScreenShown)
        answerFrames(*sentences)
    }

    private fun TestScope.answerFrames(vararg sentences: String) {
        frames.answerFrames(KeepGoingResult.Read(sentences.map(::wordWith)))
        runCurrent()
    }

    private fun TestScope.holdLearnerWith(nextStep: LearnerNextStep) {
        learner.hold(newLearner(nextStep = nextStep))
        runCurrent()
    }

    private fun TestScope.send(viewModel: TodayViewModel, intent: TodayIntent) {
        viewModel.onIntent(intent)
        runCurrent()
    }

    private fun framesOf(viewModel: TodayViewModel): TodayUiState.KeepGoing.Frames =
        (viewModel.state.value as TodayUiState.Content).keepGoing as TodayUiState.KeepGoing.Frames

    private fun voiceOf(viewModel: TodayViewModel): VoiceControlsState =
        checkNotNull(framesOf(viewModel).open) { "no sentence is open" }.voice

    private fun wordWith(sentence: String): KeepGoingWord = KeepGoingWord(
        WordId(sentence),
        listOf(
            sentence.split(" ", limit = 2).let { (first: String, rest: String) ->
                listOf(
                    KeepGoingSpan(FrameSpan(text = first, support = null), isReadWord = false),
                    KeepGoingSpan(FrameSpan(text = " $rest", support = null), isReadWord = true),
                )
            },
        ),
    )

    private companion object {
        const val RIVER: String = "I live by the river."
        const val HOME: String = "This is my home."
        val caughtUp: LearnerNextStep = LearnerNextStep.CaughtUp(text = null)
        val reviewsDue: LearnerNextStep = LearnerNextStep.Reviews(count = 4, readFirst = emptyList())
    }
}
