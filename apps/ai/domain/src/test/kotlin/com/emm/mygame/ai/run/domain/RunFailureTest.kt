package com.emm.mygame.ai.run.domain

import com.emm.mygame.ai.run.domain.RunFailure.AnswerOffSchema.RefusedGeneration
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test

class RunFailureTest {
    @Test
    fun `a refused generation's text never appears in its failure's text`() {
        val sentence = "I need two tickets for my sister."
        val failure = RunFailure.AnswerOffSchema(
            model = GPT_OSS_120B,
            usage = TokenUsage.NoUsage,
            refused = RefusedGeneration(
                errorCode = "json_validate_failed",
                errorMessage = "Failed to generate JSON.",
                failedGeneration = sentence,
            ),
        )

        val text: String = failure.toString()

        assertFalse(text.contains(sentence), text)
    }

    @Test
    fun `a vendor's message about a refused generation never appears in its failure's text`() {
        val message = "Failed to generate JSON from: I need two tickets for my sister."
        val failure = RunFailure.AnswerOffSchema(
            model = GPT_OSS_120B,
            usage = TokenUsage.NoUsage,
            refused = RefusedGeneration(
                errorCode = "json_validate_failed",
                errorMessage = message,
                failedGeneration = "{",
            ),
        )

        val text: String = failure.toString()

        assertFalse(text.contains(message), text)
    }
}
