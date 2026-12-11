package com.emm.mygame.ai.contentreview.infrastructure

import com.emm.mygame.ai.contentreview.domain.ModelVerdict
import com.emm.mygame.ai.contentreview.domain.Verdict
import com.emm.mygame.ai.contentreview.domain.VerdictModel
import com.emm.mygame.ai.contentreview.domain.VerdictRequest
import com.emm.mygame.ai.run.domain.ModelLimits
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RunFailure
import com.emm.mygame.ai.run.domain.Vendor
import com.emm.mygame.ai.run.infrastructure.GroqAnswer
import com.emm.mygame.ai.run.infrastructure.GroqChat
import com.emm.mygame.ai.run.infrastructure.GroqChatRequest
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper
import tools.jackson.databind.node.ArrayNode
import tools.jackson.databind.node.ObjectNode

class GroqVerdictModel(private val chat: GroqChat, private val json: JsonMapper) : VerdictModel {
    override val vendor: Vendor = chat.vendor

    override fun verdictOn(request: VerdictRequest, limits: ModelLimits): Outcome<ModelVerdict> {
        val chatRequest = GroqChatRequest(
            model = request.model,
            prompt = request.prompt,
            parameters = request.parameters,
            schemaName = "content_review_verdict",
            schema = verdictSchema(),
            limits = limits,
        )
        val answer: GroqAnswer = when (val completed: Outcome<GroqAnswer> = chat.complete(chatRequest)) {
            is Outcome.Failure -> return completed
            is Outcome.Success -> completed.value
        }
        val verdict: Verdict = verdictIn(answer.content)
            ?: return Outcome.Failure(RunFailure.AnswerOffSchema(request.model, answer.usage))
        return Outcome.Success(
            ModelVerdict(
                verdict = verdict,
                servedModel = answer.servedModel,
                fingerprint = answer.fingerprint,
                usage = answer.usage,
            ),
        )
    }

    private fun verdictSchema(): ObjectNode {
        val schema: ObjectNode = json.createObjectNode().put("type", "object").put("additionalProperties", false)
        val verdictEnum: ArrayNode = schema.putObject("properties").putObject("verdict")
            .put("type", "string")
            .putArray("enum")
        verdictsByName.keys.forEach(verdictEnum::add)
        schema.putArray("required").add("verdict")
        return schema
    }
}

private fun verdictIn(content: JsonNode): Verdict? {
    if (content.size() != 1) return null
    val verdict: JsonNode = content.path("verdict")
    return if (verdict.isString) verdictsByName[verdict.stringValue()] else null
}
