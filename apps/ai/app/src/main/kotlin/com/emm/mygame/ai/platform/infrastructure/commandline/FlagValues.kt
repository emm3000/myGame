package com.emm.mygame.ai.platform.infrastructure.commandline

internal class FlagValues private constructor(private val values: Map<Flag, String>) {
    fun of(flag: Flag): String = values.getValue(flag)

    companion object {
        fun read(arguments: List<String>, flags: List<Flag>): Read<FlagValues> {
            val values: MutableMap<Flag, String> = mutableMapOf()
            for (pair: List<String> in arguments.chunked(2)) {
                val flag: Flag = flags.firstOrNull { flag: Flag -> flag.name == pair.first() }
                    ?: return Read.Refused("unknown flag ${pair.first()}")
                val refusal: String? = pairRefusalOf(pair, flag, values.keys)
                if (refusal != null) return Read.Refused(refusal)
                values[flag] = pair[1]
            }
            return checked(values, flags)
        }

        private fun checked(values: Map<Flag, String>, flags: List<Flag>): Read<FlagValues> {
            val missing: Flag? = flags.firstOrNull { flag: Flag -> flag !in values }
            if (missing != null) return Read.Refused("missing ${missing.name}")
            val malformed: Flag? = flags.firstOrNull { flag: Flag -> !flag.isWellFormed(values.getValue(flag)) }
            if (malformed != null) return Read.Refused(malformedReason(malformed, values.getValue(malformed)))
            return Read.Accepted(FlagValues(values))
        }
    }
}

private fun pairRefusalOf(pair: List<String>, flag: Flag, given: Set<Flag>): String? = when {
    pair.size < 2 -> "${pair.first()} needs a value"
    flag in given -> "${pair.first()} given twice"
    else -> null
}

private fun malformedReason(flag: Flag, value: String): String =
    "malformed ${flag.name}: '$value', expected ${flag.expected}"
