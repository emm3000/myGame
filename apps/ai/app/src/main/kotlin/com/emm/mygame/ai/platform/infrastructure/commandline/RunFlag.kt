package com.emm.mygame.ai.platform.infrastructure.commandline

import com.emm.mygame.ai.contentreview.domain.ReasoningEffort
import java.nio.file.Path

internal val recordRoot: Path = Path.of("apps", "ai", "runs")

internal val reasoningEffortsByName: Map<String, ReasoningEffort> = mapOf(
    "low" to ReasoningEffort.Low,
    "medium" to ReasoningEffort.Medium,
    "high" to ReasoningEffort.High,
)

internal enum class RunFlag(val flag: String, val expected: String, val isWellFormed: (String) -> Boolean) {
    Dataset("--dataset", "a path", String::isNotBlank),
    Prompt("--prompt", "a prompt id", String::isNotBlank),
    Model("--model", "a model id", String::isNotBlank),
    CapRequests("--cap-requests", "a whole number of at least 1", { value -> isWholeNumberOfAtLeast(value, 1) }),
    CapTokens("--cap-tokens", "a whole number of at least 1", { value -> isWholeNumberOfAtLeast(value, 1) }),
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
    RecordTo("--record-to", "a directory ending in $recordRoot, which git ignores", ::isUnderRecordRoot),
}

private fun isWholeNumberOfAtLeast(value: String, least: Long): Boolean = (value.toLongOrNull() ?: least - 1) >= least

private fun isFiniteNumber(value: String): Boolean = value.toDoubleOrNull()?.isFinite() == true

private fun isUnderRecordRoot(value: String): Boolean =
    value.isNotBlank() && Path.of(value).toAbsolutePath().normalize().endsWith(recordRoot)
