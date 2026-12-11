package com.emm.mygame.ai.drafting.infrastructure

import com.emm.mygame.ai.drafting.domain.DraftModel
import com.emm.mygame.ai.drafting.domain.DraftRequest
import com.emm.mygame.ai.drafting.domain.ModelDrafts
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.TokenUsage
import com.emm.mygame.ai.run.domain.RunFailure
import com.emm.mygame.ai.run.domain.Vendor
import com.emm.mygame.ai.run.infrastructure.treeOrNull
import org.springframework.http.HttpStatus
import org.springframework.http.HttpStatusCode
import org.springframework.http.MediaType
import org.springframework.web.client.RestClient
import org.springframework.web.client.RestClientException
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper
import tools.jackson.databind.node.ObjectNode
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Duration

private const val KEY_VARIABLE: String = "GEMINI_API_KEY"
private const val KEY_HEADER: String = "x-goog-api-key"
private const val SENTENCES_A_BRIEF: Int = 3
private const val RETRY_INFO_TYPE: String = "type.googleapis.com/google.rpc.RetryInfo"
private val largestLongSeconds: BigDecimal = BigDecimal.valueOf(Long.MAX_VALUE)

private data class GeminiResponse(val status: HttpStatusCode, val body: String)

class GeminiDraftModel(
    private val client: RestClient,
    private val json: JsonMapper,
    private val environment: (String) -> String?,
) : DraftModel {
    override val vendor: Vendor = Vendor("Google")

    override fun draftsOn(request: DraftRequest): Outcome<ModelDrafts> {
        val key: String = environment(KEY_VARIABLE)?.takeIf(String::isNotEmpty)
            ?: return Outcome.Failure(RunFailure.KeyMissing(KEY_VARIABLE))
        val response: GeminiResponse = send(key, request)
            ?: return Outcome.Failure(RunFailure.ModelUnreachable(request.model))
        return answerOf(request.model, response)
    }

    private fun send(key: String, request: DraftRequest): GeminiResponse? = try {
        client.post()
            .uri("/v1beta/models/{model}:generateContent", request.model.value)
            .header(KEY_HEADER, key)
            .contentType(MediaType.APPLICATION_JSON)
            .body(bodyOf(request))
            .exchange { _, response ->
                GeminiResponse(response.statusCode, response.body.readAllBytes().decodeToString())
            }
    } catch (ignored: RestClientException) {
        null
    }

    private fun answerOf(model: ModelId, response: GeminiResponse): Outcome<ModelDrafts> {
        val body: JsonNode? = treeOrNull { json.readTree(response.body) }
        return when {
            response.status.is2xxSuccessful -> draftsOf(model, body)
            response.status.isSameCodeAs(HttpStatus.TOO_MANY_REQUESTS) ->
                Outcome.Failure(RunFailure.RateLimited(model, retryDelayOf(body)))
            response.status.isSameCodeAs(HttpStatus.NOT_FOUND) -> Outcome.Failure(RunFailure.ModelGone(model))
            response.status.is5xxServerError -> Outcome.Failure(RunFailure.ModelUnreachable(model))
            else -> Outcome.Failure(RunFailure.RequestRejected(model, response.status.value(), errorStatusOf(body)))
        }
    }

    private fun draftsOf(model: ModelId, body: JsonNode?): Outcome<ModelDrafts> {
        val usage: TokenUsage = usageOf(body)
        val servedModel: ModelId? = body?.let(::servedModelOf)
        val sentences: List<String>? = body?.let(::sentencesIn)
        return when {
            servedModel == null -> Outcome.Failure(RunFailure.AnswerOffSchema(model, usage))
            servedModel != model -> Outcome.Failure(RunFailure.ServedOtherModel(model, servedModel))
            sentences == null -> Outcome.Failure(RunFailure.AnswerOffSchema(model, usage))
            else -> Outcome.Success(ModelDrafts(sentences = sentences, servedModel = servedModel, usage = usage))
        }
    }

    private fun sentencesIn(body: JsonNode): List<String>? {
        val parts: List<JsonNode> = body.path("candidates").path(0).path("content").path("parts").values().toList()
        val texts: List<JsonNode> = parts.map { part: JsonNode -> part.path("text") }
        if (texts.isEmpty() || !texts.all(JsonNode::isString)) return null
        val text: String = texts.joinToString("") { part: JsonNode -> part.stringValue() }
        val answer: JsonNode = treeOrNull { json.readTree(text) }
            ?.takeIf { node: JsonNode -> node.isObject && node.size() == 1 } ?: return null
        val sentences: List<JsonNode> = answer.path("sentences").values().toList()
        val isOnSchema: Boolean = sentences.size == SENTENCES_A_BRIEF &&
            sentences.all { sentence: JsonNode -> sentence.isString && sentence.stringValue().isNotBlank() }
        return if (isOnSchema) sentences.map(JsonNode::stringValue) else null
    }

    private fun bodyOf(request: DraftRequest): String {
        val body: ObjectNode = json.createObjectNode()
        body.putArray("contents").addObject().put("role", "user")
            .putArray("parts").addObject().put("text", request.prompt)
        val config: ObjectNode = body.putObject("generationConfig")
            .put("maxOutputTokens", request.parameters.maxOutputTokens)
            .put("seed", request.parameters.seed)
            .put("temperature", request.parameters.temperature)
            .put("topP", request.parameters.topP)
            .put("responseMimeType", "application/json")
        val thinkingLevel: String = namesByThinkingLevel.getValue(request.parameters.thinkingLevel)
        config.putObject("thinkingConfig").put("thinkingLevel", thinkingLevel)
        config.set("responseJsonSchema", sentencesSchema())
        return json.writeValueAsString(body)
    }

    private fun sentencesSchema(): ObjectNode {
        val schema: ObjectNode = json.createObjectNode().put("type", "object").put("additionalProperties", false)
        schema.putObject("properties").putObject("sentences")
            .put("type", "array")
            .put("minItems", SENTENCES_A_BRIEF)
            .put("maxItems", SENTENCES_A_BRIEF)
            .putObject("items").put("type", "string")
        schema.putArray("required").add("sentences")
        return schema
    }
}

