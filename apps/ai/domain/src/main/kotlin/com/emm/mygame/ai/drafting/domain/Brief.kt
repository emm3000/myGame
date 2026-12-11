package com.emm.mygame.ai.drafting.domain

data class Brief(
    val wordId: WordId,
    val lemma: String,
    val partOfSpeech: String,
    val glossEs: String?,
    val definition: String?,
    val frames: List<String>,
    val fromLessonId: LessonId,
    val cardWords: List<String>,
    val frameWords: List<String>,
) {
    val key: BriefKey
        get() = BriefKey(wordId = wordId, fromLessonId = fromLessonId)
}
