package com.emm.mygame.ai.contentreview.domain

import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RunEnd
import com.emm.mygame.ai.run.domain.RunHeader

interface RunRecorder {
    fun recordHeader(header: RunHeader): Outcome<Unit>

    fun recordEntry(entry: RunEntry): Outcome<Unit>

    fun recordEnd(end: RunEnd): Outcome<Unit>
}
