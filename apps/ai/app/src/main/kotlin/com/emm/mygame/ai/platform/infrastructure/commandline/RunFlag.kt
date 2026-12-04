package com.emm.mygame.ai.platform.infrastructure.commandline

import com.emm.mygame.ai.contentreview.domain.ReasoningEffort

internal val reasoningEffortsByName: Map<String, ReasoningEffort> = mapOf(
    "low" to ReasoningEffort.Low,
    "medium" to ReasoningEffort.Medium,
    "high" to ReasoningEffort.High,
)

private const val MOST_REQUESTS: Long = 1_000
private const val MOST_TOKENS: Long = 300_000

internal enum class RunFlag(
    override val flag: String,
    override val expected: String,
    override val isWellFormed: (String) -> Boolean,
) : CommandFlag {
    Dataset("--dataset", "a path", String::isNotBlank),
    Prompt("--prompt", "a prompt id", String::isNotBlank),
    Model("--model", "a model id", String::isNotBlank),
    CapRequests(
        "--cap-requests",
        "a whole number from 1 to $MOST_REQUESTS",
        { value -> isWholeNumberWithin(value, 1, MOST_REQUESTS) },
    ),
    CapTokens(
        "--cap-tokens",
        "a whole number from 1 to $MOST_TOKENS",
        { value -> isWholeNumberWithin(value, 1, MOST_TOKENS) },
    ),
    Retries("--retries", RETRIES_EXPECTED, ::isRetryCount),
    MaxCompletionTokens(
        "--max-completion-tokens",
        "a whole number of at least 1",
        { value -> (value.toIntOrNull() ?: 0) >= 1 },
    ),
    ReasoningEffort("--reasoning-effort", "low, medium or high", { value -> value in reasoningEffortsByName }),
    Seed("--seed", "a whole number", { value -> value.toLongOrNull() != null }),
    Temperature("--temperature", "a finite number", ::isFiniteNumber),
    TopP("--top-p", "a finite number", ::isFiniteNumber),
}
