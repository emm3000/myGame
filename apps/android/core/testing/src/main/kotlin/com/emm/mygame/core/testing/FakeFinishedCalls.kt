package com.emm.mygame.core.testing

import com.emm.mygame.core.model.learning.call.FinishedCalls
import kotlin.time.Instant

class FakeFinishedCalls : FinishedCalls {

    private val _finished: MutableList<Instant> = mutableListOf()

    val finished: List<Instant>
        get() = _finished.toList()

    override fun add(finishedAt: Instant) {
        _finished += finishedAt
    }
}
