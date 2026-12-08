package com.emm.mygame.core.model.voice

import kotlinx.coroutines.flow.StateFlow

interface PhoneRecorder {

    val isAllowed: Boolean

    val isSounding: StateFlow<Boolean>

    suspend fun holdsTake(frame: String): Boolean

    suspend fun record(frame: String, onLongestReached: () -> Unit): Boolean

    suspend fun stop(): Boolean

    fun dropTake()

    fun play(frame: String)

    fun stopPlaying()

    fun deleteTakes()
}
