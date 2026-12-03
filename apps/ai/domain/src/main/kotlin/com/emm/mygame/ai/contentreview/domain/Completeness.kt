package com.emm.mygame.ai.contentreview.domain

sealed interface Completeness {
    data object Complete : Completeness

    data class Incomplete(val reasons: List<IncompleteReason>) : Completeness {
        init {
            require(reasons.isNotEmpty()) { "An incomplete report names why" }
        }
    }
}
