package com.emm.mygame.ai.drafting.domain

import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RunEnd

interface DraftRecorder {
    fun recordHeader(header: DraftHeader): Outcome<Unit>

    fun recordEntry(entry: DraftEntry): Outcome<Unit>

    fun recordEnd(end: RunEnd): Outcome<Unit>
}
