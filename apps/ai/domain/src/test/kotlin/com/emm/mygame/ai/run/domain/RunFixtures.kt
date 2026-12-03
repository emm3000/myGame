package com.emm.mygame.ai.run.domain

import java.time.LocalDate

val GPT_OSS_120B: ModelId = ModelId("openai/gpt-oss-120b")
val GPT_OSS_20B: ModelId = ModelId("openai/gpt-oss-20b")
val GEMINI_4_HYDROGEN: ModelId = ModelId("gemini-4-hydrogen")

val GROQ: Vendor = Vendor("Groq")

fun groqFreePlanRow(): ModelLimits = ModelLimits(
    vendor = GROQ,
    readOn = LocalDate.of(2026, 12, 2),
    perMinute = WindowLimits(requests = Limit.Of(30), tokens = Limit.Of(8_000)),
    perDay = WindowLimits(requests = Limit.Of(1_000), tokens = Limit.Of(200_000)),
    bytesPerToken = BytesPerToken.Unmeasured,
)

fun groqLimitTable(): LimitTable = LimitTable(
    models = mapOf(GPT_OSS_120B to groqFreePlanRow(), GPT_OSS_20B to groqFreePlanRow()),
)

fun call(model: ModelId, promptBytes: Int, maxOutputTokens: Int): ModelCall =
    ModelCall(model = model, prompt = PromptBytes(promptBytes), maxOutputTokens = maxOutputTokens)

fun calls(model: ModelId, promptBytes: List<Int>, maxOutputTokens: Int): List<ModelCall> =
    promptBytes.map { bytes -> call(model = model, promptBytes = bytes, maxOutputTokens = maxOutputTokens) }
