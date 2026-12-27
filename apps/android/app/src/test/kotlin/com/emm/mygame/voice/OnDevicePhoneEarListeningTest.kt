package com.emm.mygame.voice

import android.app.Application
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import com.emm.mygame.core.model.voice.EarClosing
import com.emm.mygame.core.model.voice.Hearing
import com.emm.mygame.core.testing.FakePhoneVoice
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.shadows.ShadowSpeechRecognizer

@RunWith(RobolectricTestRunner::class)
class OnDevicePhoneEarListeningTest {

    private val application: Application = RuntimeEnvironment.getApplication()

    private val voice: FakePhoneVoice = FakePhoneVoice(canSpeak = true)

    private val heard: MutableList<Hearing> = mutableListOf()

    @Before
    fun shipARecognizer() {
        ShadowSpeechRecognizer.setIsOnDeviceRecognitionAvailable(true)
    }

    private fun TestScope.listening(): Job {
        val ear = OnDevicePhoneEar(
            context = application,
            voice = voice,
            hold = MicrophoneHold(),
            dispatcher = UnconfinedTestDispatcher(testScheduler),
        )
        val listening: Job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            ear.listen(longest = 25.seconds).toList(heard)
        }
        idleMain()
        return listening
    }

    private fun speakADanaLine() {
        voice.say(listOf("What happened?"))
        voice.startSounding()
    }

    @Test
    fun `listens for American English and asks for the words as they are heard`() = runTest {
        listening()

        val asked: Intent? = latestRecognizer()?.lastRecognizerIntent
        assertEquals(
            listOf("en-US", true),
            listOf(
                asked?.getStringExtra(RecognizerIntent.EXTRA_LANGUAGE),
                asked?.getBooleanExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false),
            ),
        )
    }

    @Test
    fun `tells the words as they are heard`() = runTest {
        listening()
        latestRecognizer()?.triggerOnPartialResults(resultsOf("something"))
        latestRecognizer()?.triggerOnPartialResults(resultsOf("something came"))
        runCurrent()

        assertEquals(listOf(Hearing.WordsSoFar("something"), Hearing.WordsSoFar("something came")), heard)
    }

    @Test
    fun `tells no words where the recognizer heard none yet`() = runTest {
        listening()
        latestRecognizer()?.triggerOnPartialResults(resultsOf(""))
        latestRecognizer()?.triggerOnPartialResults(Bundle())
        latestRecognizer()?.triggerOnPartialResults(resultsOf("something"))
        runCurrent()

        assertEquals(listOf(Hearing.WordsSoFar("something")), heard)
    }

    @Test
    fun `closes on silence after the last words`() = runTest {
        listening()
        latestRecognizer()?.triggerOnResults(resultsOf("something came up"))
        runCurrent()

        assertEquals(listOf(Hearing.WordsSoFar("something came up"), closed(EarClosing.HeardSilence)), heard)
    }

    @Test
    fun `closes on silence where nothing was said`() = runTest {
        listening()
        latestRecognizer()?.triggerOnError(SpeechRecognizer.ERROR_SPEECH_TIMEOUT)
        runCurrent()

        assertEquals(listOf(closed(EarClosing.HeardSilence)), heard)
    }

    @Test
    fun `closes on silence where no word was made out`() = runTest {
        listening()
        latestRecognizer()?.triggerOnError(SpeechRecognizer.ERROR_NO_MATCH)
        runCurrent()

        assertEquals(listOf(closed(EarClosing.HeardSilence)), heard)
    }

    @Test
    fun `tells a failure apart from silence`() = runTest {
        listening()
        latestRecognizer()?.triggerOnError(SpeechRecognizer.ERROR_AUDIO)
        runCurrent()

        assertEquals(listOf(closed(EarClosing.Failed)), heard)
    }

    @Test
    fun `the attempt tells that English is not installed`() = runTest {
        listening()
        latestRecognizer()?.triggerOnError(SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE)
        runCurrent()

        assertEquals(listOf(closed(EarClosing.NoEnglish)), heard)
    }

    @Test
    fun `the attempt tells that the recognizer has no English at all`() = runTest {
        listening()
        latestRecognizer()?.triggerOnError(SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED)
        runCurrent()

        assertEquals(listOf(closed(EarClosing.NoEnglish)), heard)
    }

    @Test
    fun `tells the end of its time apart from silence, after the last words`() = runTest {
        listening()
        advanceTimeBy(25.seconds)
        runCurrent()
        latestRecognizer()?.triggerOnResults(resultsOf("something came up"))
        runCurrent()

        assertEquals(listOf(Hearing.WordsSoFar("something came up"), closed(EarClosing.TimeEnded)), heard)
    }

    @Test
    fun `its time ends where the recognizer never tells the last words`() = runTest {
        listening()
        advanceTimeBy(1.minutes)

        assertEquals(listOf(closed(EarClosing.TimeEnded)), heard)
    }

    @Test
    fun `fails and opens nothing where the phone ships no recognizer`() = runTest {
        ShadowSpeechRecognizer.setIsOnDeviceRecognitionAvailable(false)
        listening()

        assertEquals(listOf(closed(EarClosing.Failed)), heard)
        assertNull(latestRecognizer())
    }

    @Test
    fun `leaves no recognizer open once it closed`() = runTest {
        listening()
        latestRecognizer()?.triggerOnResults(resultsOf("something came up"))
        idleMain()

        assertTrue(latestRecognizer()?.isDestroyed == true)
    }

    @Test
    fun `leaves no recognizer open once nobody listens to it`() = runTest {
        listening().cancel()
        idleMain()

        assertTrue(latestRecognizer()?.isDestroyed == true)
    }

    @Test
    fun `never opens while the phone's voice speaks`() = runTest {
        speakADanaLine()
        listening()

        assertNull(latestRecognizer())
    }

    @Test
    fun `opens once the phone's voice ends`() = runTest {
        speakADanaLine()
        listening()
        voice.finish()
        idleMain()

        assertNotNull(latestRecognizer()?.lastRecognizerIntent)
    }

    @Test
    fun `closes the recognizer when the phone's voice starts`() = runTest {
        listening()
        speakADanaLine()
        idleMain()

        assertTrue(latestRecognizer()?.isDestroyed == true)
    }
}

private fun closed(cause: EarClosing): Hearing = Hearing.Closed(cause)

private fun resultsOf(words: String): Bundle = Bundle().apply {
    putStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION, arrayListOf(words))
}
