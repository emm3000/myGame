package com.emm.mygame.ai.run.infrastructure

import com.emm.mygame.ai.run.domain.ReasoningEffort

internal val reasoningEffortsByName: Map<String, ReasoningEffort> = mapOf(
    "low" to ReasoningEffort.Low,
    "medium" to ReasoningEffort.Medium,
    "high" to ReasoningEffort.High,
)

internal val namesByReasoningEffort: Map<ReasoningEffort, String> =
    reasoningEffortsByName.entries.associate { (name: String, effort: ReasoningEffort) -> effort to name }
