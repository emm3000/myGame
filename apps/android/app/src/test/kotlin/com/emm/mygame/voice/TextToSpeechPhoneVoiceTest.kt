package com.emm.mygame.voice

import android.app.Application
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import com.emm.mygame.core.model.voice.PhoneSound
import java.time.Duration
import java.util.Locale
import kotlin.concurrent.thread
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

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

    private val engines: MutableList<FakeEngine> = mutableListOf()

    private fun phoneVoiceOf(
        vararg voices: Voice,
        voiceAnswer: Int = TextToSpeech.SUCCESS,
        speakAnswer: Int = TextToSpeech.SUCCESS,
    ): TextToSpeechPhoneVoice = TextToSpeechPhoneVoice(
        newEngine = { onStarted: TextToSpeech.OnInitListener ->
            FakeEngine(application, onStarted, voices.toSet(), voiceAnswer, speakAnswer).also(engines::add)
        },
        handler = Handler(Looper.getMainLooper()),
    )

    private fun sayingHome(): TextToSpeechPhoneVoice {
        val voice: TextToSpeechPhoneVoice = phoneVoiceOf(offlineUsVoice)
        engines.single().start(TextToSpeech.SUCCESS)
        voice.say(homeLines)
        return voice
    }

    private fun tell(event: UtteranceProgressListener.() -> Unit) {
        tellOffMainThread(event)
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun tellOffMainThread(event: UtteranceProgressListener.() -> Unit) {
        thread { engines.single().listener?.event() }.join()
    }

    private fun idOf(request: Int, line: Int): String = engines.single().ids[request * homeLines.size + line]

    @Test
    fun `blocks Listen when the engine fails to start`() {
        val voice: TextToSpeechPhoneVoice = phoneVoiceOf()

        engines.single().start(TextToSpeech.ERROR)

        assertFalse("Listen is not blocked", voice.canSpeak.value)
    }

    @Test
    fun `blocks Listen when the engine does not start within five seconds`() {
        val voice: TextToSpeechPhoneVoice = phoneVoiceOf()

        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(5))

        assertFalse("Listen is not blocked", voice.canSpeak.value)
    }

    @Test
    fun `blocks Listen when no installed offline US English voice exists`() {
        val voice: TextToSpeechPhoneVoice = phoneVoiceOf(networkUsVoice, offlineUkVoice, uninstalledUsVoice)

        engines.single().start(TextToSpeech.SUCCESS)

        assertFalse("Listen is not blocked", voice.canSpeak.value)
    }

    @Test
    fun `blocks Listen when the engine refuses the offline US English voice`() {
        val voice: TextToSpeechPhoneVoice = phoneVoiceOf(offlineUsVoice, voiceAnswer = TextToSpeech.ERROR)

        engines.single().start(TextToSpeech.SUCCESS)

        assertFalse("Listen is not blocked", voice.canSpeak.value)
    }

    @Test
    fun `says a line asked before the engine starts once it does`() {
        val voice: TextToSpeechPhoneVoice = phoneVoiceOf(offlineUsVoice)

        voice.say(homeLines)
        engines.single().start(TextToSpeech.SUCCESS)

        assertEquals(homeLines, engines.single().spoken)
    }

    @Test
    fun `a sound that is still the latest stops the engine`() {
        val voice: TextToSpeechPhoneVoice = sayingHome()
        val latest: PhoneSound = voice.say(homeLines)

        latest.stopIfLatest()

        assertEquals(emptyList<String>(), engines.single().spoken)
    }

    @Test
    fun `a sound another one followed leaves the engine speaking`() {
        val voice: TextToSpeechPhoneVoice = phoneVoiceOf(offlineUsVoice)
        engines.single().start(TextToSpeech.SUCCESS)
        val earlier: PhoneSound = voice.say(homeLines)
        voice.say(homeLines)

        earlier.stopIfLatest()

        assertEquals(homeLines, engines.single().spoken)
    }

    @Test
    fun `says each line in turn in the offline US English voice`() {
        val voice: TextToSpeechPhoneVoice = phoneVoiceOf(networkUsVoice, offlineUkVoice, offlineUsVoice)
        engines.single().start(TextToSpeech.SUCCESS)

        voice.say(homeLines)

        assertEquals(
            listOf(offlineUsVoice, homeLines),
            listOf(engines.single().pickedVoice, engines.single().spoken),
        )
    }

    @Test
    fun `leaves Listen ready while the engine is still starting`() {
        val voice: TextToSpeechPhoneVoice = phoneVoiceOf(offlineUsVoice)

        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(4_900))

        assertTrue("Listen is blocked", voice.canSpeak.value)
    }

    @Test
    fun `leaves Listen ready five seconds after the engine started`() {
        val voice: TextToSpeechPhoneVoice = phoneVoiceOf(offlineUsVoice)
        engines.single().start(TextToSpeech.SUCCESS)

        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(5))

        assertTrue("Listen is blocked", voice.canSpeak.value)
    }

    @Test
    fun `unblocks Listen when the engine starts after five seconds`() {
        val voice: TextToSpeechPhoneVoice = phoneVoiceOf(offlineUsVoice)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(6))

        engines.single().start(TextToSpeech.SUCCESS)

        assertTrue("Listen is blocked", voice.canSpeak.value)
    }

    @Test
    fun `drops a line asked before five seconds ran out when the engine starts after them`() {
        val voice: TextToSpeechPhoneVoice = phoneVoiceOf(offlineUsVoice)
        voice.say(homeLines)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(6))

        engines.single().start(TextToSpeech.SUCCESS)

        assertEquals(emptyList<String>(), engines.single().spoken)
    }

    @Test
    fun `stopping silences the engine`() {
        val voice: TextToSpeechPhoneVoice = phoneVoiceOf(offlineUsVoice)
        engines.single().start(TextToSpeech.SUCCESS)
        voice.say(homeLines)

        voice.stop()

        assertEquals(emptyList<String>(), engines.single().spoken)
    }

    @Test
    fun `stopping drops a line still waiting for the engine to start`() {
        val voice: TextToSpeechPhoneVoice = phoneVoiceOf(offlineUsVoice)
        voice.say(homeLines)

        voice.stop()
        engines.single().start(TextToSpeech.SUCCESS)

        assertEquals(emptyList<String>(), engines.single().spoken)
    }

    @Test
    fun `says nothing while Listen is blocked`() {
        val voice: TextToSpeechPhoneVoice = phoneVoiceOf(networkUsVoice)
        engines.single().start(TextToSpeech.SUCCESS)

        voice.say(homeLines)

        assertEquals(emptyList<String>(), engines.single().spoken)
    }

    @Test
    fun `is saying from the ask to the end of the last line`() {
        val voice: TextToSpeechPhoneVoice = phoneVoiceOf(offlineUsVoice)
        voice.say(homeLines)
        val whileStarting: Boolean = voice.isSaying.value
        engines.single().start(TextToSpeech.SUCCESS)
        tell { onStart(idOf(request = 0, line = 0)) }
        tell { onDone(idOf(request = 0, line = 0)) }
        val betweenLines: Boolean = voice.isSaying.value

        tell { onStart(idOf(request = 0, line = 1)) }
        tell { onDone(idOf(request = 0, line = 1)) }

        assertEquals(listOf(true, true, false), listOf(whileStarting, betweenLines, voice.isSaying.value))
    }

    @Test
    fun `is no longer saying once the last line fails before it starts`() {
        val voice: TextToSpeechPhoneVoice = sayingHome()
        val whileAsked: Boolean = voice.isSaying.value

        tell { onError(idOf(request = 0, line = 1), TextToSpeech.ERROR_SYNTHESIS) }

        assertEquals(listOf(true, false), listOf(whileAsked, voice.isSaying.value))
    }

    @Test
    fun `is no longer saying once the engine does not start in time`() {
        val voice: TextToSpeechPhoneVoice = phoneVoiceOf(offlineUsVoice)
        voice.say(homeLines)
        val whileStarting: Boolean = voice.isSaying.value

        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(5))

        assertEquals(listOf(true, false), listOf(whileStarting, voice.isSaying.value))
    }

    @Test
    fun `is no longer saying once it is stopped`() {
        val voice: TextToSpeechPhoneVoice = sayingHome()
        val whileAsked: Boolean = voice.isSaying.value

        voice.stop()

        assertEquals(listOf(true, false), listOf(whileAsked, voice.isSaying.value))
    }

    @Test
    fun `is not saying a line the engine refuses`() {
        val voice: TextToSpeechPhoneVoice = phoneVoiceOf(offlineUsVoice, speakAnswer = TextToSpeech.ERROR)
        engines.single().start(TextToSpeech.SUCCESS)

        voice.say(homeLines)

        assertFalse("still saying", voice.isSaying.value)
    }

    @Test
    fun `has said all once the last line ends`() {
        val voice: TextToSpeechPhoneVoice = sayingHome()
        tell { onDone(idOf(request = 0, line = 0)) }
        val betweenLines: Boolean = voice.hasSaidAll

        tell { onDone(idOf(request = 0, line = 1)) }

        assertEquals(listOf(false, true), listOf(betweenLines, voice.hasSaidAll))
    }

    @Test
    fun `has not said all when a line fails after it starts`() {
        val voice: TextToSpeechPhoneVoice = sayingHome()
        tell { onDone(idOf(request = 0, line = 0)) }
        tell { onStart(idOf(request = 0, line = 1)) }

        tell { onError(idOf(request = 0, line = 1), TextToSpeech.ERROR_SYNTHESIS) }

        assertFalse("a line cut short counts as said", voice.hasSaidAll)
    }

    @Test
    fun `has not said all of a new request until it ends`() {
        val voice: TextToSpeechPhoneVoice = sayingHome()
        tell { onDone(idOf(request = 0, line = 0)) }
        tell { onDone(idOf(request = 0, line = 1)) }

        voice.say(homeLines)

        assertFalse("the earlier request answers for the new one", voice.hasSaidAll)
    }

    @Test
    fun `is quiet until a line starts`() {
        val voice: TextToSpeechPhoneVoice = sayingHome()

        assertFalse("the mark is on before the sound", voice.isSounding.value)
    }

    @Test
    fun `the first line's start turns the mark on`() {
        val voice: TextToSpeechPhoneVoice = sayingHome()

        tell { onStart(idOf(request = 0, line = 0)) }

        assertTrue("the mark is off", voice.isSounding.value)
    }

    @Test
    fun `the last line's start turns the mark on when the first failed`() {
        val voice: TextToSpeechPhoneVoice = sayingHome()
        tell { onError(idOf(request = 0, line = 0), TextToSpeech.ERROR_SYNTHESIS) }

        tell { onStart(idOf(request = 0, line = 1)) }

        assertTrue("the mark is off", voice.isSounding.value)
    }

    @Test
    fun `the first line's end leaves the mark on`() {
        val voice: TextToSpeechPhoneVoice = sayingHome()
        tell { onStart(idOf(request = 0, line = 0)) }

        tell { onDone(idOf(request = 0, line = 0)) }

        assertTrue("the mark is off", voice.isSounding.value)
    }

    @Test
    fun `the last line's end turns the mark off`() {
        val voice: TextToSpeechPhoneVoice = sayingHome()
        tell { onStart(idOf(request = 0, line = 1)) }

        tell { onDone(idOf(request = 0, line = 1)) }

        assertFalse("the mark is on", voice.isSounding.value)
    }

    @Test
    fun `an error of the first line turns the mark off`() {
        val voice: TextToSpeechPhoneVoice = sayingHome()
        tell { onStart(idOf(request = 0, line = 0)) }

        tell { onError(idOf(request = 0, line = 0), TextToSpeech.ERROR_SYNTHESIS) }

        assertFalse("the mark is on", voice.isSounding.value)
    }

    @Test
    fun `stopping turns the mark off at once`() {
        val voice: TextToSpeechPhoneVoice = sayingHome()
        tell { onStart(idOf(request = 0, line = 0)) }

        voice.stop()

        assertFalse("the mark is on", voice.isSounding.value)
    }

    @Test
    fun `a line that starts after the stop leaves the mark off`() {
        val voice: TextToSpeechPhoneVoice = sayingHome()
        voice.stop()

        tell { onStart(idOf(request = 0, line = 0)) }

        assertFalse("the mark is on", voice.isSounding.value)
    }

    @Test
    fun `a start of an earlier request leaves the mark off`() {
        val voice: TextToSpeechPhoneVoice = sayingHome()
        voice.say(homeLines)

        tell { onStart(idOf(request = 0, line = 0)) }

        assertFalse("the mark is on", voice.isSounding.value)
    }

    @Test
    fun `an end of an earlier request leaves the mark on`() {
        val voice: TextToSpeechPhoneVoice = sayingHome()
        voice.say(homeLines)
        tell { onStart(idOf(request = 1, line = 0)) }

        tell { onDone(idOf(request = 0, line = 1)) }

        assertTrue("the mark is off", voice.isSounding.value)
    }

    @Test
    fun `an error of an earlier request leaves the mark on`() {
        val voice: TextToSpeechPhoneVoice = sayingHome()
        voice.say(homeLines)
        tell { onStart(idOf(request = 1, line = 0)) }

        tell { onError(idOf(request = 0, line = 0), TextToSpeech.ERROR_SYNTHESIS) }

        assertTrue("the mark is off", voice.isSounding.value)
    }

    @Test
    fun `a flush by another app turns the mark off`() {
        val voice: TextToSpeechPhoneVoice = sayingHome()
        tell { onStart(idOf(request = 0, line = 0)) }

        tell { onStop(idOf(request = 0, line = 0), true) }

        assertFalse("the mark is on", voice.isSounding.value)
    }

    @Test
    fun `a late stop of an earlier request leaves the mark on`() {
        val voice: TextToSpeechPhoneVoice = sayingHome()
        voice.say(homeLines)
        tell { onStart(idOf(request = 1, line = 0)) }

        tell { onStop(idOf(request = 0, line = 0), true) }

        assertTrue("the mark is off", voice.isSounding.value)
    }

    @Test
    fun `gives every line of every request its own id`() {
        val voice: TextToSpeechPhoneVoice = sayingHome()

        voice.say(homeLines)

        assertEquals(4, engines.single().ids.toSet().size)
    }

    @Test
    fun `a line's start reaches the mark on the main thread`() {
        val voice: TextToSpeechPhoneVoice = sayingHome()

        tellOffMainThread { onStart(idOf(request = 0, line = 0)) }
        val isSoundingBeforeMain: Boolean = voice.isSounding.value
        shadowOf(Looper.getMainLooper()).idle()

        assertEquals(listOf(false, true), listOf(isSoundingBeforeMain, voice.isSounding.value))
    }
}

