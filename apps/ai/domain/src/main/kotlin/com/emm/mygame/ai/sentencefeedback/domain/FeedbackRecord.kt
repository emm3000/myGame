package com.emm.mygame.ai.sentencefeedback.domain

import com.emm.mygame.ai.run.domain.RunEnd
import com.emm.mygame.ai.run.domain.RunHeader

data class FeedbackRecord(val header: RunHeader, val entries: List<FeedbackEntry>, val end: RunEnd) {
    init {
        require(entries.distinctBy(FeedbackEntry::example).size == entries.size) {
            "A record holds one entry for each example at most"
        }
    }
}
