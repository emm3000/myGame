package com.emm.mygame.ai.run.infrastructure

import com.emm.mygame.ai.run.domain.RetryPolicy
import java.time.Duration

private val runLongestWait: Duration = Duration.ofSeconds(60)
private val runDefaultRateLimitWait: Duration = Duration.ofSeconds(10)

fun runRetryPolicyOf(retryCount: Int): RetryPolicy =
    RetryPolicy(count = retryCount, defaultWait = runDefaultRateLimitWait, longestWait = runLongestWait)
