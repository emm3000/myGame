package com.emm.mygame.core.model.learning.overview

sealed interface LearnerReadResult {

    data class Read(val learner: LearnerSnapshot) : LearnerReadResult

    data object Unreachable : LearnerReadResult
}
