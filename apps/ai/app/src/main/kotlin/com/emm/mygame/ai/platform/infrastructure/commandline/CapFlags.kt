package com.emm.mygame.ai.platform.infrastructure.commandline

import com.emm.mygame.ai.run.domain.RequestsAndTokens

internal class CapFlags(mostRequests: Long, mostTokens: Long) {
    val requests: Flag = wholeNumberFlag("--cap-requests", least = 1, most = mostRequests)
    val tokens: Flag = wholeNumberFlag("--cap-tokens", least = 1, most = mostTokens)

    fun capOf(values: FlagValues): RequestsAndTokens = RequestsAndTokens(
        requests = values.of(requests).toLong(),
        tokens = values.of(tokens).toLong(),
    )
}
