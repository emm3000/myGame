package com.emm.mygame.ai.drafting.domain

import com.emm.mygame.ai.run.domain.Outcome

interface JudgeRecorder {
    fun recordHeader(header: JudgeHeader): Outcome<Unit>

    fun recordEntry(entry: JudgeEntry): Outcome<Unit>

    fun recordEnd(end: DraftingRunEnd): Outcome<Unit>
}
