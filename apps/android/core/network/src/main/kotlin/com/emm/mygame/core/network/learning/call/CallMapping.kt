package com.emm.mygame.core.network.learning.call

import com.emm.mygame.core.model.learning.WordId
import com.emm.mygame.core.model.learning.call.AnsweredCall
import com.emm.mygame.core.model.learning.call.CallAnswerResult
import com.emm.mygame.core.model.learning.call.CallExchange
import com.emm.mygame.core.model.learning.call.CallId
import com.emm.mygame.core.model.learning.call.CallOfferResult
import com.emm.mygame.core.model.learning.call.CallPhrase
import com.emm.mygame.core.model.learning.call.CallRefusal
import com.emm.mygame.core.model.learning.call.CallReply
import com.emm.mygame.core.model.learning.call.CallReplyResult
import com.emm.mygame.core.model.learning.call.ReplyFault
import com.emm.mygame.core.network.generated.models.AnsweredCall as WireAnsweredCall
import com.emm.mygame.core.network.generated.models.ApiError
import com.emm.mygame.core.network.generated.models.BareApiError
import com.emm.mygame.core.network.generated.models.CallExchange as WireCallExchange
import com.emm.mygame.core.network.generated.models.CallOffer
import com.emm.mygame.core.network.generated.models.CallPhrase as WireCallPhrase
import com.emm.mygame.core.network.generated.models.CallProgress
import com.emm.mygame.core.network.generated.models.CallReplyRequest
import com.emm.mygame.core.network.generated.models.CallUnavailableErrorParams
import com.emm.mygame.core.network.generated.models.ReplyRefusedErrorParams
import com.emm.mygame.core.network.platform.WireRefusal
import com.emm.mygame.core.network.platform.toKotlinInstant

internal fun CallOffer.toOffered(): CallOfferResult = CallOfferResult.Offered(phrases.map(::toCallPhrase))

internal fun WireAnsweredCall.toAnswered(): CallAnswerResult = CallAnswerResult.Answered(
    AnsweredCall(id = CallId(callId.toString()), phrases = phrases.map(::toCallPhrase), firstLine = firstLine),
)

internal fun WireRefusal.toCallRefusal(): CallRefusal? = when (this) {
    is WireRefusal.Bare -> CallRefusal.TooFewPhrases.takeIf { kind == BareApiError.Kind.NotEnoughCallPhrases }
    is WireRefusal.WithParams -> (error as? ApiError.CallbudgetspentWrapper)
        ?.let { spent -> CallRefusal.BudgetSpent(spent.value.params.nextAt.toKotlinInstant()) }
}

internal fun CallReply.toCallReplyRequest(): CallReplyRequest = CallReplyRequest(
    turn = turn,
    reply = text,
    exchanges = exchanges.map { said: CallExchange -> WireCallExchange(reply = said.reply, line = said.line) },
)

internal fun CallProgress.toLineArrived(): CallReplyResult =
    CallReplyResult.LineArrived(line = line, saidWords = saidWordIds.map(::WordId), isLast = isLast)

internal fun WireRefusal.toCallReplyResult(): CallReplyResult? = when (this) {
    is WireRefusal.Bare -> kind.toCallReplyResult()
    is WireRefusal.WithParams -> error.toCallReplyResult()
}

private fun BareApiError.Kind.toCallReplyResult(): CallReplyResult? = when (this) {
    BareApiError.Kind.CallOver -> CallReplyResult.CallOver
    BareApiError.Kind.UnknownCall -> CallReplyResult.UnknownCall
    else -> null
}

private fun ApiError.toCallReplyResult(): CallReplyResult? = when (this) {
    is ApiError.CallunavailableWrapper -> value.params.toLineFailed()
    is ApiError.ReplyrefusedWrapper -> value.params.fault.toReplyFault()?.let(CallReplyResult::Refused)
    is ApiError.CallbudgetspentWrapper -> CallReplyResult.BudgetSpent(value.params.nextAt.toKotlinInstant())
    else -> null
}

private fun CallUnavailableErrorParams.toLineFailed(): CallReplyResult =
    CallReplyResult.LineFailed(resendsLeft = resendsLeft, saidWords = saidWordIds.map(::WordId))

private fun toCallPhrase(wire: WireCallPhrase): CallPhrase =
    CallPhrase(word = WordId(wire.wordId), text = wire.phrase, meaning = wire.meaning)

private fun ReplyRefusedErrorParams.Fault.toReplyFault(): ReplyFault? = when (this) {
    ReplyRefusedErrorParams.Fault.blank -> ReplyFault.Blank
    ReplyRefusedErrorParams.Fault.tooLong -> ReplyFault.TooLong
    ReplyRefusedErrorParams.Fault.noLetter -> ReplyFault.NoLetter
    ReplyRefusedErrorParams.Fault.notLatin -> ReplyFault.NotLatin
    ReplyRefusedErrorParams.Fault.outOfTurn -> ReplyFault.OutOfTurn
    ReplyRefusedErrorParams.Fault.unknown_default_open_api -> null
}
