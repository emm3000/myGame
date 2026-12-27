package com.emm.mygame.ai.call.infrastructure

import com.emm.mygame.ai.call.domain.CallPrompt
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.PromptId
import com.emm.mygame.ai.run.infrastructure.PromptReader

class CallPromptReader(private val prompts: PromptReader) {
    fun read(id: PromptId): Outcome<CallPrompt> = when (val template: Outcome<String> = prompts.templateOf(id)) {
        is Outcome.Failure -> template
        is Outcome.Success -> CallPrompt.of(id, template.value)
    }
}
