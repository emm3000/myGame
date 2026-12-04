package com.emm.mygame.ai.drafting.infrastructure

import com.emm.mygame.ai.contentreview.domain.PromptId
import com.emm.mygame.ai.contentreview.infrastructure.PromptReader
import com.emm.mygame.ai.drafting.domain.DraftPrompt
import com.emm.mygame.ai.run.domain.Outcome

class DraftPromptReader(private val prompts: PromptReader) {
    fun read(id: PromptId): Outcome<DraftPrompt> = when (val template: Outcome<String> = prompts.templateOf(id)) {
        is Outcome.Failure -> template
        is Outcome.Success -> DraftPrompt.of(id, template.value)
    }
}
