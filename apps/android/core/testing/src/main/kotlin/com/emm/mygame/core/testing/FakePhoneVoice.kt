package com.emm.mygame.core.testing

import com.emm.mygame.core.model.voice.PhoneVoice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class FakePhoneVoice(canSpeak: Boolean) : PhoneVoice {

    private val speaking: MutableStateFlow<Boolean> = MutableStateFlow(canSpeak)

    private val _said: MutableList<List<String>> = mutableListOf()

    override val canSpeak: StateFlow<Boolean> = speaking.asStateFlow()

    val said: List<List<String>>
        get() = _said.toList()

    fun hold(canSpeak: Boolean) {
        speaking.value = canSpeak
    }

    override fun say(lines: List<String>) {
        _said += lines
    }
}
