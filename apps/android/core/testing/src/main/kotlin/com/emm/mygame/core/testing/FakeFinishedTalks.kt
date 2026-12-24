package com.emm.mygame.core.testing

import com.emm.mygame.core.model.learning.talk.FinishedTalks
import com.emm.mygame.core.model.learning.talk.TalkLog
import com.emm.mygame.core.model.learning.talk.TalkTask
import com.emm.mygame.core.model.learning.talk.taskAfter
import kotlin.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first

class FakeFinishedTalks : FinishedTalks {

    private val _periodStarts: MutableList<Instant> = mutableListOf()

    private val _finished: MutableList<Pair<TalkTask, Instant>> = mutableListOf()

    private val isLogReadable: MutableStateFlow<Boolean> = MutableStateFlow(true)

    val periodStarts: List<Instant>
        get() = _periodStarts.toList()

    val finished: List<Pair<TalkTask, Instant>>
        get() = _finished.toList()

    override fun startPeriod(at: Instant) {
        _periodStarts += at
    }

    override fun add(task: TalkTask, finishedAt: Instant) {
        _finished += task to finishedAt
    }

    fun holdLog() {
        isLogReadable.value = false
    }

    fun answerLog() {
        isLogReadable.value = true
    }

    override suspend fun log(): TalkLog {
        isLogReadable.first { isReadable: Boolean -> isReadable }
        return TalkLog(
            periodStartedAt = _periodStarts.firstOrNull(),
            finishedAt = _finished.map { finished: Pair<TalkTask, Instant> -> finished.second },
        )
    }

    override suspend fun nextTask(): TalkTask = taskAfter(_finished.lastOrNull()?.first)
}
