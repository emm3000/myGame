package com.emm.mygame.ai.contentreview.infrastructure

import com.emm.mygame.ai.contentreview.domain.ModelVerdict
import com.emm.mygame.ai.contentreview.domain.ReasoningEffort
import com.emm.mygame.ai.contentreview.domain.Verdict
import com.emm.mygame.ai.contentreview.domain.VerdictModel
import com.emm.mygame.ai.contentreview.domain.VerdictRequest
import com.emm.mygame.ai.run.domain.LimitTable
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.ModelLimits
import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RequestEnd
import com.emm.mygame.ai.run.domain.RunFailure
import com.emm.mygame.ai.run.domain.StatedLimits
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.HttpStatusCode
import org.springframework.http.MediaType
import org.springframework.web.client.RestClient
import org.springframework.web.client.RestClientException
import tools.jackson.core.JacksonException
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper
import tools.jackson.databind.node.ArrayNode
import tools.jackson.databind.node.ObjectNode
import java.time.Duration

private const val KEY_VARIABLE: String = "GROQ_API_KEY"
private const val CHAT_COMPLETIONS: String = "/openai/v1/chat/completions"
private val goneModelCodes: Set<String> = setOf("model_decommissioned", "model_not_found")
private val wireVerdicts: Map<String, Verdict> = mapOf(
    "ok" to Verdict.Ok,
    "gap_fit" to Verdict.GapFit,
    "card_sense" to Verdict.CardSense,
    "unadmitted_structure" to Verdict.UnadmittedStructure,
    "anchor_frame_copy" to Verdict.AnchorFrameCopy,
    "not_speech" to Verdict.NotSpeech,
)

private const val REQUESTS_PER_DAY_HEADER: String = "x-ratelimit-limit-requests"
private const val TOKENS_PER_MINUTE_HEADER: String = "x-ratelimit-limit-tokens"

private data class LimitHeader(val name: String, val value: String)

private data class GroqResponse(val status: HttpStatusCode, val headers: HttpHeaders, val body: String)

class GroqVerdictModel(
    private val client: RestClient,
    private val json: JsonMapper,
    private val environment: (String) -> String?,
    private val limits: LimitTable,
) : VerdictModel {
    override fun verdictOn(request: VerdictRequest): Outcome<ModelVerdict> {
        val key: String = environment(KEY_VARIABLE)?.takeIf(String::isNotEmpty)
            ?: return Outcome.Failure(RunFailure.KeyMissing(KEY_VARIABLE))
        val row: ModelLimits = limits.models[request.model]
            ?: return Outcome.Failure(RunFailure.ModelNotInLimitTable(request.model))
        val response: GroqResponse = send(key, request)
            ?: return Outcome.Failure(RunFailure.ModelUnreachable(request.model))
        return answerOf(request.model, row, response)
    }

    private fun send(key: String, request: VerdictRequest): GroqResponse? = try {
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

    private fun answerOf(model: ModelId, row: ModelLimits, response: GroqResponse): Outcome<ModelVerdict> {
        val body: JsonNode? = treeOrNull(response.body)
        val usage: RequestEnd = usageOf(body)
        val unreadable: LimitHeader? = unreadableLimitHeaderOf(response.headers)
        if (unreadable != null) {
            return Outcome.Failure(RunFailure.LimitHeaderUnreadable(model, unreadable.name, unreadable.value, usage))
        }
        val limitsCheck: Outcome<Unit> = row.checkStated(model, statedLimitsOf(response.headers), usage)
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

    private fun completionOf(model: ModelId, body: JsonNode?, usage: RequestEnd): Outcome<ModelVerdict> {
        val servedModel: ModelId? = body?.let(::servedModelOf)
        val verdict: Verdict? = body?.let(::verdictIn)
        return when {
            body == null || servedModel == null -> Outcome.Failure(RunFailure.AnswerOffSchema(model, usage))
            servedModel != model -> Outcome.Failure(RunFailure.ServedOtherModel(model, servedModel, usage))
            verdict == null -> Outcome.Failure(RunFailure.AnswerOffSchema(model, usage))
            else -> Outcome.Success(
                ModelVerdict(
                    verdict = verdict,
                    servedModel = servedModel,
                    fingerprint = body.path("system_fingerprint").takeIf(JsonNode::isString)?.stringValue(),
                    usage = usage,
                ),
            )
        }
    }

    private fun verdictIn(body: JsonNode): Verdict? {
        val content: JsonNode = body.path("choices").path(0).path("message").path("content")
        val answer: JsonNode? = if (content.isString) treeOrNull(content.stringValue()) else null
        val verdict: JsonNode = answer?.takeIf { node: JsonNode -> node.isObject && node.size() == 1 }
            ?.path("verdict") ?: return null
        return if (verdict.isString) wireVerdicts[verdict.stringValue()] else null
    }

    private fun treeOrNull(text: String): JsonNode? = try {
        json.readTree(text)
    } catch (ignored: JacksonException) {
        null
    }

    private fun bodyOf(request: VerdictRequest): String {
        val body: ObjectNode = json.createObjectNode()
        body.put("model", request.model.value)
        body.putArray("messages").addObject().put("role", "user").put("content", request.prompt)
        body.put("max_completion_tokens", request.parameters.maxCompletionTokens)
        body.put("reasoning_effort", wireEffortOf(request.parameters.reasoningEffort))
        body.put("seed", request.parameters.seed)
        body.put("temperature", request.parameters.temperature)
        body.put("top_p", request.parameters.topP)
        body.set("response_format", responseFormat())
        return json.writeValueAsString(body)
    }

    private fun responseFormat(): ObjectNode {
        val format: ObjectNode = json.createObjectNode().put("type", "json_schema")
        val schema: ObjectNode = format.putObject("json_schema")
            .put("name", "content_review_verdict")
            .put("strict", true)
            .putObject("schema")
            .put("type", "object")
            .put("additionalProperties", false)
        val verdictEnum: ArrayNode = schema.putObject("properties").putObject("verdict")
            .put("type", "string")
            .putArray("enum")
        wireVerdicts.keys.forEach(verdictEnum::add)
        schema.putArray("required").add("verdict")
        return format
    }
}

private fun usageOf(body: JsonNode?): RequestEnd {
    val total: JsonNode = body?.path("usage")?.path("total_tokens") ?: return RequestEnd.NoUsage
    val isCount: Boolean = total.isIntegralNumber && total.canConvertToLong() && total.longValue() >= 0
    return if (isCount) RequestEnd.WithUsage(total.longValue()) else RequestEnd.NoUsage
}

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

private fun unreadableLimitHeaderOf(headers: HttpHeaders): LimitHeader? =
    listOf(REQUESTS_PER_DAY_HEADER, TOKENS_PER_MINUTE_HEADER).firstNotNullOfOrNull { name: String ->
        headers.getFirst(name)?.takeIf { value: String -> value.toLongOrNull() == null }?.let { value: String ->
            LimitHeader(name, value)
        }
    }

private fun statedLimitsOf(headers: HttpHeaders): StatedLimits = StatedLimits(
    requestsPerDay = headers.getFirst(REQUESTS_PER_DAY_HEADER)?.toLongOrNull(),
    tokensPerMinute = headers.getFirst(TOKENS_PER_MINUTE_HEADER)?.toLongOrNull(),
)

private fun retryAfterOf(headers: HttpHeaders): Duration? =
    headers.getFirst(HttpHeaders.RETRY_AFTER)?.toLongOrNull()?.takeIf { seconds: Long -> seconds >= 0 }
        ?.let(Duration::ofSeconds)
