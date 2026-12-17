package com.emm.mygame.feature.learning.reviews.sitting

internal sealed interface EndAnswer<out T> {

    data object Awaited : EndAnswer<Nothing>

    data object Lost : EndAnswer<Nothing>

    data class Arrived<out T>(val read: T) : EndAnswer<T>
}
