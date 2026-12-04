package com.emm.mygame.ai.drafting.infrastructure

import com.emm.mygame.ai.drafting.domain.ThinkingLevel

internal val thinkingLevelsByName: Map<String, ThinkingLevel> = mapOf(
    "low" to ThinkingLevel.Low,
    "medium" to ThinkingLevel.Medium,
    "high" to ThinkingLevel.High,
)

internal val namesByThinkingLevel: Map<ThinkingLevel, String> =
    thinkingLevelsByName.entries.associate { (name: String, level: ThinkingLevel) -> level to name }
