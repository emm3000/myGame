package com.emm.mygame.core.model.voice

import kotlinx.coroutines.flow.StateFlow

interface PhoneVoice {

    val canSpeak: StateFlow<Boolean>

    val isSounding: StateFlow<Boolean>

    val isSaying: StateFlow<Boolean>

    val hasSaidAll: Boolean

    fun say(lines: List<String>): PhoneSound

    fun stop()
}
