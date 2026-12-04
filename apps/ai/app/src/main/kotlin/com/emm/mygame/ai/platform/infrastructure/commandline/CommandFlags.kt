package com.emm.mygame.ai.platform.infrastructure.commandline

import java.nio.file.Files
import java.nio.file.Path

internal val recordRoot: Path = Path.of("apps", "ai", "runs")

private const val MOST_RETRIES: Long = 10
internal const val RETRIES_EXPECTED: String = "a whole number from 0 to $MOST_RETRIES"

internal interface CommandFlag {
    val flag: String
    val expected: String
    val isWellFormed: (String) -> Boolean
}

internal sealed interface FlagsRead<F : CommandFlag> {
    data class Accepted<F : CommandFlag>(val values: Map<F, String>) : FlagsRead<F>

    data class Refused<F : CommandFlag>(val reason: String) : FlagsRead<F>
}

internal fun <F : CommandFlag> flagsRead(arguments: List<String>, flags: List<F>): FlagsRead<F> {
    val values: MutableMap<F, String> = mutableMapOf()
    for (pair: List<String> in arguments.chunked(2)) {
        val flag: F = flags.firstOrNull { flag: F -> flag.flag == pair.first() }
            ?: return FlagsRead.Refused("unknown flag ${pair.first()}")
        val refusal: String? = pairRefusalOf(pair, flag, values.keys)
        if (refusal != null) return FlagsRead.Refused(refusal)
        values[flag] = pair[1]
    }
    return checked(values, flags)
}

private fun <F : CommandFlag> pairRefusalOf(pair: List<String>, flag: F, given: Set<F>): String? = when {
    pair.size < 2 -> "${pair.first()} needs a value"
    flag in given -> "${pair.first()} given twice"
    else -> null
}

private fun <F : CommandFlag> checked(values: Map<F, String>, flags: List<F>): FlagsRead<F> {
    val missing: F? = flags.firstOrNull { flag: F -> flag !in values }
    if (missing != null) return FlagsRead.Refused("missing ${missing.flag}")
    val malformed: F? = flags.firstOrNull { flag: F -> !flag.isWellFormed(values.getValue(flag)) }
    if (malformed != null) return FlagsRead.Refused(malformedReason(malformed, values.getValue(malformed)))
    return FlagsRead.Accepted(values)
}

private fun malformedReason(flag: CommandFlag, value: String): String =
    "malformed ${flag.flag}: '$value', expected ${flag.expected}"

internal fun isWholeNumberWithin(value: String, least: Long, most: Long): Boolean =
    value.toLongOrNull()?.let { number: Long -> number in least..most } == true

internal fun isRetryCount(value: String): Boolean = isWholeNumberWithin(value, 0, MOST_RETRIES)

internal fun isFiniteNumber(value: String): Boolean = value.toDoubleOrNull()?.isFinite() == true

internal fun isCheckoutRecordRoot(value: String): Boolean {
    if (value.isBlank()) return false
    val directory: Path = Path.of(value).toAbsolutePath().normalize()
    val checkout: Path = directory.parent?.parent?.parent ?: return false
    return directory == checkout.resolve(recordRoot) && Files.exists(checkout.resolve(".git"))
}

internal fun isFileInCheckoutRecordRoot(value: String): Boolean {
    if (value.isBlank()) return false
    val directory: Path = Path.of(value).toAbsolutePath().normalize().parent ?: return false
    return isCheckoutRecordRoot(directory.toString())
}
