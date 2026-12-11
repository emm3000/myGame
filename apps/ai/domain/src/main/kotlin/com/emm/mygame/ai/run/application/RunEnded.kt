package com.emm.mygame.ai.run.application

import com.emm.mygame.ai.run.domain.RunEnd

internal data class RunEnded<out H, out E>(val header: H, val entries: List<E>, val end: RunEnd)
