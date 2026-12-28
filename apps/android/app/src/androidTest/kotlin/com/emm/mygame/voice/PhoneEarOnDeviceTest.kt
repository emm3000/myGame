package com.emm.mygame.voice

import android.app.Instrumentation
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.speech.SpeechRecognizer
import androidx.test.platform.app.InstrumentationRegistry
import com.emm.mygame.core.model.voice.Hearing
import com.emm.mygame.core.model.voice.PhoneEar
import com.emm.mygame.core.model.voice.PhoneSound
import com.emm.mygame.core.model.voice.PhoneVoice
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneEarOnDeviceTest {

    private val instrumentation: Instrumentation = InstrumentationRegistry.getInstrumentation()

    private val context: Context = instrumentation.targetContext.applicationContext

    private val ear: PhoneEar = OnDevicePhoneEar(
        context = context,
        voice = SilentPhoneVoice,
        hold = MicrophoneHold(),
        dispatcher = Dispatchers.Main.immediate,
    )

    @Test
    fun tellsWhatThePhoneHearsAndOpensTheEarOnce() {
        print("Android ${Build.VERSION.RELEASE}, API ${Build.VERSION.SDK_INT}, ${Build.MANUFACTURER} ${Build.MODEL}")
        print("on-device recognizer: ${if (hasOnDeviceRecognizer()) "there" else "missing"}")
        val heard: List<Hearing> = runBlocking {
            print("en-US: ${ear.support()}")
            print("The ear opens now: listen for a beep and say one sentence in English.")
            withTimeout(longestWait) { ear.listen(longestListening).toList() }
        }
        heard.forEach { hearing: Hearing -> print("ear: $hearing") }
        assertTrue("the ear never closed", heard.lastOrNull() is Hearing.Closed)
    }

    private fun hasOnDeviceRecognizer(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && SpeechRecognizer.isOnDeviceRecognitionAvailable(context)

    private fun print(line: String) {
        val status = Bundle()
        status.putString(Instrumentation.REPORT_KEY_STREAMRESULT, "\n$line")
        instrumentation.sendStatus(0, status)
    }
}

private object SilentPhoneVoice : PhoneVoice {

    override val canSpeak: StateFlow<Boolean> = MutableStateFlow(false)

    override val isSounding: StateFlow<Boolean> = MutableStateFlow(false)

    override val isSaying: StateFlow<Boolean> = MutableStateFlow(false)

    override val hasSaidAll: Boolean = false

    override fun say(lines: List<String>): PhoneSound = PhoneSound {}

    override fun stop() = Unit
}

private val longestListening: Duration = 10.seconds

private val longestWait: Duration = 30.seconds
