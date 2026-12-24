package com.emm.mygame.core.model.learning.talk

import kotlin.time.Instant

interface FinishedTalks {

    fun startPeriod(at: Instant)

    fun add(task: TalkTask, finishedAt: Instant)

    suspend fun nextTask(): TalkTask

    suspend fun log(): TalkLog
}
