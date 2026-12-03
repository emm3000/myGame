package com.emm.mygame.ai.contentreview.domain

import com.emm.mygame.ai.run.domain.RunFailure

sealed interface IncompleteReason {
    data class RunStopped(val failure: RunFailure) : IncompleteReason

    data class ExamplesWithoutEntry(val examples: List<ExampleId>) : IncompleteReason {
        init {
            require(examples.isNotEmpty()) { "A report missing entries names at least one example" }
        }
    }
}
