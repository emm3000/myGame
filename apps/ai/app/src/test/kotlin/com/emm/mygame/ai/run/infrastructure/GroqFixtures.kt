package com.emm.mygame.ai.run.infrastructure

import com.emm.mygame.ai.run.domain.BytesPerToken
import com.emm.mygame.ai.run.domain.Limit
import com.emm.mygame.ai.run.domain.LimitTable
import com.emm.mygame.ai.run.domain.ModelId
import com.emm.mygame.ai.run.domain.ModelLimits
import com.emm.mygame.ai.run.domain.RunFailure.AnswerOffSchema.RefusedGeneration
import com.emm.mygame.ai.run.domain.Vendor
import com.emm.mygame.ai.run.domain.WindowLimits

val GPT_OSS_120B: ModelId = ModelId("openai/gpt-oss-120b")

val GPT_OSS_20B: ModelId = ModelId("openai/gpt-oss-20b")

val GROQ_FREE_PLAN_LIMITS: Map<String, String> =
    mapOf("x-ratelimit-limit-requests" to "1000", "x-ratelimit-limit-tokens" to "8000")

fun groqFreePlanRow(): ModelLimits = ModelLimits(
    vendor = Vendor("Groq"),
    perMinute = WindowLimits(requests = Limit.Of(30), tokens = Limit.Of(8_000)),
    perDay = WindowLimits(requests = Limit.Of(1_000), tokens = Limit.Of(200_000)),
    bytesPerToken = BytesPerToken.Unmeasured,
)

fun groqLimitTable(): LimitTable = LimitTable(models = mapOf(GPT_OSS_120B to groqFreePlanRow()))

fun completionNaming(model: String, content: String): String = """
    {
      "id": "chatcmpl-0f6c",
      "object": "chat.completion",
      "created": 1764720000,
      "model": "$model",
      "system_fingerprint": "fp_2d8e3a71c4",
      "choices": [
        {
          "index": 0,
          "message": { "role": "assistant", "content": "$content" },
          "finish_reason": "stop"
        }
      ],
      "usage": {
        "prompt_tokens": 812,
        "completion_tokens": 214,
        "total_tokens": 1026,
        "completion_tokens_details": { "reasoning_tokens": 180 }
      }
    }
""".trimIndent()

fun groqError(code: String): String = """
    {
      "error": {
        "message": "The model is not available.",
        "type": "invalid_request_error",
        "code": "$code"
      }
    }
""".trimIndent()

val GROQ_FAILED_GENERATION: String = """
    {
      "error": {
        "message": "Failed to generate JSON. Please adjust your prompt. See 'failed_generation' for more details.",
        "type": "invalid_request_error",
        "code": "json_validate_failed",
        "failed_generation": "{\"kind\": \"corrected\", \"correction\": \"I need two tick"
      }
    }
""".trimIndent()

val GROQ_REFUSED_GENERATION: RefusedGeneration = RefusedGeneration(
    errorCode = "json_validate_failed",
    errorMessage = "Failed to generate JSON. Please adjust your prompt. See 'failed_generation' for more details.",
    failedGeneration = """{"kind": "corrected", "correction": "I need two tick""",
)

val GROQ_ERROR_WITHOUT_CODE: String = """
    {
      "error": {
        "message": "The request is not valid.",
        "type": "invalid_request_error"
      }
    }
""".trimIndent()

fun reply(status: Int, headers: Map<String, String>, body: String): StubReply =
    StubReply(status = status, headers = headers, body = body, heldUntil = null)
