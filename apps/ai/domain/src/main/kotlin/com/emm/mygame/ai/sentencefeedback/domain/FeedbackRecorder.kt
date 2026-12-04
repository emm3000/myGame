package com.emm.mygame.ai.sentencefeedback.domain

import com.emm.mygame.ai.contentreview.domain.RunEnd
import com.emm.mygame.ai.contentreview.domain.RunHeader
import com.emm.mygame.ai.run.domain.Outcome

interface FeedbackRecorder {
    fun recordHeader(header: RunHeader): Outcome<Unit>

    fun recordEntry(entry: FeedbackEntry): Outcome<Unit>

    fun recordEnd(end: RunEnd): Outcome<Unit>
}
