package com.emm.mygame.ai.contentreview.infrastructure

import com.emm.mygame.ai.contentreview.domain.ContentReviewFailure
import com.emm.mygame.ai.contentreview.domain.Prompt
import com.emm.mygame.ai.contentreview.domain.PromptId
import com.emm.mygame.ai.run.domain.Outcome
import java.io.InputStream

private val promptIdPattern: Regex = Regex("[a-z0-9]+(-[a-z0-9]+)*")

class PromptReader(private val resources: ClassLoader) {

    fun read(id: PromptId): Outcome<Prompt> = when (val template: Outcome<String> = templateOf(id)) {
        is Outcome.Failure -> template
        is Outcome.Success -> Prompt.of(id, template.value)
    }

    fun templateOf(id: PromptId): Outcome<String> {
        val file: InputStream = id.value.takeIf(promptIdPattern::matches)
            ?.let { name: String -> resources.getResourceAsStream("prompts/$name.txt") }
            ?: return Outcome.Failure(ContentReviewFailure.PromptUnknown(id))
        return Outcome.Success(file.use { stream: InputStream -> stream.readAllBytes().decodeToString() })
    }
}
