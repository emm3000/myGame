package com.emm.mygame.ai.run.domain

import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class RequestsAndTokensTest {
    @Test
    fun `a count of requests past the largest Long is refused, never wrapped`() {
        val mostRequests = RequestsAndTokens(requests = Long.MAX_VALUE, tokens = 1)

        assertNull(mostRequests.timesOrNull(2))
    }
}
