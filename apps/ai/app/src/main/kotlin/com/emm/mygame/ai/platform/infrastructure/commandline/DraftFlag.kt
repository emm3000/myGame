package com.emm.mygame.ai.platform.infrastructure.commandline

import com.emm.mygame.ai.drafting.infrastructure.thinkingLevelsByName
import java.nio.file.Path

private const val MOST_REQUESTS: Long = 10
private const val MOST_TOKENS: Long = 300_000
private const val MOST_OUTPUT_TOKENS: Long = 10_000

internal enum class DraftFlag(
    override val flag: String,
    override val expected: String,
    override val isWellFormed: (String) -> Boolean,
) : CommandFlag {
    Briefs("--briefs", "a path", String::isNotBlank),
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
    Retries("--retries", "a whole number of at least 0", { value -> (value.toIntOrNull() ?: -1) >= 0 }),
    MaxOutputTokens(
        "--max-output-tokens",
        "a whole number from 1 to $MOST_OUTPUT_TOKENS",
        { value -> isWholeNumberWithin(value, 1, MOST_OUTPUT_TOKENS) },
    ),
    ThinkingLevel("--thinking-level", "low, medium or high", { value -> value in thinkingLevelsByName }),
    Seed("--seed", "a whole number", { value -> value.toLongOrNull() != null }),
    Temperature("--temperature", "a finite number", ::isFiniteNumber),
    TopP("--top-p", "a finite number", ::isFiniteNumber),
    RecordTo("--record-to", "the $recordRoot directory of a git checkout, which git ignores", ::isCheckoutRecordRoot),
    DraftsTo("--drafts-to", "a file in the $recordRoot directory of a git checkout", ::isFileInCheckoutRecordRoot),
}

private fun isFileInCheckoutRecordRoot(value: String): Boolean {
    if (value.isBlank()) return false
    val directory: Path = Path.of(value).toAbsolutePath().normalize().parent ?: return false
    return isCheckoutRecordRoot(directory.toString())
}
