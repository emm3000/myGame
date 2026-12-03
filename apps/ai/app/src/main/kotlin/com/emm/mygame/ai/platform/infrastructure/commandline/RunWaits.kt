package com.emm.mygame.ai.platform.infrastructure.commandline

import java.time.Duration

data class RunWaits(val defaultRateLimitWait: Duration, val longestWait: Duration)
