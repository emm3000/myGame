package com.emm.mygame.core.model.voice

import com.emm.mygame.core.model.learning.talk.TalkTask
import kotlin.time.Instant

interface TalkTakes {

    suspend fun keep(task: TalkTask, finishedAt: Instant): Boolean

    suspend fun lastOf(task: TalkTask): KeptTalk?

    fun delete(take: TakeName.OfTalk)

    fun deleteUnfinished()

    fun deleteKept(task: TalkTask)
}
