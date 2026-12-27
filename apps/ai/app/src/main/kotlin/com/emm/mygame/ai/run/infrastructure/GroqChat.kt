package com.emm.mygame.ai.run.infrastructure

import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.ModelLimits
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.TokenUsage
import com.emm.mygame.ai.run.domain.RunFailure
import com.emm.mygame.ai.run.domain.RunFailure.AnswerOffSchema.RefusedGeneration
import com.emm.mygame.ai.run.domain.StatedLimits
import com.emm.mygame.ai.run.domain.Vendor
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.HttpStatusCode
import org.springframework.http.MediaType
import org.springframework.web.client.RestClient
import org.springframework.web.client.RestClientException
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper
import tools.jackson.databind.node.ObjectNode
import java.net.URI
import java.time.Duration

internal val groqBaseUrl: URI = URI("https://api.groq.com")

private const val KEY_VARIABLE: String = "GROQ_API_KEY"
private const val CHAT_COMPLETIONS: String = "/openai/v1/chat/completions"
private val goneModelCodes: Set<String> = setOf("model_decommissioned", "model_not_found")

private const val REQUESTS_PER_DAY_HEADER: String = "x-ratelimit-limit-requests"
private const val REQUESTS_LEFT_HEADER: String = "x-ratelimit-remaining-requests"
private const val TOKENS_PER_MINUTE_HEADER: String = "x-ratelimit-limit-tokens"

private data class GroqResponse(val status: HttpStatusCode, val headers: HttpHeaders, val body: String)

class GroqChat(
    private val client: RestClient,
    private val json: JsonMapper,
    private val environment: (String) -> String?,
) {
    val vendor: Vendor = Vendor("Groq")

    fun complete(request: GroqChatRequest): Outcome<GroqAnswer> {
        val key: String = environment(KEY_VARIABLE)?.takeIf(String::isNotEmpty)
            ?: return Outcome.Failure(RunFailure.KeyMissing(KEY_VARIABLE))
        val response: GroqResponse = send(key, request)
            ?: return Outcome.Failure(RunFailure.ModelUnreachable(request.model))
        return answerOf(request.model, request.limits, response)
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

    private fun answerOf(model: ModelId, modelLimits: ModelLimits, response: GroqResponse): Outcome<GroqAnswer> {
        val body: JsonNode? = treeOrNull { json.readTree(response.body) }
        val usage: TokenUsage = usageOf(body)
        val requestsLeft: Long? = countIn(response.headers, REQUESTS_LEFT_HEADER)
        val refused: RefusedGeneration? = refusedGenerationOf(response.status, body)
        val limitsCheck: Outcome<Unit> = modelLimits.checkStated(model, statedLimitsOf(response.headers))
        if (limitsCheck is Outcome.Failure) return limitsCheck
        return when {
            response.status.is2xxSuccessful -> completionOf(model, body, usage, requestsLeft)
            response.status.isSameCodeAs(HttpStatus.TOO_MANY_REQUESTS) ->
                Outcome.Failure(RunFailure.RateLimited(model, retryAfterOf(response.headers)))
            errorCodeOf(body) in goneModelCodes -> Outcome.Failure(RunFailure.ModelGone(model))
            response.status.is5xxServerError -> Outcome.Failure(RunFailure.ModelUnreachable(model))
            refused != null ->
                Outcome.Failure(RunFailure.AnswerOffSchema(model, TokenUsage.NoUsage, refused, requestsLeft))
            else -> Outcome.Failure(RunFailure.RequestRejected(model, response.status.value(), errorCodeOf(body)))
        }
    }

    private fun completionOf(
        model: ModelId,
        body: JsonNode?,
        usage: TokenUsage,
        requestsLeft: Long?,
    ): Outcome<GroqAnswer> {
        val offSchema = RunFailure.AnswerOffSchema(model, usage, requestsLeft = requestsLeft)
        val servedModel: ModelId? = body?.let(::servedModelOf)
        val content: JsonNode? = body?.let(::contentObjectOf)
        return when {
            body == null || servedModel == null -> Outcome.Failure(offSchema)
            servedModel != model -> Outcome.Failure(RunFailure.ServedOtherModel(model, servedModel))
            content == null -> Outcome.Failure(offSchema)
            else -> Outcome.Success(
                GroqAnswer(
                    content = content,
                    servedModel = servedModel,
                    fingerprint = body.path("system_fingerprint").takeIf(JsonNode::isString)?.stringValue(),
                    usage = usage,
                    promptTokens = countOf(body.path("usage").path("prompt_tokens")),
                    cachedTokens = countOf(body.path("usage").path("prompt_tokens_details").path("cached_tokens")),
                    completionTokens = countOf(body.path("usage").path("completion_tokens")),
                    requestsLeft = requestsLeft,
                ),
            )
        }
    }

    private fun contentObjectOf(body: JsonNode): JsonNode? {
        val content: JsonNode = body.path("choices").path(0).path("message").path("content")
        val answer: JsonNode? = if (content.isString) treeOrNull { json.readTree(content.stringValue()) } else null
        return answer?.takeIf(JsonNode::isObject)
    }

    private fun bodyOf(request: GroqChatRequest): String {
        val body: ObjectNode = json.createObjectNode()
        body.put("model", request.model.value)
        body.putArray("messages").addObject().put("role", "user").put("content", request.prompt)
        body.put("max_completion_tokens", request.parameters.maxCompletionTokens)
        body.put("reasoning_effort", namesByReasoningEffort.getValue(request.parameters.reasoningEffort))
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

private fun usageOf(body: JsonNode?): TokenUsage {
    val total: JsonNode = body?.path("usage")?.path("total_tokens") ?: return TokenUsage.NoUsage
    return if (total.isCount()) TokenUsage.WithUsage(total.longValue()) else TokenUsage.NoUsage
}

private fun countOf(node: JsonNode): Long? = if (node.isCount()) node.longValue() else null

private fun JsonNode.isCount(): Boolean = isIntegralNumber && canConvertToLong() && longValue() >= 0

private fun errorCodeOf(body: JsonNode?): String? = errorTextOf(body, "code")

private fun errorTextOf(body: JsonNode?, key: String): String? {
    val text: JsonNode = body?.path("error")?.path(key) ?: return null
    return if (text.isString) text.stringValue() else null
}

private fun refusedGenerationOf(status: HttpStatusCode, body: JsonNode?): RefusedGeneration? {
    if (!status.isSameCodeAs(HttpStatus.BAD_REQUEST)) return null
    val failedGeneration: String = errorTextOf(body, "failed_generation") ?: return null
    return RefusedGeneration(
        errorCode = errorCodeOf(body),
        errorMessage = errorTextOf(body, "message"),
        failedGeneration = failedGeneration,
    )
}

private fun servedModelOf(body: JsonNode): ModelId? {
    val served: JsonNode = body.path("model")
    return if (served.isString && served.stringValue().isNotBlank()) ModelId(served.stringValue()) else null
}

private fun statedLimitsOf(headers: HttpHeaders): StatedLimits = StatedLimits(
    requestsPerDay = countIn(headers, REQUESTS_PER_DAY_HEADER),
    tokensPerMinute = countIn(headers, TOKENS_PER_MINUTE_HEADER),
)

private fun countIn(headers: HttpHeaders, name: String): Long? = headers.getFirst(name)?.toLongOrNull()

private fun retryAfterOf(headers: HttpHeaders): Duration? =
    headers.getFirst(HttpHeaders.RETRY_AFTER)?.toLongOrNull()?.takeIf { seconds: Long -> seconds >= 0 }
        ?.let(Duration::ofSeconds)
