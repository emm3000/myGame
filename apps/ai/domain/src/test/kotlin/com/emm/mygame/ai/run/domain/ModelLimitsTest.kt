package com.emm.mygame.ai.run.domain

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.LocalDate

class ModelLimitsTest {
    private val unmeasuredRow: ModelLimits = groqFreePlanRow()
    private val fourBytesATokenRow: ModelLimits = groqFreePlanRow()
        .copy(bytesPerToken = BytesPerToken.Measured(bytes = 4, measuredOn = LocalDate.of(2026, 12, 2)))

    @Test
    fun `a request counts one request and the tokens of its whole prompt plus its output cap`() {
        val candidateCall: ModelCall = call(model = GPT_OSS_120B, promptBytes = 2_000, maxOutputTokens = 1_000)

        assertEquals(RequestsAndTokens(requests = 1, tokens = 3_000), unmeasuredRow.mostOf(candidateCall))
    }

    @Test
    fun `a prompt's tokens are its UTF-8 bytes over the row's bytes per token, rounded up`() {
        val oneByteOverCall: ModelCall = call(model = GPT_OSS_120B, promptBytes = 4_001, maxOutputTokens = 1_000)

        assertEquals(RequestsAndTokens(requests = 1, tokens = 2_001), fourBytesATokenRow.mostOf(oneByteOverCall))
    }

    @Test
    fun `a prompt whose bytes divide evenly by the row's bytes per token rounds nothing up`() {
        val evenCall: ModelCall = call(model = GPT_OSS_120B, promptBytes = 4_000, maxOutputTokens = 1_000)

        assertEquals(RequestsAndTokens(requests = 1, tokens = 2_000), fourBytesATokenRow.mostOf(evenCall))
    }

    @Test
    fun `a row with no measurement holds one token a byte`() {
        val sevenByteCall: ModelCall = call(model = GPT_OSS_120B, promptBytes = 7, maxOutputTokens = 1)

        assertEquals(RequestsAndTokens(requests = 1, tokens = 8), unmeasuredRow.mostOf(sevenByteCall))
    }

    @Test
    fun `a prompt's size is its UTF-8 bytes, never its characters`() {
        val accentedCall = ModelCall(model = GPT_OSS_120B, prompt = PromptBytes.of("café"), maxOutputTokens = 1)

        assertEquals(RequestsAndTokens(requests = 1, tokens = 6), unmeasuredRow.mostOf(accentedCall))
    }
}
