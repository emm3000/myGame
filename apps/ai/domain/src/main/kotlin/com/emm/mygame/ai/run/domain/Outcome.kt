package com.emm.mygame.ai.run.domain

sealed interface Outcome<out T> {
    data class Success<out T>(val value: T) : Outcome<T>

    data class Failure(val failure: RunFailure) : Outcome<Nothing>
}

inline fun <T> Outcome<T>.orReturn(onFailure: (Outcome.Failure) -> Nothing): T = when (this) {
    is Outcome.Failure -> onFailure(this)
    is Outcome.Success -> value
}
