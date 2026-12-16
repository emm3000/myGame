package com.emm.mygame.core.model.learning.texts

sealed interface TextResult {

    data class Read(val text: OpenText) : TextResult

    data object NotOpen : TextResult

    data object Unreachable : TextResult
}
