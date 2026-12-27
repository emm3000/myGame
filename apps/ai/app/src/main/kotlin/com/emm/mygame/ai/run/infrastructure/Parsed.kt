package com.emm.mygame.ai.run.infrastructure

internal sealed interface Parsed<out T> {
    data class Read<out T>(val value: T) : Parsed<T>

    data class Refused(val reason: String) : Parsed<Nothing>
}
