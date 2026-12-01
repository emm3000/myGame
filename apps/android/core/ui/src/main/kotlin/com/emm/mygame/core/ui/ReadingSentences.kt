package com.emm.mygame.core.ui

import androidx.compose.runtime.Immutable
import com.emm.mygame.core.model.learning.FrameSpan

@Immutable
data class ReadingSentences(val sentences: List<List<FrameSpan>>, val readWordSpans: Set<ReadingSpan> = emptySet()) {

    fun readWordSpansOf(sentence: Int): Set<Int> = readWordSpans
        .filter { at: ReadingSpan -> at.sentence == sentence }
        .map(ReadingSpan::span)
        .toSet()
}
