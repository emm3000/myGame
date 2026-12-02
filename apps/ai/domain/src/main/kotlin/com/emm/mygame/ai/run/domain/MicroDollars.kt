package com.emm.mygame.ai.run.domain

@JvmInline
value class MicroDollars(val value: Long) {
    init {
        require(value >= 0) { "An amount of micro-dollars is never negative: $value" }
    }

    operator fun plus(other: MicroDollars): MicroDollars = MicroDollars(value + other.value)

    operator fun times(count: Int): MicroDollars = MicroDollars(value * count)

    operator fun compareTo(other: MicroDollars): Int = value.compareTo(other.value)
}
