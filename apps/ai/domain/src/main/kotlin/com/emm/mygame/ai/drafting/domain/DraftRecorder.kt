package com.emm.mygame.ai.drafting.domain

import com.emm.mygame.ai.run.domain.Outcome

interface DraftRecorder {
    fun recordHeader(header: DraftHeader): Outcome<Unit>

    fun recordEntry(entry: DraftEntry): Outcome<Unit>

    fun recordEnd(end: DraftingRunEnd): Outcome<Unit>
}
