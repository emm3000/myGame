package com.emm.mygame.ai.run.domain

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

private val notInTable = Outcome.Failure(RunFailure.ModelNotInLimitTable(ModelId("openai/gpt-oss-120b")))

private fun doubled(outcome: Outcome<Int>): Outcome<Int> {
    val value: Int = outcome.orReturn { failure: Outcome.Failure -> return failure }
    return Outcome.Success(value * 2)
}

class OutcomeTest {
    @Test
    fun `orReturn hands a success's value on to the rest of the caller`() {
        assertEquals(Outcome.Success(42), doubled(Outcome.Success(21)))
    }

    @Test
    fun `orReturn leaves the caller with what it returns for a failure, running nothing after it`() {
        assertEquals(notInTable, doubled(notInTable))
    }
}
