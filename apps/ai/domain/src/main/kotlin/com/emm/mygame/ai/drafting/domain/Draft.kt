package com.emm.mygame.ai.drafting.domain

data class Draft(val wordId: WordId, val fromLessonId: LessonId, val frame: String) {
    val frameKey: FrameKey
        get() = FrameKey(wordId = wordId, frame = frame)
}
