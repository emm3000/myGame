package com.emm.mygame.ai.drafting.domain

import com.emm.mygame.ai.run.domain.Outcome
import java.time.Duration

data class DraftEntry(val brief: BriefKey, val answer: Outcome<ModelDrafts>, val latency: Duration) {
    init {
        require(!latency.isNegative) { "An answer's latency is never negative: $latency" }
    }

    val drafts: List<Draft>
        get() = when (answer) {
            is Outcome.Failure -> emptyList()
            is Outcome.Success -> answer.value.sentences.distinct().map { sentence: String ->
                Draft(wordId = brief.wordId, fromLessonId = brief.fromLessonId, frame = sentence)
            }
        }
}
