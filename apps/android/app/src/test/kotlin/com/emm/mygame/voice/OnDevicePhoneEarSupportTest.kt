package com.emm.mygame.voice

import android.app.Application
import android.content.Context
import android.speech.RecognitionSupport
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import com.emm.mygame.core.model.voice.EarSupport
import com.emm.mygame.core.testing.FakePhoneVoice
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowSpeechRecognizer

@RunWith(RobolectricTestRunner::class)
class OnDevicePhoneEarSupportTest {

    private val application: Application = RuntimeEnvironment.getApplication()

    private fun TestScope.phoneEar(
        hasRecognizer: Boolean = true,
        context: Context = application,
    ): OnDevicePhoneEar {
        ShadowSpeechRecognizer.setIsOnDeviceRecognitionAvailable(hasRecognizer)
        return OnDevicePhoneEar(
            context = context,
            voice = FakePhoneVoice(canSpeak = true),
            hold = MicrophoneHold(),
            dispatcher = UnconfinedTestDispatcher(testScheduler),
        )
    }

    private fun TestScope.askedSupport(): Deferred<EarSupport> {
        val ear: OnDevicePhoneEar = phoneEar()
        return backgroundScope.async(start = CoroutineStart.UNDISPATCHED) { ear.support() }
    }

    private suspend fun TestScope.supportTold(support: RecognitionSupport): EarSupport {
        val asked: Deferred<EarSupport> = askedSupport()
        latestRecognizer()?.triggerSupportResult(support)
        return asked.await()
    }

    @Test
    fun `hears English aloud where the recognizer holds en-US`() = runTest {
        val installed: RecognitionSupport = RecognitionSupport.Builder().addInstalledOnDeviceLanguage("en-US").build()

        assertEquals(EarSupport.HearsEnglish, supportTold(installed))
    }

    @Test
    fun `English can be downloaded where the recognizer lacks en-US and supports it`() = runTest {
        val supported: RecognitionSupport = RecognitionSupport.Builder()
            .addInstalledOnDeviceLanguage("es-US")
            .addSupportedOnDeviceLanguage("en-US")
            .build()

        assertEquals(EarSupport.EnglishCanBeDownloaded, supportTold(supported))
    }

    @Test
    fun `English on its way can still be asked for`() = runTest {
        val pending: RecognitionSupport = RecognitionSupport.Builder().addPendingOnDeviceLanguage("en-US").build()

        assertEquals(EarSupport.EnglishCanBeDownloaded, supportTold(pending))
    }

    @Test
    @Config(sdk = [31])
    fun `only the attempt tells on Android 12`() = runTest {
        assertEquals(EarSupport.OnlyAttemptTells, phoneEar(context = Android12WithRecognizer(application)).support())
    }

    @Test
    fun `only the attempt tells where the recognizer cannot say what it holds`() = runTest {
        val asked: Deferred<EarSupport> = askedSupport()
        latestRecognizer()?.triggerSupportError(SpeechRecognizer.ERROR_CANNOT_CHECK_SUPPORT)

        assertEquals(EarSupport.OnlyAttemptTells, asked.await())
    }

    @Test
    fun `only the attempt tells where the recognizer never answers`() = runTest {
        val asked: Deferred<EarSupport> = askedSupport()
        advanceTimeBy(1.minutes)

        assertEquals(EarSupport.OnlyAttemptTells, asked.await())
    }

    @Test
    fun `there is no recognizer where the phone ships none`() = runTest {
        assertEquals(EarSupport.NoRecognizer, phoneEar(hasRecognizer = false).support())
    }

    @Test
    fun `a recognizer that can never hear en-US is no recognizer`() = runTest {
        val spanishAlone: RecognitionSupport = RecognitionSupport.Builder()
            .addInstalledOnDeviceLanguage("es-US")
            .build()

        assertEquals(EarSupport.NoRecognizer, supportTold(spanishAlone))
    }

    @Test
    @Config(sdk = [30])
    fun `there is no recognizer before Android 12`() = runTest {
        assertEquals(EarSupport.NoRecognizer, phoneEar().support())
    }

    @Test
    fun `leaves no recognizer open once it told`() = runTest {
        supportTold(RecognitionSupport.Builder().addInstalledOnDeviceLanguage("en-US").build())
        idleMain()

        assertTrue(latestRecognizer()?.isDestroyed == true)
    }

    @Test
    fun `asks Android to download en-US`() = runTest {
        phoneEar().askForEnglish()

        assertEquals(
            "en-US",
            latestRecognizer()?.latestModelDownloadIntent?.getStringExtra(RecognizerIntent.EXTRA_LANGUAGE),
        )
    }

    @Test
    fun `keeps the recognizer open while the ask for a download leaves`() = runTest {
        val ear: OnDevicePhoneEar = phoneEar()
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { ear.askForEnglish() }
        idleMain()

        assertFalse(latestRecognizer()?.isDestroyed ?: true)
    }

    @Test
    fun `asks for no download where the phone ships no recognizer`() = runTest {
        phoneEar(hasRecognizer = false).askForEnglish()

        assertNull(latestRecognizer())
    }
}
