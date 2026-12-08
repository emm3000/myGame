package com.emm.mygame.core.model.voice

interface PhoneRecorder {

    val isAllowed: Boolean

    suspend fun holdsTake(frame: String): Boolean

    suspend fun record(frame: String, onLongestReached: () -> Unit): Boolean

    suspend fun stop(): Boolean

    fun dropTake()

    fun play(frame: String)

    fun stopPlaying()

    fun deleteTakes()
}
