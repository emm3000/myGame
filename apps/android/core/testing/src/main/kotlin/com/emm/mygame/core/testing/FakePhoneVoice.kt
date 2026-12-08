package com.emm.mygame.core.testing

import com.emm.mygame.core.model.voice.PhoneSound
import com.emm.mygame.core.model.voice.PhoneVoice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class FakePhoneVoice(canSpeak: Boolean) : PhoneVoice {

    private val _canSpeak: MutableStateFlow<Boolean> = MutableStateFlow(canSpeak)

    private val _isSounding: MutableStateFlow<Boolean> = MutableStateFlow(false)

    private val _said: MutableList<List<String>> = mutableListOf()

    override val canSpeak: StateFlow<Boolean> = _canSpeak.asStateFlow()

    override val isSounding: StateFlow<Boolean> = _isSounding.asStateFlow()

    val said: List<List<String>>
        get() = _said.toList()

    var isSpeaking: Boolean = false
        private set

    fun hold(canSpeak: Boolean) {
        _canSpeak.value = canSpeak
    }

    fun startSounding() {
        _isSounding.value = isSpeaking
    }

    fun finish() {
        isSpeaking = false
        _isSounding.value = false
    }

    override fun say(lines: List<String>): PhoneSound {
        _said += lines
        _isSounding.value = false
        isSpeaking = true
        val asked: Int = _said.size
        return PhoneSound { if (asked == _said.size) stop() }
    }

    override fun stop() {
        finish()
    }
}
