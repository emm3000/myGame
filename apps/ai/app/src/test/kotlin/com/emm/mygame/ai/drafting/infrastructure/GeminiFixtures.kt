package com.emm.mygame.ai.drafting.infrastructure

import com.emm.mygame.ai.drafting.domain.DraftParameters
import com.emm.mygame.ai.drafting.domain.DraftRequest
import com.emm.mygame.ai.drafting.domain.ThinkingLevel
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.infrastructure.StubReply
import tools.jackson.databind.json.JsonMapper
import tools.jackson.databind.node.ObjectNode

val HYDROGEN: ModelId = ModelId("gemini-4-hydrogen")

private val fixtureJson: JsonMapper = JsonMapper.builder().build()

fun draftRequest(): DraftRequest = DraftRequest(
    model = HYDROGEN,
    prompt = "Write three later frames for give.",
    parameters = DraftParameters(
        maxOutputTokens = 8_000,
        thinkingLevel = ThinkingLevel.Medium,
        seed = 11,
        temperature = 1.0,
        topP = 0.95,
    ),
)

fun sentencesText(vararg sentences: String): String {
    val answer: ObjectNode = fixtureJson.createObjectNode()
    sentences.forEach(answer.putArray("sentences")::add)
    return fixtureJson.writeValueAsString(answer)
}

fun generateContentNaming(modelVersion: String, text: String): String {
    val body: ObjectNode = fixtureJson.createObjectNode()
    val candidate: ObjectNode = body.putArray("candidates").addObject()
    candidate.putObject("content").put("role", "model").putArray("parts").addObject().put("text", text)
    candidate.put("finishReason", "STOP")
    body.putObject("usageMetadata")
        .put("promptTokenCount", 1_904)
        .put("candidatesTokenCount", 61)
        .put("thoughtsTokenCount", 702)
        .put("totalTokenCount", 2_667)
    body.put("modelVersion", modelVersion)
    body.put("responseId", "mS0xaZ3hK")
    return fixtureJson.writeValueAsString(body)
}

fun geminiError(code: Int, status: String, retryDelay: String?): String {
    val error: ObjectNode = fixtureJson.createObjectNode().putObject("error")
        .put("code", code)
        .put("message", "The request was not served.")
        .put("status", status)
    if (retryDelay != null) {
        error.putArray("details").addObject()
            .put("@type", "type.googleapis.com/google.rpc.RetryInfo")
            .put("retryDelay", retryDelay)
    }
    return fixtureJson.writeValueAsString(error.let { fixtureJson.createObjectNode().set("error", it) })
}

fun geminiReply(status: Int, body: String): StubReply =
    StubReply(status = status, headers = emptyMap(), body = body, heldUntil = null)
