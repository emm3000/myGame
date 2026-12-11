package com.emm.mygame.ai.contentreview.infrastructure

import com.emm.mygame.ai.contentreview.domain.ReviewPrompt
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.PromptId
import com.emm.mygame.ai.run.infrastructure.PromptReader

class ReviewPromptReader(private val prompts: PromptReader) {
    fun read(id: PromptId): Outcome<ReviewPrompt> = when (val template: Outcome<String> = prompts.templateOf(id)) {
        is Outcome.Failure -> template
        is Outcome.Success -> ReviewPrompt.of(id, template.value)
    }
}
