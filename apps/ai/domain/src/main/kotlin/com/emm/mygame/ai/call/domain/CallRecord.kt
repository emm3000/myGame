package com.emm.mygame.ai.call.domain

import com.emm.mygame.ai.run.domain.RunEnd
import com.emm.mygame.ai.run.domain.RunHeader

data class CallRecord(val header: RunHeader, val entries: List<CallEntry>, val end: RunEnd) {
    init {
        require(entries.distinctBy(CallEntry::example).size == entries.size) {
            "A record holds one entry for each example at most"
        }
    }
}
