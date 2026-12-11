package com.emm.mygame.ai.contentreview.domain

import com.emm.mygame.ai.run.domain.RunEnd
import com.emm.mygame.ai.run.domain.RunHeader

data class RunRecord(val header: RunHeader, val entries: List<RunEntry>, val end: RunEnd) {
    init {
        require(entries.distinctBy(RunEntry::example).size == entries.size) {
            "A record holds one entry for each example at most"
        }
    }
}
