package com.emm.mygame.core.model.voice

sealed interface Hearing {

    data class WordsSoFar(val text: String) : Hearing

    data class Closed(val cause: EarClosing) : Hearing
}
