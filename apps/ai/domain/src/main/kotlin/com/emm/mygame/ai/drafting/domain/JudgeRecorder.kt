package com.emm.mygame.ai.drafting.domain

import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RunEnd

interface JudgeRecorder {
    fun recordHeader(header: JudgeHeader): Outcome<Unit>

    fun recordEntry(entry: JudgeEntry): Outcome<Unit>

    fun recordEnd(end: RunEnd): Outcome<Unit>
}
