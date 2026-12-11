package com.emm.mygame.ai.run.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

data class RunHeader(
    val candidate: ModelId,
    val prompt: PromptId,
    val start: Instant,
    val dataset: DatasetId,
    val parameters: ModelParameters,
    val candidateCap: RequestsAndTokens,
    val candidateMost: RequestsAndTokens,
) {
    val day: LocalDate
        get() = LocalDate.ofInstant(start, ZoneOffset.UTC)
}
