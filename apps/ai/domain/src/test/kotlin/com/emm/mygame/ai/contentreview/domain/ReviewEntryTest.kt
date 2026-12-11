package com.emm.mygame.ai.contentreview.domain

import com.emm.mygame.ai.run.domain.ExampleId
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.TokenUsage
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import java.time.Duration

class ReviewEntryTest {
    @Test
    fun `an answer's latency is never negative`() {
        val answer: Outcome<ModelVerdict> = Outcome.Success(
            ModelVerdict(
                verdict = Verdict.Ok,
                servedModel = ModelId("openai/gpt-oss-120b"),
                fingerprint = "fp_1",
                usage = TokenUsage.WithUsage(tokens = 900),
            ),
        )

        assertThrows(IllegalArgumentException::class.java) {
            ReviewEntry(example = ExampleId("home-1"), answer = answer, latency = Duration.ofMillis(-1))
        }
    }
}
