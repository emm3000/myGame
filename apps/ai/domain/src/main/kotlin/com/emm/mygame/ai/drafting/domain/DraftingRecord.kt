package com.emm.mygame.ai.drafting.domain

data class DraftingRecord(val entries: List<DraftEntry>, val end: DraftingRunEnd) {
    val drafts: List<Draft>
        get() = entries.flatMap(DraftEntry::drafts)
}
