package com.emm.mygame.voice

import android.os.Handler
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import com.emm.mygame.core.model.voice.PhoneSound
import com.emm.mygame.core.model.voice.PhoneVoice
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

internal class TextToSpeechPhoneVoice(
    newEngine: (TextToSpeech.OnInitListener) -> TextToSpeech,
    private val handler: Handler,
) : PhoneVoice {

    private val _canSpeak: MutableStateFlow<Boolean> = MutableStateFlow(true)

    override val canSpeak: StateFlow<Boolean> = _canSpeak.asStateFlow()

    private val _isSounding: MutableStateFlow<Boolean> = MutableStateFlow(false)

    override val isSounding: StateFlow<Boolean> = _isSounding.asStateFlow()

    private val _isSaying: MutableStateFlow<Boolean> = MutableStateFlow(false)

    override val isSaying: StateFlow<Boolean> = _isSaying.asStateFlow()

    override val hasSaidAll: Boolean
        get() = askedIds.isNotEmpty() && doneIds.containsAll(askedIds)

    private var isStarted: Boolean = false

    private var waitingLines: List<String> = emptyList()

    private var sayRequests: Int = 0

    private var askedIds: List<String> = emptyList()

    private var doneIds: Set<String> = emptySet()

    private val engine: TextToSpeech = newEngine(::onStarted)

    init {
        engine.setOnUtteranceProgressListener(LineListener())
        handler.postDelayed(::giveUpStarting, START_TIMEOUT_MILLIS)
    }

    override fun say(lines: List<String>): PhoneSound {
        sayRequests += 1
        val request: Int = sayRequests
        when {
            !_canSpeak.value -> ask(emptyList())
            isStarted -> speak(lines)
            else -> {
                waitingLines = lines
                _isSaying.value = true
            }
        }
        return PhoneSound { if (request == sayRequests) stop() }
    }

    override fun stop() {
        waitingLines = emptyList()
        ask(emptyList())
        engine.stop()
    }

    private fun onStarted(status: Int) {
        val voice: Voice? = if (status == TextToSpeech.SUCCESS) offlineUsEnglishOf(engine.voices.orEmpty()) else null
        if (voice == null || engine.setVoice(voice) != TextToSpeech.SUCCESS) {
            _canSpeak.value = false
            _isSaying.value = false
            return
        }
        isStarted = true
        _canSpeak.value = true
        speak(waitingLines)
    }

    private fun giveUpStarting() {
        if (isStarted) return
        _canSpeak.value = false
        _isSaying.value = false
        waitingLines = emptyList()
    }

    private fun ask(ids: List<String>) {
        askedIds = ids
        doneIds = emptySet()
        _isSounding.value = false
        _isSaying.value = ids.isNotEmpty()
    }

    private fun speak(lines: List<String>) {
        val ids: List<String> = lines.map { UUID.randomUUID().toString() }
        ask(ids)
        lines.forEachIndexed { index: Int, line: String ->
            val mode: Int = if (index == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            val answer: Int = engine.speak(line, mode, null, ids[index])
            if (answer != TextToSpeech.SUCCESS) endLine(ids[index])
        }
    }

    private fun endLine(id: String) {
        if (id !in askedIds) return
        _isSounding.value = false
        if (id == askedIds.last()) _isSaying.value = false
    }

    private inner class LineListener : UtteranceProgressListener() {

        override fun onStart(utteranceId: String) {
            handler.post { if (utteranceId in askedIds) _isSounding.value = true }
        }

        override fun onDone(utteranceId: String) {
            handler.post {
                doneIds += utteranceId
                if (utteranceId == askedIds.lastOrNull()) endLine(utteranceId)
            }
        }

        override fun onStop(utteranceId: String, interrupted: Boolean) {
            handler.post { endLine(utteranceId) }
        }

        @Deprecated("Deprecated in Java")
        override fun onError(utteranceId: String) {
            handler.post { endLine(utteranceId) }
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

private const val START_TIMEOUT_MILLIS: Long = 5_000
