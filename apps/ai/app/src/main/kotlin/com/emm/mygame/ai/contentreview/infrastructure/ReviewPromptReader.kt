package com.emm.mygame.ai.contentreview.infrastructure

import com.emm.mygame.ai.contentreview.domain.Prompt
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.PromptId
import com.emm.mygame.ai.run.infrastructure.PromptReader

class ReviewPromptReader(private val prompts: PromptReader) {
    fun read(id: PromptId): Outcome<Prompt> = when (val template: Outcome<String> = prompts.templateOf(id)) {
        is Outcome.Failure -> template
        is Outcome.Success -> Prompt.of(id, template.value)
    }
}
