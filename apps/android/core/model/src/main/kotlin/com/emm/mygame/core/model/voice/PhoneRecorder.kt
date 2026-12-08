package com.emm.mygame.core.model.voice

interface PhoneRecorder {

    val isAllowed: Boolean

    suspend fun holdsTake(frame: String): Boolean

    fun record(frame: String, onLongestReached: () -> Unit): Boolean

    fun stop(): Boolean

    fun play(frame: String)

    fun stopPlaying()

    fun deleteTakes()
}
