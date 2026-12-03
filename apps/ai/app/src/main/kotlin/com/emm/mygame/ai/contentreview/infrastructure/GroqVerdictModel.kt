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
import org.springframework.http.client.JdkClientHttpRequestFactory
import org.springframework.web.client.RestClient
import org.springframework.web.client.RestClientException
import tools.jackson.core.JacksonException
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper
import tools.jackson.databind.node.ObjectNode
import java.net.URI
import java.net.http.HttpClient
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

private data class GroqResponse(val status: HttpStatusCode, val headers: HttpHeaders, val body: String)

class GroqVerdictModel(
    baseUrl: URI,
    readTimeout: Duration,
    private val environment: (String) -> String?,
    private val limits: LimitTable,
) : VerdictModel {
    private val json: JsonMapper = JsonMapper.builder().build()
    private val client: RestClient = RestClient.builder()
        .baseUrl(baseUrl.toString())
        .requestFactory(
            JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(readTimeout).build())
                .apply { setReadTimeout(readTimeout) },
        )
        .build()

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

    private fun answerOf(model: ModelId, row: ModelLimits, response: GroqResponse): Outcome<ModelVerdict> = when {
        response.status.is2xxSuccessful -> completionOf(model, row, response)
        response.status.isSameCodeAs(HttpStatus.TOO_MANY_REQUESTS) ->
            Outcome.Failure(RunFailure.RateLimited(model, retryAfterOf(response.headers)))
        errorCodeOf(response.body) in goneModelCodes -> Outcome.Failure(RunFailure.ModelGone(model))
        response.status.is5xxServerError -> Outcome.Failure(RunFailure.ModelUnreachable(model))
        else -> Outcome.Failure(RunFailure.RequestRejected(model))
    }

    private fun completionOf(model: ModelId, row: ModelLimits, response: GroqResponse): Outcome<ModelVerdict> {
        val stated: StatedLimits? = statedLimitsOf(response.headers)
        val limitsCheck: Outcome<Unit> = if (stated == null) Outcome.Success(Unit) else row.checkStated(model, stated)
        if (limitsCheck is Outcome.Failure) return limitsCheck
        val body: JsonNode? = treeOrNull(response.body)
        val servedModel: ModelId? = body?.let(::servedModelOf)
        val verdict: Verdict? = body?.let(::verdictIn)
        return when {
            body == null || servedModel == null -> Outcome.Failure(RunFailure.AnswerOffSchema(model))
            servedModel != model -> Outcome.Failure(RunFailure.ServedOtherModel(model, servedModel))
            verdict == null -> Outcome.Failure(RunFailure.AnswerOffSchema(model))
            else -> Outcome.Success(
                ModelVerdict(
                    verdict = verdict,
                    servedModel = servedModel,
                    fingerprint = body.path("system_fingerprint").takeIf(JsonNode::isString)?.stringValue(),
                    usage = usageOf(body),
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

    private fun usageOf(body: JsonNode): RequestEnd {
        val total: JsonNode = body.path("usage").path("total_tokens")
        val isCount: Boolean = total.isIntegralNumber && total.canConvertToLong() && total.longValue() >= 0
        return if (isCount) RequestEnd.WithUsage(total.longValue()) else RequestEnd.NoUsage
    }

    private fun errorCodeOf(body: String): String? {
        val code: JsonNode = treeOrNull(body)?.path("error")?.path("code") ?: return null
        return if (code.isString) code.stringValue() else null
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
        val verdictEnum = schema.putObject("properties").putObject("verdict").put("type", "string").putArray("enum")
        wireVerdicts.keys.forEach(verdictEnum::add)
        schema.putArray("required").add("verdict")
        return format
    }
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

private fun statedLimitsOf(headers: HttpHeaders): StatedLimits? {
    val requestsPerDay: Long = headers.getFirst("x-ratelimit-limit-requests")?.toLongOrNull() ?: return null
    val tokensPerMinute: Long = headers.getFirst("x-ratelimit-limit-tokens")?.toLongOrNull() ?: return null
    return StatedLimits(requestsPerDay = requestsPerDay, tokensPerMinute = tokensPerMinute)
}

private fun retryAfterOf(headers: HttpHeaders): Duration? =
    headers.getFirst(HttpHeaders.RETRY_AFTER)?.toLongOrNull()?.takeIf { seconds: Long -> seconds >= 0 }
        ?.let(Duration::ofSeconds)
