package com.emm.mygame.ai.sentencefeedback.application

import com.emm.mygame.ai.run.domain.RetryPolicy
import com.emm.mygame.ai.run.domain.SpendLedger
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackCandidate
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackDataset

data class SentenceFeedbackRun(
    val candidate: FeedbackCandidate,
    val dataset: FeedbackDataset,
    val ledger: SpendLedger,
    val retries: RetryPolicy,
)
