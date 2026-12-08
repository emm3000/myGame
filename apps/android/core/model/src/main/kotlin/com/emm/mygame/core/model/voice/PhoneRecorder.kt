package com.emm.mygame.core.model.voice

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.StateFlow

interface PhoneRecorder {

    val isAllowed: Boolean

    val isSounding: StateFlow<Boolean>

    suspend fun holdsTake(frame: String): Boolean

    suspend fun record(frame: String, onEnded: () -> Unit): Boolean

    suspend fun stop(): Boolean

    suspend fun dropTake()

    fun play(frame: String): PhoneSound

    fun stopPlaying()

    fun deleteTakes()

    companion object {
        val longestTake: Duration = 15.seconds
    }
}
