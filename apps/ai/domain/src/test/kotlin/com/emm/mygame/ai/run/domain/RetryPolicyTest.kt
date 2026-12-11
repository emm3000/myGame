package com.emm.mygame.ai.run.domain

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import java.time.Duration

class RetryPolicyTest {
    @Test
    fun `a retry's default wait is never negative`() {
        assertThrows(IllegalArgumentException::class.java) {
            RetryPolicy(count = 1, defaultWait = Duration.ofSeconds(-1), longestWait = LONGEST_RETRY_WAIT)
        }
    }

    @Test
    fun `a retry's default wait is within its longest`() {
        assertThrows(IllegalArgumentException::class.java) {
            RetryPolicy(count = 1, defaultWait = Duration.ofMinutes(6), longestWait = Duration.ofMinutes(5))
        }
    }

    @Test
    fun `a default wait equal to the longest is a policy`() {
        val policy = RetryPolicy(count = 2, defaultWait = LONGEST_RETRY_WAIT, longestWait = LONGEST_RETRY_WAIT)

        assertEquals(LONGEST_RETRY_WAIT, policy.defaultWait)
    }
}
