package com.emm.mygame.ai.platform.infrastructure.commandline

import com.emm.mygame.ai.run.infrastructure.isCheckoutRecordRoot
import com.emm.mygame.ai.run.infrastructure.isFileInCheckoutRecordRoot
import com.emm.mygame.ai.run.infrastructure.recordRoot

private const val MOST_REQUESTS: Long = 30
private const val MOST_TOKENS: Long = 100_000

internal enum class JudgeFlag(
    override val flag: String,
    override val expected: String,
    override val isWellFormed: (String) -> Boolean,
) : CommandFlag {
    Rows("--rows", "a path", String::isNotBlank),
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
    RecordTo("--record-to", "the $recordRoot directory of a git checkout", ::isCheckoutRecordRoot),
    KeptTo("--kept-to", "a file in the $recordRoot directory of a git checkout", ::isFileInCheckoutRecordRoot),
}
