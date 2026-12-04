package com.emm.mygame.core.model.voice

interface PhoneRecorder {

    val isAllowed: Boolean

    fun record(): Boolean

    fun stop(): Boolean

    fun play()
}
