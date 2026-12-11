package com.emm.mygame.ai.sentencefeedback.infrastructure

import com.emm.mygame.ai.run.domain.ModelLimits
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RunFailure
import com.emm.mygame.ai.run.domain.Vendor
import com.emm.mygame.ai.run.infrastructure.GroqAnswer
import com.emm.mygame.ai.run.infrastructure.GroqChat
import com.emm.mygame.ai.run.infrastructure.GroqChatRequest
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackModel
import com.emm.mygame.ai.sentencefeedback.domain.FeedbackRequest
import com.emm.mygame.ai.sentencefeedback.domain.ModelFeedback
import com.emm.mygame.ai.sentencefeedback.domain.SentenceFeedback
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper
import tools.jackson.databind.node.ArrayNode
import tools.jackson.databind.node.ObjectNode

class GroqFeedbackModel(private val chat: GroqChat, private val json: JsonMapper) : FeedbackModel {
    override val vendor: Vendor = chat.vendor

    override fun feedbackOn(request: FeedbackRequest, limits: ModelLimits): Outcome<ModelFeedback> {
        val chatRequest = GroqChatRequest(
            model = request.model,
            prompt = request.prompt,
            parameters = request.parameters,
            schemaName = "sentence_feedback",
            schema = feedbackSchema(),
            limits = limits,
        )
        val answer: GroqAnswer = when (val completed: Outcome<GroqAnswer> = chat.complete(chatRequest)) {
            is Outcome.Failure -> return completed
            is Outcome.Success -> completed.value
        }
        val feedback: SentenceFeedback = feedbackIn(answer.content)
            ?: return Outcome.Failure(RunFailure.AnswerOffSchema(request.model, answer.usage))
        return Outcome.Success(
            ModelFeedback(
                feedback = feedback,
                servedModel = answer.servedModel,
                usage = answer.usage,
                promptTokens = answer.promptTokens,
                cachedTokens = answer.cachedTokens,
                completionTokens = answer.completionTokens,
            ),
        )
    }

    private fun feedbackSchema(): ObjectNode {
        val schema: ObjectNode = json.createObjectNode().put("type", "object").put("additionalProperties", false)
        val properties: ObjectNode = schema.putObject("properties")
        val kinds: ArrayNode = properties.putObject("kind").put("type", "string").putArray("enum")
        kindNames.forEach(kinds::add)
        properties.putObject("correction").putArray("type").add("string").add("null")
        schema.putArray("required").add("kind").add("correction")
        return schema
    }
}

private const val NATURAL: String = "natural"
private const val CORRECTED: String = "corrected"
private const val UNCLEAR: String = "unclear"
private val kindNames: List<String> = listOf(NATURAL, CORRECTED, UNCLEAR)

private fun feedbackIn(content: JsonNode): SentenceFeedback? {
    val kind: JsonNode = content.path("kind")
    val correction: JsonNode = content.path("correction")
    if (content.size() != 2 || !kind.isString) return null
    val correctionText: String? = if (correction.isString) correction.stringValue() else null
    return when (kind.stringValue()) {
        NATURAL -> SentenceFeedback.Natural.takeIf { correction.isNull }
        UNCLEAR -> SentenceFeedback.Unclear.takeIf { correction.isNull }
        CORRECTED -> correctionText?.takeIf(String::isNotBlank)?.let(SentenceFeedback::Corrected)
        else -> null
    }
}
