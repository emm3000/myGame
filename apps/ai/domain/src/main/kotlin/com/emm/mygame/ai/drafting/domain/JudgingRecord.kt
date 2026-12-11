package com.emm.mygame.ai.drafting.domain

import com.emm.mygame.ai.run.domain.RunEnd

data class JudgingRecord(val entries: List<JudgeEntry>, val end: RunEnd) {
    val kept: List<Draft>
        get() = entries.filter(JudgeEntry::isKept).map(JudgeEntry::draft)
}
