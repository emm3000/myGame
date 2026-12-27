package com.emm.mygame.core.model.voice

import kotlin.time.Duration
import kotlinx.coroutines.flow.Flow

interface PhoneEar {

    suspend fun support(): EarSupport

    suspend fun askForEnglish()

    fun listen(longest: Duration): Flow<Hearing>
}