private fun usageOf(body: JsonNode?): TokenUsage {
    val total: JsonNode = body?.path("usageMetadata")?.path("totalTokenCount") ?: return TokenUsage.NoUsage
    val isCount: Boolean = total.isIntegralNumber && total.canConvertToLong() && total.longValue() >= 0
    return if (isCount) TokenUsage.WithUsage(total.longValue()) else TokenUsage.NoUsage
}

private fun errorStatusOf(body: JsonNode?): String? {
    val status: JsonNode = body?.path("error")?.path("status") ?: return null
    return if (status.isString) status.stringValue() else null
}

private fun servedModelOf(body: JsonNode): ModelId? {
    val served: JsonNode = body.path("modelVersion")
    return if (served.isString && served.stringValue().isNotBlank()) ModelId(served.stringValue()) else null
}

private fun retryDelayOf(body: JsonNode?): Duration? {
    val details: List<JsonNode> = body?.path("error")?.path("details")?.values()?.toList().orEmpty()
    val retryInfo: JsonNode? =
        details.firstOrNull { detail: JsonNode -> detail.path("@type").asString("") == RETRY_INFO_TYPE }
    val delay: JsonNode = retryInfo?.path("retryDelay")?.takeIf(JsonNode::isString) ?: return null
    val wholeSeconds: BigDecimal = delay.stringValue().removeSuffix("s").toBigDecimalOrNull()
        ?.takeIf { value: BigDecimal -> value.signum() >= 0 }
        ?.setScale(0, RoundingMode.CEILING)
        ?.takeIf { value: BigDecimal -> value <= largestLongSeconds } ?: return null
    return Duration.ofSeconds(wholeSeconds.longValueExact())
}
