package com.emm.mygame.core.network.learning

import com.emm.mygame.core.model.learning.OwnSentenceFault
import com.emm.mygame.core.model.learning.SentenceFeedbackResult
import com.emm.mygame.core.network.generated.models.ApiError
import com.emm.mygame.core.network.generated.models.OwnSentenceRefusedErrorParams
import com.emm.mygame.core.network.generated.models.SentenceFeedback
import com.emm.mygame.core.network.platform.WireRefusal
import com.emm.mygame.core.network.platform.toKotlinInstant

internal fun SentenceFeedback.toSentenceFeedbackResult(): SentenceFeedbackResult = when (this) {
    is SentenceFeedback.NaturalWrapper -> SentenceFeedbackResult.Natural
    is SentenceFeedback.CorrectedWrapper -> SentenceFeedbackResult.Corrected(value.correction)
    is SentenceFeedback.UnclearWrapper -> SentenceFeedbackResult.Unclear
}

internal fun WireRefusal.toSentenceFeedbackResult(): SentenceFeedbackResult = when (this) {
    is WireRefusal.Bare -> SentenceFeedbackResult.Unavailable
    is WireRefusal.WithParams -> error.toSentenceFeedbackResult()
}

private fun ApiError.toSentenceFeedbackResult(): SentenceFeedbackResult = when (this) {
    is ApiError.FeedbackbudgetspentWrapper -> SentenceFeedbackResult.BudgetSpent(value.params.nextAt.toKotlinInstant())
    is ApiError.OwnsentencerefusedWrapper -> refusedOrUnavailable(value.params.fault.toOwnSentenceFault())
    else -> SentenceFeedbackResult.Unavailable
}

private fun refusedOrUnavailable(fault: OwnSentenceFault?): SentenceFeedbackResult =
    if (fault == null) SentenceFeedbackResult.Unavailable else SentenceFeedbackResult.Refused(fault)

private fun OwnSentenceRefusedErrorParams.Fault.toOwnSentenceFault(): OwnSentenceFault? = when (this) {
    OwnSentenceRefusedErrorParams.Fault.blank -> OwnSentenceFault.Blank
    OwnSentenceRefusedErrorParams.Fault.tooLong -> OwnSentenceFault.TooLong
    OwnSentenceRefusedErrorParams.Fault.noLetter -> OwnSentenceFault.NoLetter
    OwnSentenceRefusedErrorParams.Fault.notLatin -> OwnSentenceFault.NotLatin
    OwnSentenceRefusedErrorParams.Fault.unknown_default_open_api -> null
}
