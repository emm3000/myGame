package com.emm.mygame.ai.run.infrastructure

import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.PromptId
import com.emm.mygame.ai.run.domain.RunFailure
import java.io.InputStream

private val promptIdPattern: Regex = Regex("[a-z0-9]+(-[a-z0-9]+)*")

class PromptReader(private val resources: ClassLoader) {
    fun templateOf(id: PromptId): Outcome<String> {
        val file: InputStream = id.value.takeIf(promptIdPattern::matches)
            ?.let { name: String -> resources.getResourceAsStream("prompts/$name.txt") }
            ?: return Outcome.Failure(RunFailure.PromptUnknown(id))
        return Outcome.Success(file.use { stream: InputStream -> stream.readAllBytes().decodeToString() })
    }
}
