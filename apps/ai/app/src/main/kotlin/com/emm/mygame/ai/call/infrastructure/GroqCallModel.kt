package com.emm.mygame.ai.call.infrastructure

import com.emm.mygame.ai.call.domain.CallModel
import com.emm.mygame.ai.call.domain.CallRequest
import com.emm.mygame.ai.call.domain.ModelLine
import com.emm.mygame.ai.run.domain.ModelLimits
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RunFailure
import com.emm.mygame.ai.run.domain.Vendor
import com.emm.mygame.ai.run.domain.orReturn
import com.emm.mygame.ai.run.infrastructure.GroqAnswer
import com.emm.mygame.ai.run.infrastructure.GroqChat
import com.emm.mygame.ai.run.infrastructure.GroqChatRequest
import com.emm.mygame.ai.run.infrastructure.textAt
import tools.jackson.databind.json.JsonMapper
import tools.jackson.databind.node.ObjectNode

private const val LINE_FIELD: String = "line"

class GroqCallModel(private val chat: GroqChat, private val json: JsonMapper) : CallModel {
    override val vendor: Vendor = chat.vendor

    override fun lineOn(request: CallRequest, limits: ModelLimits): Outcome<ModelLine> {
        val chatRequest = GroqChatRequest(
            model = request.model,
            prompt = request.prompt,
            parameters = request.parameters,
            schemaName = "caller_line",
            schema = lineSchema(),
            limits = limits,
        )
        val answer: GroqAnswer = chat.complete(chatRequest).orReturn { return it }
        val line: String = answer.content.takeIf { content -> content.size() == 1 }?.textAt(LINE_FIELD)
            ?: return Outcome.Failure(
                RunFailure.AnswerOffSchema(request.model, answer.usage, requestsLeft = answer.requestsLeft),
            )
        return Outcome.Success(
            ModelLine(
                line = line,
                servedModel = answer.servedModel,
                usage = answer.usage,
                promptTokens = answer.promptTokens,
                cachedTokens = answer.cachedTokens,
                completionTokens = answer.completionTokens,
                requestsLeft = answer.requestsLeft,
            ),
        )
    }

    private fun lineSchema(): ObjectNode {
        val schema: ObjectNode = json.createObjectNode().put("type", "object").put("additionalProperties", false)
        schema.putObject("properties").putObject(LINE_FIELD).put("type", "string")
        schema.putArray("required").add(LINE_FIELD)
        return schema
    }
}
