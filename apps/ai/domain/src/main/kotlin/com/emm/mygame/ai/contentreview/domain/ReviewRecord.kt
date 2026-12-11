package com.emm.mygame.ai.contentreview.domain

import com.emm.mygame.ai.run.domain.RunEnd
import com.emm.mygame.ai.run.domain.RunHeader

data class ReviewRecord(val header: RunHeader, val entries: List<ReviewEntry>, val end: RunEnd) {
    init {
        require(entries.distinctBy(ReviewEntry::example).size == entries.size) {
            "A record holds one entry for each example at most"
        }
    }
}
