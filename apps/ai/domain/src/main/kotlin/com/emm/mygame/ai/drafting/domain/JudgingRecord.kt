package com.emm.mygame.ai.drafting.domain

data class JudgingRecord(val entries: List<JudgeEntry>, val end: DraftingRunEnd) {
    val kept: List<Draft>
        get() = entries.filter(JudgeEntry::isKept).map(JudgeEntry::draft)
}
