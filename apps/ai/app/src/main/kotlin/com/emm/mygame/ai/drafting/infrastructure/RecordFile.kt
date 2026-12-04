package com.emm.mygame.ai.drafting.infrastructure

import com.emm.mygame.ai.contentreview.domain.PromptId
import com.emm.mygame.ai.run.domain.ModelId
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

private val startToTheSecond: DateTimeFormatter =
    DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC)

internal const val DRAFT_STEP: String = "draft"

internal fun recordFileNameOf(start: Instant, model: ModelId, prompt: PromptId): String =
    "${startToTheSecond.format(start)}-${model.value.replace('/', '_')}-${prompt.value}.jsonl"
