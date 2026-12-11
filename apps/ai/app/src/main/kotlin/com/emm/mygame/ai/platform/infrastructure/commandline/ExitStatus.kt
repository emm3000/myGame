package com.emm.mygame.ai.platform.infrastructure.commandline

import com.emm.mygame.ai.run.domain.Completeness
import com.emm.mygame.ai.run.domain.RunEnd

internal const val EXIT_COMPLETE: Int = 0
internal const val EXIT_NOT_COMPLETE: Int = 1
internal const val EXIT_USAGE: Int = 64

internal fun exitStatusOf(completeness: Completeness): Int =
    if (completeness == Completeness.Complete) EXIT_COMPLETE else EXIT_NOT_COMPLETE

internal fun exitStatusOf(end: RunEnd): Int = when (end) {
    RunEnd.Complete -> EXIT_COMPLETE
    is RunEnd.Stopped -> EXIT_NOT_COMPLETE
}
