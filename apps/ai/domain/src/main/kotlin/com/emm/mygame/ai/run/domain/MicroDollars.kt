package com.emm.mygame.ai.run.domain

@JvmInline
value class MicroDollars(val value: Long) {
    init {
        require(value >= 0) { "An amount of micro-dollars is never negative: $value" }
    }

    fun plusOrNull(other: MicroDollars): MicroDollars? =
        if (value > Long.MAX_VALUE - other.value) null else MicroDollars(value + other.value)

    fun timesOrNull(count: Long): MicroDollars? =
        if (count > 0 && value > Long.MAX_VALUE / count) null else MicroDollars(value * count)

    operator fun compareTo(other: MicroDollars): Int = value.compareTo(other.value)
}
