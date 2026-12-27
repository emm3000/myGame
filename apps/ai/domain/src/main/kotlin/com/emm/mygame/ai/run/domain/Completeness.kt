package com.emm.mygame.ai.run.domain

sealed interface Completeness {
    data object Complete : Completeness

    data class Incomplete(val reasons: List<IncompleteReason>) : Completeness {
        init {
            require(reasons.isNotEmpty()) { "An incomplete report names why" }
        }
    }
}

internal fun completenessOf(end: RunEnd, withoutEntry: List<ExampleId>): Completeness {
    val stopped: IncompleteReason? = (end as? RunEnd.Stopped)?.let { IncompleteReason.RunStopped(it.failure) }
    val missing: IncompleteReason? =
        if (withoutEntry.isEmpty()) null else IncompleteReason.ExamplesWithoutEntry(withoutEntry)
    val reasons: List<IncompleteReason> = listOfNotNull(stopped, missing)
    return if (reasons.isEmpty()) Completeness.Complete else Completeness.Incomplete(reasons)
}
