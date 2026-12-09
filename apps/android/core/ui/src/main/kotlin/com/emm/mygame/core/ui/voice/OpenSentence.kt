package com.emm.mygame.core.ui.voice

import com.emm.mygame.core.model.learning.FrameSpan
import com.emm.mygame.core.ui.frameText

data class OpenSentence(val text: String, val voice: VoiceControlsState) {

    fun indexIn(sentences: List<List<FrameSpan>>): Int? =
        sentences.indexOfFirst { sentence: List<FrameSpan> -> sentence.frameText() == text }
            .takeIf { index: Int -> index >= 0 }
}
