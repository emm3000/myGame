package com.emm.mygame.ai.call.application

import com.emm.mygame.ai.call.domain.CallCandidate
import com.emm.mygame.ai.call.domain.CallDataset
import com.emm.mygame.ai.run.domain.RetryPolicy
import com.emm.mygame.ai.run.domain.SpendLedger

data class ScriptedCallsRun(
    val candidate: CallCandidate,
    val dataset: CallDataset,
    val ledger: SpendLedger,
    val retries: RetryPolicy,
)
