package com.emm.mygame.ai.sentencefeedback.infrastructure

import com.emm.mygame.ai.contentreview.domain.PromptId
import com.emm.mygame.ai.contentreview.infrastructure.PromptReader
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackPrompt

class FeedbackPromptReader(private val prompts: PromptReader) {
    fun read(id: PromptId): Outcome<FeedbackPrompt> = when (val template: Outcome<String> = prompts.templateOf(id)) {
        is Outcome.Failure -> template
        is Outcome.Success -> FeedbackPrompt.of(id, template.value)
    }
}
