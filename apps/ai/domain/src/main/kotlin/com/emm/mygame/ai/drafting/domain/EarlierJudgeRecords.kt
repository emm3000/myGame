package com.emm.mygame.ai.drafting.domain

import com.emm.mygame.ai.run.domain.Outcome

fun interface EarlierJudgeRecords {
    fun read(): Outcome<List<EarlierJudgeRecord>>
}