private fun voiceOf(
    name: String,
    locale: Locale,
    isNetworkConnectionRequired: Boolean,
    features: Set<String> = emptySet(),
): Voice = Voice(name, locale, Voice.QUALITY_NORMAL, Voice.LATENCY_NORMAL, isNetworkConnectionRequired, features)

private class FakeEngine(
    application: Application,
    private val onStarted: TextToSpeech.OnInitListener,
    private val installedVoices: Set<Voice>,
    private val voiceAnswer: Int,
    private val speakAnswer: Int,
) : TextToSpeech(application, {}) {

    private val _spoken: MutableList<String> = mutableListOf()

    val spoken: List<String>
        get() = _spoken.toList()

    private val _ids: MutableList<String> = mutableListOf()

    val ids: List<String>
        get() = _ids.toList()

    var listener: UtteranceProgressListener? = null
        private set

    var pickedVoice: Voice? = null
        private set

    fun start(status: Int) {
        onStarted.onInit(status)
    }

    override fun getVoices(): Set<Voice> = installedVoices

    override fun setVoice(voice: Voice): Int {
        pickedVoice = voice
        return voiceAnswer
    }

    override fun speak(text: CharSequence, queueMode: Int, params: Bundle?, utteranceId: String?): Int {
        if (queueMode == QUEUE_FLUSH) _spoken.clear()
        _spoken += text.toString()
        _ids += utteranceId.orEmpty()
        return speakAnswer
    }

    override fun setOnUtteranceProgressListener(listener: UtteranceProgressListener?): Int {
        this.listener = listener
        return SUCCESS
    }

    override fun stop(): Int {
        _spoken.clear()
        return SUCCESS
    }
}
