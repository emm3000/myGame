package com.emm.mygame.core.testing

import com.emm.mygame.core.model.learning.talk.FinishedTalks
import com.emm.mygame.core.model.learning.talk.TalkTask
import com.emm.mygame.core.model.learning.talk.taskAfter
import kotlin.time.Instant

class FakeFinishedTalks : FinishedTalks {

    private val _periodStarts: MutableList<Instant> = mutableListOf()

    private val _finished: MutableList<Pair<TalkTask, Instant>> = mutableListOf()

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

    override suspend fun nextTask(): TalkTask = taskAfter(_finished.lastOrNull()?.first)
}
