package com.emm.mygame.core.testing

import com.emm.mygame.core.model.voice.PhoneSound
import com.emm.mygame.core.model.voice.PhoneVoice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class FakePhoneVoice(canSpeak: Boolean) : PhoneVoice {

    private val _canSpeak: MutableStateFlow<Boolean> = MutableStateFlow(canSpeak)

    private val _isSounding: MutableStateFlow<Boolean> = MutableStateFlow(false)

    private val _isSaying: MutableStateFlow<Boolean> = MutableStateFlow(false)

    private val _said: MutableList<List<String>> = mutableListOf()

    override val canSpeak: StateFlow<Boolean> = _canSpeak.asStateFlow()

    override val isSounding: StateFlow<Boolean> = _isSounding.asStateFlow()

    override val isSaying: StateFlow<Boolean> = _isSaying.asStateFlow()

    override var hasSaidAll: Boolean = false
        private set

    val said: List<List<String>>
        get() = _said.toList()

    val isSpeaking: Boolean
        get() = _isSaying.value

    fun hold(canSpeak: Boolean) {
        _canSpeak.value = canSpeak
        if (!canSpeak) stop()
    }

    fun startSounding() {
        _isSounding.value = isSpeaking
    }

    fun finish() {
        hasSaidAll = _isSounding.value
        stop()
    }

    override fun say(lines: List<String>): PhoneSound {
        _said += lines
        hasSaidAll = false
        _isSounding.value = false
        _isSaying.value = _canSpeak.value
        val asked: Int = _said.size
        return PhoneSound { if (asked == _said.size) stop() }
    }

    override fun stop() {
        _isSounding.value = false
        _isSaying.value = false
    }
}
