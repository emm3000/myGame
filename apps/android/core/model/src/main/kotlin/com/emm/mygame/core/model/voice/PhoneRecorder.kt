package com.emm.mygame.core.model.voice

import kotlin.time.Duration
import kotlinx.coroutines.flow.StateFlow

interface PhoneRecorder {

    val isAllowed: Boolean

    val isSounding: StateFlow<Boolean>

    suspend fun freeBytes(): Long

    suspend fun holdsTake(take: TakeName): Boolean

    suspend fun record(take: TakeName, longest: Duration, onEnded: () -> Unit): Boolean

    suspend fun stop(): TakeEnd

    suspend fun dropTake()

    fun play(take: TakeName): PhoneSound

    fun stopPlaying()

    fun delete(takes: Set<TakeName>)

    fun deleteTakes()
}
