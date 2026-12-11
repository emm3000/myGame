package com.emm.mygame.ai.drafting.domain

data class EarlierJudgeRecord(val identity: JudgeIdentity, val answers: List<JudgedBefore>) {
    fun earlierVerdictsFor(run: JudgeIdentity): List<JudgedBefore> = if (identity == run) answers else emptyList()
}
