package com.emm.mygame.ai.run.domain

import java.time.LocalDate

data class ModelLimits(
    val vendor: Vendor,
    val readOn: LocalDate,
    val perMinute: WindowLimits,
    val perDay: WindowLimits,
    val bytesPerToken: BytesPerToken,
) {
    fun mostOf(call: ModelCall): RequestsAndTokens =
        RequestsAndTokens(requests = 1, tokens = bytesPerToken.tokensIn(call.prompt) + call.maxOutputTokens)
}
