package com.emm.mygame.ai.platform.infrastructure.commandline

import com.emm.mygame.ai.contentreview.domain.ReasoningEffort

internal val reasoningEffortsByName: Map<String, ReasoningEffort> = mapOf(
    "low" to ReasoningEffort.Low,
    "medium" to ReasoningEffort.Medium,
    "high" to ReasoningEffort.High,
)

internal enum class RunFlag(
    override val flag: String,
    override val expected: String,
    override val isWellFormed: (String) -> Boolean,
) : CommandFlag {
    Dataset("--dataset", "a path", String::isNotBlank),
    Prompt("--prompt", "a prompt id", String::isNotBlank),
    Model("--model", "a model id", String::isNotBlank),
    CapRequests("--cap-requests", "a whole number of at least 1", ::isPositiveWholeNumber),
    CapTokens("--cap-tokens", "a whole number of at least 1", ::isPositiveWholeNumber),
    Retries("--retries", "a whole number of at least 0", { value -> (value.toIntOrNull() ?: -1) >= 0 }),
    MaxCompletionTokens(
        "--max-completion-tokens",
        "a whole number of at least 1",
        { value -> (value.toIntOrNull() ?: 0) >= 1 },
    ),
    ReasoningEffort("--reasoning-effort", "low, medium or high", { value -> value in reasoningEffortsByName }),
    Seed("--seed", "a whole number", { value -> value.toLongOrNull() != null }),
    Temperature("--temperature", "a finite number", ::isFiniteNumber),
    TopP("--top-p", "a finite number", ::isFiniteNumber),
    RecordTo("--record-to", "the $recordRoot directory of a git checkout, which git ignores", ::isCheckoutRecordRoot),
}

private fun isPositiveWholeNumber(value: String): Boolean = isWholeNumberWithin(value, 1, Long.MAX_VALUE)
