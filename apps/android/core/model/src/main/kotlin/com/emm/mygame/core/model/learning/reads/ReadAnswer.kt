package com.emm.mygame.core.model.learning.reads

sealed interface ReadAnswer<out T> {

    data class Read<T>(val read: T) : ReadAnswer<T>

    data object Ended : ReadAnswer<Nothing>

    data object Unreachable : ReadAnswer<Nothing>
}
