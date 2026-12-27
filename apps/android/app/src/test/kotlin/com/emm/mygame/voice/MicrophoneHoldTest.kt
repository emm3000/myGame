package com.emm.mygame.voice

import android.app.Application
import android.media.MediaRecorder
import android.speech.SpeechRecognizer
import com.emm.mygame.core.model.voice.EarClosing
import com.emm.mygame.core.model.voice.Hearing
import com.emm.mygame.core.model.voice.TakeName
import com.emm.mygame.core.model.voice.TakeStart
import com.emm.mygame.core.testing.FakePhoneVoice
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.shadows.ShadowSpeechRecognizer

@RunWith(RobolectricTestRunner::class)
class MicrophoneHoldTest {

    private val application: Application = RuntimeEnvironment.getApplication()

    private val hold: MicrophoneHold = MicrophoneHold()

    private val recorders: MutableList<MediaRecorder> = mutableListOf()

    private val heard: MutableList<Hearing> = mutableListOf()

    private val frame: TakeName = TakeName.OfFrame("This is my home.")

    @Before
    fun shipARecognizer() {
        ShadowSpeechRecognizer.setIsOnDeviceRecognitionAvailable(true)
    }

    private fun TestScope.recorder(): MediaPhoneRecorder = MediaPhoneRecorder(
        context = application,
        hold = hold,
        newRecorder = { HearingRecorder(application).also(recorders::add) },
        newPlayer = { error("plays nothing") },
        dispatcher = StandardTestDispatcher(testScheduler),
        lengthOf = { 2.seconds },
    )

    private fun TestScope.listening(): Job {
        val ear = OnDevicePhoneEar(
            context = application,
            voice = FakePhoneVoice(canSpeak = true),
            hold = hold,
            dispatcher = UnconfinedTestDispatcher(testScheduler),
        )
        val listening: Job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            ear.listen(longest = 25.seconds).toList(heard)
        }
        idleMain()
        return listening
    }

    private suspend fun MediaPhoneRecorder.recordFrame(): TakeStart = record(frame, longest = 15.seconds, onEnded = {})

    @Test
    fun `no take records while the ear listens`() = runTest {
        listening()

        assertEquals(TakeStart.MicrophoneBusy, recorder().recordFrame())
        assertEquals(emptyList<MediaRecorder>(), recorders)
    }

    @Test
    fun `a take records once the ear closed`() = runTest {
        listening()
        latestRecognizer()?.triggerOnError(SpeechRecognizer.ERROR_NO_MATCH)
        runCurrent()

        assertEquals(TakeStart.Started, recorder().recordFrame())
    }

    @Test
    fun `a take records once nobody listens to the ear`() = runTest {
        listening().cancel()
        runCurrent()

        assertEquals(TakeStart.Started, recorder().recordFrame())
    }

    @Test
    fun `the ear opens no recognizer while a take records`() = runTest {
        recorder().recordFrame()
        listening()

        assertEquals(listOf(Hearing.Closed(EarClosing.Failed)), heard)
        assertNull(latestRecognizer())
    }

    @Test
    fun `the ear opens once a take stopped`() = runTest {
        val recorder: MediaPhoneRecorder = recorder()
        recorder.recordFrame()
        recorder.stop()
        listening()

        assertNotNull(latestRecognizer())
    }

    @Test
    fun `the ear opens once a take was dropped`() = runTest {
        val recorder: MediaPhoneRecorder = recorder()
        recorder.recordFrame()
        recorder.dropTake()
        listening()

        assertNotNull(latestRecognizer())
    }
}
