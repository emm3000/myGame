package com.emm.mygame.ai.platform.infrastructure.commandline

import com.emm.mygame.ai.run.domain.Completeness
import com.emm.mygame.ai.run.domain.IncompleteReason
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.RequestsAndTokens
import com.emm.mygame.ai.run.domain.RunEnd

internal fun planTextOf(candidate: ModelId, most: RequestsAndTokens, cap: RequestsAndTokens): List<String> = listOf(
    "most for ${candidate.value}: ${countOf(most)}",
    "cap for ${candidate.value}: ${countOf(cap)}",
)

internal fun completenessTextOf(completeness: Completeness): List<String> = when (completeness) {
    Completeness.Complete -> listOf("complete")
    is Completeness.Incomplete -> completeness.reasons.map(::incompleteText)
}

internal fun endTextOf(end: RunEnd): String = when (end) {
    RunEnd.Complete -> "complete"
    is RunEnd.Stopped -> "stopped by ${end.failure}"
}

private fun incompleteText(reason: IncompleteReason): String = when (reason) {
    is IncompleteReason.RunStopped -> "incomplete: stopped by ${reason.failure}"
    is IncompleteReason.ExamplesWithoutEntry ->
        "incomplete: no entry for ${reason.examples.joinToString(", ") { example -> example.value }}"
}

private fun countOf(count: RequestsAndTokens): String = "${count.requests} requests, ${count.tokens} tokens"
