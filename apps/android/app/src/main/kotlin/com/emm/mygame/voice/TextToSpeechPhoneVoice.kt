package com.emm.mygame.voice

import android.os.Handler
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import com.emm.mygame.core.model.voice.PhoneVoice
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

internal class TextToSpeechPhoneVoice(
    newEngine: (TextToSpeech.OnInitListener) -> TextToSpeech,
    handler: Handler,
) : PhoneVoice {

    private val _canSpeak: MutableStateFlow<Boolean> = MutableStateFlow(true)

    override val canSpeak: StateFlow<Boolean> = _canSpeak.asStateFlow()

    private var isStarted: Boolean = false

    private var waitingLines: List<String> = emptyList()

    private val engine: TextToSpeech = newEngine(::onStarted)

    init {
        handler.postDelayed(::giveUpStarting, START_TIMEOUT_MILLIS)
    }

    override fun say(lines: List<String>) {
        if (!_canSpeak.value) return
        if (!isStarted) {
            waitingLines = lines
            return
        }
        speak(lines)
    }

    override fun stop() {
        waitingLines = emptyList()
        engine.stop()
    }

    private fun onStarted(status: Int) {
        val voice: Voice? = if (status == TextToSpeech.SUCCESS) offlineUsEnglishOf(engine.voices.orEmpty()) else null
        if (voice == null || engine.setVoice(voice) != TextToSpeech.SUCCESS) {
            _canSpeak.value = false
            return
        }
        isStarted = true
        _canSpeak.value = true
        speak(waitingLines)
    }

    private fun giveUpStarting() {
        if (isStarted) return
        _canSpeak.value = false
        waitingLines = emptyList()
    }

    private fun speak(lines: List<String>) {
        lines.forEachIndexed { index: Int, line: String ->
            val mode: Int = if (index == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            engine.speak(line, mode, null, UTTERANCE_ID)
        }
    }
}

private fun offlineUsEnglishOf(voices: Set<Voice>): Voice? = voices
    .filter { voice: Voice -> voice.isUsEnglish && !voice.isNetworkConnectionRequired && voice.isInstalled }
    .maxByOrNull(Voice::getQuality)

private val Voice.isUsEnglish: Boolean
    get() = locale.language == Locale.US.language && locale.country == Locale.US.country

private val Voice.isInstalled: Boolean
    get() = TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED !in features

private const val UTTERANCE_ID: String = "phone_voice"

private const val START_TIMEOUT_MILLIS: Long = 5_000
