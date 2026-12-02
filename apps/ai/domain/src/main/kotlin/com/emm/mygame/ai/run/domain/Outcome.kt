package com.emm.mygame.ai.run.domain

sealed interface Outcome<out T> {
    data class Success<out T>(val value: T) : Outcome<T>

    data class Failure(val failure: RunFailure) : Outcome<Nothing>
}
