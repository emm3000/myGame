package com.emm.mygame.ai.drafting.domain

import com.emm.mygame.ai.run.domain.Outcome

fun interface EarlierDraftRecords {
    fun read(): Outcome<List<EarlierDraftRecord>>
}
