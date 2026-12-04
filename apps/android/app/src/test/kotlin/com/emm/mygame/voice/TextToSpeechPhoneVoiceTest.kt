package com.emm.mygame.voice

import android.app.Application
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import java.time.Duration
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowTextToSpeech

@RunWith(RobolectricTestRunner::class)
class TextToSpeechPhoneVoiceTest {

    private val application: Application = RuntimeEnvironment.getApplication()

    private val offlineUsVoice: Voice = voiceOf("en-us-x-local", Locale.US, isNetworkConnectionRequired = false)

    private val networkUsVoice: Voice = voiceOf("en-us-x-network", Locale.US, isNetworkConnectionRequired = true)

    private val offlineUkVoice: Voice = voiceOf("en-gb-x-local", Locale.UK, isNetworkConnectionRequired = false)

    private val uninstalledUsVoice: Voice = voiceOf(
        "en-us-x-missing",
        Locale.US,
        isNetworkConnectionRequired = false,
        features = setOf(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED),
    )

    private val homeLines: List<String> = listOf("home", "This is my home.")

    private fun startedVoiceOf(vararg voices: Voice, status: Int = TextToSpeech.SUCCESS): TextToSpeechPhoneVoice {
        voices.forEach(ShadowTextToSpeech::addVoice)
        val voice: TextToSpeechPhoneVoice = TextToSpeechPhoneVoice(application)
        engineShadow().onInitListener.onInit(status)
        return voice
    }

    private fun engineShadow(): ShadowTextToSpeech = shadowOf(ShadowTextToSpeech.getLastTextToSpeechInstance())

    @Test
    fun `says each line in turn in the offline US English voice`() {
        val voice: TextToSpeechPhoneVoice = startedVoiceOf(networkUsVoice, offlineUkVoice, offlineUsVoice)

        voice.say(homeLines)

        assertEquals(
            listOf(offlineUsVoice, homeLines),
            listOf(engineShadow().currentVoice, engineShadow().spokenTextList),
        )
    }

    @Test
    fun `says what was asked before the engine started once it starts`() {
        ShadowTextToSpeech.addVoice(offlineUsVoice)
        val voice: TextToSpeechPhoneVoice = TextToSpeechPhoneVoice(application)

        voice.say(homeLines)
        engineShadow().onInitListener.onInit(TextToSpeech.SUCCESS)

        assertEquals(homeLines, engineShadow().spokenTextList)
    }

    @Test
    fun `cannot speak when the engine fails to start`() {
        val voice: TextToSpeechPhoneVoice = startedVoiceOf(offlineUsVoice, status = TextToSpeech.ERROR)

        assertFalse(voice.canSpeak.value)
    }

    @Test
    fun `cannot speak when the engine has not started within five seconds`() {
        ShadowTextToSpeech.addVoice(offlineUsVoice)
        val voice: TextToSpeechPhoneVoice = TextToSpeechPhoneVoice(application)

        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(5))

        assertFalse(voice.canSpeak.value)
    }

    @Test
    fun `can speak once the engine starts after five seconds`() {
        ShadowTextToSpeech.addVoice(offlineUsVoice)
        val voice: TextToSpeechPhoneVoice = TextToSpeechPhoneVoice(application)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(6))

        engineShadow().onInitListener.onInit(TextToSpeech.SUCCESS)

        assertTrue(voice.canSpeak.value)
    }

    @Test
    fun `drops what was asked before five seconds ran out when the engine starts after them`() {
        ShadowTextToSpeech.addVoice(offlineUsVoice)
        val voice: TextToSpeechPhoneVoice = TextToSpeechPhoneVoice(application)
        voice.say(homeLines)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(6))

        engineShadow().onInitListener.onInit(TextToSpeech.SUCCESS)

        assertEquals(emptyList<String>(), engineShadow().spokenTextList)
    }

    @Test
    fun `can speak while the engine is still starting`() {
        ShadowTextToSpeech.addVoice(offlineUsVoice)
        val voice: TextToSpeechPhoneVoice = TextToSpeechPhoneVoice(application)

        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(4_900))

        assertTrue(voice.canSpeak.value)
    }

    @Test
    fun `cannot speak when every US English voice needs the network`() {
        val voice: TextToSpeechPhoneVoice = startedVoiceOf(networkUsVoice, offlineUkVoice)

        assertFalse(voice.canSpeak.value)
    }

    @Test
    fun `cannot speak when the US English voice is not installed`() {
        val voice: TextToSpeechPhoneVoice = startedVoiceOf(uninstalledUsVoice)

        assertFalse(voice.canSpeak.value)
    }

    @Test
    fun `says nothing when it cannot speak`() {
        val voice: TextToSpeechPhoneVoice = startedVoiceOf(networkUsVoice)

        voice.say(homeLines)

        assertEquals(emptyList<String>(), engineShadow().spokenTextList)
    }
}

private fun voiceOf(
    name: String,
    locale: Locale,
    isNetworkConnectionRequired: Boolean,
    features: Set<String> = emptySet(),
): Voice = Voice(name, locale, Voice.QUALITY_NORMAL, Voice.LATENCY_NORMAL, isNetworkConnectionRequired, features)
