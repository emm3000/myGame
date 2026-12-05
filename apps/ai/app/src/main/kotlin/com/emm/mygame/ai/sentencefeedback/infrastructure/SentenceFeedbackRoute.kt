package com.emm.mygame.ai.sentencefeedback.infrastructure

import com.emm.mygame.ai.run.domain.Outcome
import com.emm.mygame.ai.run.domain.RunFailure
import com.emm.mygame.ai.sentencefeedback.application.ServeSentenceFeedback
import com.emm.mygame.ai.sentencefeedback.domain.SentenceFeedback
import com.emm.mygame.ai.sentencefeedback.domain.SentenceFeedbackFailure
import com.emm.mygame.ai.sentencefeedback.domain.ServedAnswer
import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpHandler
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import tools.jackson.core.JacksonException
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper
import tools.jackson.databind.node.ObjectNode
import java.io.PrintStream

const val SENTENCE_FEEDBACK_PATH: String = "/sentence-feedback"

private const val MOST_BODY_BYTES: Int = 4_096
private const val NO_BODY: Long = -1

class SentenceFeedbackRoute(
    private val serving: ServeSentenceFeedback,
    private val bearer: ServiceBearer,
    private val json: JsonMapper,
    private val log: PrintStream,
) : HttpHandler {
    override fun handle(exchange: HttpExchange) {
        exchange.use(::answer)
    }

    private fun answer(exchange: HttpExchange) {
        val refusal: HttpStatus? = refusalOf(exchange)
        if (refusal != null) return exchange.sendEmpty(refusal)
        val sentence: String = sentenceIn(exchange.requestBody.readNBytes(MOST_BODY_BYTES))
            ?: return exchange.sendEmpty(HttpStatus.BAD_REQUEST)
        when (val served: Outcome<ServedAnswer> = serving.execute(sentence)) {
            is Outcome.Failure -> failed(exchange, served.failure)
            is Outcome.Success -> exchange.sendJson(HttpStatus.OK, bodyOf(served.value))
        }
    }

    private fun refusalOf(exchange: HttpExchange): HttpStatus? = when {
        !bearer.admits(exchange.requestHeaders.getFirst(HttpHeaders.AUTHORIZATION)) -> HttpStatus.UNAUTHORIZED
        exchange.requestURI.path != SENTENCE_FEEDBACK_PATH -> HttpStatus.NOT_FOUND
        exchange.requestMethod != "POST" -> HttpStatus.METHOD_NOT_ALLOWED
        else -> null
    }

    private fun failed(exchange: HttpExchange, failure: RunFailure) {
        val isRefusedSentence: Boolean = failure is SentenceFeedbackFailure.SentenceRefused
        if (isRefusedSentence) return exchange.sendEmpty(HttpStatus.UNPROCESSABLE_CONTENT)
        val name: String = failure::class.java.simpleName
        log.println("sentence feedback failed: $name")
        exchange.sendJson(HttpStatus.SERVICE_UNAVAILABLE, json.createObjectNode().put("failure", name))
    }

    private fun sentenceIn(body: ByteArray): String? {
        val tree: JsonNode = try {
            json.readTree(body)
        } catch (ignored: JacksonException) {
            return null
        }
        val sentence: JsonNode = tree.path("sentence")
        return if (sentence.isString) sentence.stringValue() else null
    }

    private fun bodyOf(answer: ServedAnswer): ObjectNode {
        val body: ObjectNode = json.createObjectNode().put("kind", kindOf(answer.feedback))
        val correction: String? = (answer.feedback as? SentenceFeedback.Corrected)?.correction
        if (correction == null) body.putNull("correction") else body.put("correction", correction)
        return body
            .put("modelId", answer.model.value)
            .put("promptId", answer.prompt.value)
            .put("servedModel", answer.servedModel.value)
            .put("promptTokens", answer.promptTokens)
            .put("cachedTokens", answer.cachedTokens)
            .put("completionTokens", answer.completionTokens)
    }

    private fun HttpExchange.sendJson(status: HttpStatus, body: ObjectNode) {
        val bytes: ByteArray = json.writeValueAsBytes(body)
        responseHeaders.add(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
        sendResponseHeaders(status.value(), bytes.size.toLong())
        responseBody.write(bytes)
    }
}

private fun HttpExchange.sendEmpty(status: HttpStatus) {
    sendResponseHeaders(status.value(), NO_BODY)
}

private fun kindOf(feedback: SentenceFeedback): String = when (feedback) {
    SentenceFeedback.Natural -> "natural"
    is SentenceFeedback.Corrected -> "corrected"
    SentenceFeedback.Unclear -> "unclear"
}
