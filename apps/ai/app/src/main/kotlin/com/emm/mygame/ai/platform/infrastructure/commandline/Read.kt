package com.emm.mygame.ai.platform.infrastructure.commandline

sealed interface Read<out T> {
    data class Accepted<out T>(val value: T) : Read<T>

    data class Refused(val reason: String) : Read<Nothing>
}

internal fun <T, R> Read<T>.map(transform: (T) -> R): Read<R> = when (this) {
    is Read.Refused -> this
    is Read.Accepted -> Read.Accepted(transform(value))
}
