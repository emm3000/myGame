package com.emm.mygame.ai.drafting.domain

data class Draft(val wordId: String, val fromLessonId: String, val frame: String) {
    val frameKey: FrameKey
        get() = FrameKey(wordId = wordId, frame = frame)
}
