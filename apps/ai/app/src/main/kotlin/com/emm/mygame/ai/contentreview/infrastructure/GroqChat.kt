package com.emm.mygame.ai.contentreview.infrastructure

import com.emm.mygame.ai.contentreview.domain.ReasoningEffort
import com.emm.mygame.ai.run.domain.LimitTable
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.ModelLimits
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RequestEnd
import com.emm.mygame.ai.run.domain.RunFailure
import com.emm.mygame.ai.run.domain.StatedLimits
import com.emm.mygame.ai.run.domain.Vendor
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.HttpStatusCode
import org.springframework.http.MediaType
import org.springframework.web.client.RestClient
import org.springframework.web.client.RestClientException
import tools.jackson.core.JacksonException
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper
import tools.jackson.databind.node.ObjectNode
import java.time.Duration

private const val KEY_VARIABLE: String = "GROQ_API_KEY"
private const val CHAT_COMPLETIONS: String = "/openai/v1/chat/completions"
private val goneModelCodes: Set<String> = setOf("model_decommissioned", "model_not_found")

private const val REQUESTS_PER_DAY_HEADER: String = "x-ratelimit-limit-requests"
private const val TOKENS_PER_MINUTE_HEADER: String = "x-ratelimit-limit-tokens"

private data class GroqResponse(val status: HttpStatusCode, val headers: HttpHeaders, val body: String)

class GroqChat(
    private val client: RestClient,
    private val json: JsonMapper,
    private val environment: (String) -> String?,
    private val limits: LimitTable,
) {
    val vendor: Vendor = Vendor("Groq")

    fun complete(request: GroqChatRequest): Outcome<GroqAnswer> {
        val key: String = environment(KEY_VARIABLE)?.takeIf(String::isNotEmpty)
            ?: return Outcome.Failure(RunFailure.KeyMissing(KEY_VARIABLE))
        val response: GroqResponse = send(key, request)
            ?: return Outcome.Failure(RunFailure.ModelUnreachable(request.model))
        return answerOf(request.model, limits.models.getValue(request.model), response)
    }

    private fun send(key: String, request: GroqChatRequest): GroqResponse? = try {
        client.post()
            .uri(CHAT_COMPLETIONS)
            .header(HttpHeaders.AUTHORIZATION, "Bearer $key")
            .contentType(MediaType.APPLICATION_JSON)
            .body(bodyOf(request))
            .exchange { _, response ->
                GroqResponse(response.statusCode, response.headers, response.body.readAllBytes().decodeToString())
            }
    } catch (ignored: RestClientException) {
        null
    }

    private fun answerOf(model: ModelId, row: ModelLimits, response: GroqResponse): Outcome<GroqAnswer> {
        val body: JsonNode? = treeOrNull(response.body)
        val usage: RequestEnd = usageOf(body)
        val limitsCheck: Outcome<Unit> = row.checkStated(model, statedLimitsOf(response.headers))
        if (limitsCheck is Outcome.Failure) return limitsCheck
        return when {
            response.status.is2xxSuccessful -> completionOf(model, body, usage)
            response.status.isSameCodeAs(HttpStatus.TOO_MANY_REQUESTS) ->
                Outcome.Failure(RunFailure.RateLimited(model, retryAfterOf(response.headers)))
            errorCodeOf(body) in goneModelCodes -> Outcome.Failure(RunFailure.ModelGone(model))
            response.status.is5xxServerError -> Outcome.Failure(RunFailure.ModelUnreachable(model))
            else -> Outcome.Failure(RunFailure.RequestRejected(model))
        }
    }

    private fun completionOf(model: ModelId, body: JsonNode?, usage: RequestEnd): Outcome<GroqAnswer> {
        val servedModel: ModelId? = body?.let(::servedModelOf)
        val content: JsonNode? = body?.let(::contentObjectOf)
        return when {
            body == null || servedModel == null -> Outcome.Failure(RunFailure.AnswerOffSchema(model, usage))
            servedModel != model -> Outcome.Failure(RunFailure.ServedOtherModel(model, servedModel))
            content == null -> Outcome.Failure(RunFailure.AnswerOffSchema(model, usage))
            else -> Outcome.Success(
                GroqAnswer(
                    content = content,
                    servedModel = servedModel,
                    fingerprint = body.path("system_fingerprint").takeIf(JsonNode::isString)?.stringValue(),
                    usage = usage,
                    promptTokens = countOf(body.path("usage").path("prompt_tokens")),
                    cachedTokens = countOf(body.path("usage").path("prompt_tokens_details").path("cached_tokens")),
                    completionTokens = countOf(body.path("usage").path("completion_tokens")),
                ),
            )
        }
    }

    private fun contentObjectOf(body: JsonNode): JsonNode? {
        val content: JsonNode = body.path("choices").path(0).path("message").path("content")
        val answer: JsonNode? = if (content.isString) treeOrNull(content.stringValue()) else null
        return answer?.takeIf(JsonNode::isObject)
    }

    private fun treeOrNull(text: String): JsonNode? = try {
        json.readTree(text)
    } catch (ignored: JacksonException) {
        null
    }

    private fun bodyOf(request: GroqChatRequest): String {
        val body: ObjectNode = json.createObjectNode()
        body.put("model", request.model.value)
        body.putArray("messages").addObject().put("role", "user").put("content", request.prompt)
        body.put("max_completion_tokens", request.parameters.maxCompletionTokens)
        body.put("reasoning_effort", wireEffortOf(request.parameters.reasoningEffort))
        body.put("seed", request.parameters.seed)
        body.put("temperature", request.parameters.temperature)
        body.put("top_p", request.parameters.topP)
        val format: ObjectNode = body.putObject("response_format").put("type", "json_schema")
        format.putObject("json_schema")
            .put("name", request.schemaName)
            .put("strict", true)
            .set("schema", request.schema)
        return json.writeValueAsString(body)
    }
}

private fun usageOf(body: JsonNode?): RequestEnd {
    val total: JsonNode = body?.path("usage")?.path("total_tokens") ?: return RequestEnd.NoUsage
    return if (total.isCount()) RequestEnd.WithUsage(total.longValue()) else RequestEnd.NoUsage
}

private fun countOf(node: JsonNode): Long? = if (node.isCount()) node.longValue() else null

private fun JsonNode.isCount(): Boolean = isIntegralNumber && canConvertToLong() && longValue() >= 0

private fun errorCodeOf(body: JsonNode?): String? {
    val code: JsonNode = body?.path("error")?.path("code") ?: return null
    return if (code.isString) code.stringValue() else null
}

private fun servedModelOf(body: JsonNode): ModelId? {
    val served: JsonNode = body.path("model")
    return if (served.isString && served.stringValue().isNotBlank()) ModelId(served.stringValue()) else null
}

private fun wireEffortOf(effort: ReasoningEffort): String = when (effort) {
    ReasoningEffort.Low -> "low"
    ReasoningEffort.Medium -> "medium"
    ReasoningEffort.High -> "high"
}

private fun statedLimitsOf(headers: HttpHeaders): StatedLimits = StatedLimits(
    requestsPerDay = headers.getFirst(REQUESTS_PER_DAY_HEADER)?.toLongOrNull(),
    tokensPerMinute = headers.getFirst(TOKENS_PER_MINUTE_HEADER)?.toLongOrNull(),
)

private fun retryAfterOf(headers: HttpHeaders): Duration? =
    headers.getFirst(HttpHeaders.RETRY_AFTER)?.toLongOrNull()?.takeIf { seconds: Long -> seconds >= 0 }
        ?.let(Duration::ofSeconds)
