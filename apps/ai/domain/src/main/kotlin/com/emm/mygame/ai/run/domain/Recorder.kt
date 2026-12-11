package com.emm.mygame.ai.run.domain

interface Recorder<in H, in E> {
    fun recordHeader(header: H): Outcome<Unit>

    fun recordEntry(entry: E): Outcome<Unit>

    fun recordEnd(end: RunEnd): Outcome<Unit>
}
