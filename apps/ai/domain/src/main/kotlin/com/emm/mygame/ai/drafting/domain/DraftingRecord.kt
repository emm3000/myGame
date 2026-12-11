package com.emm.mygame.ai.drafting.domain

import com.emm.mygame.ai.run.domain.RunEnd

data class DraftingRecord(val entries: List<DraftEntry>, val end: RunEnd) {
    val drafts: List<Draft>
        get() = entries.flatMap(DraftEntry::drafts)
}
