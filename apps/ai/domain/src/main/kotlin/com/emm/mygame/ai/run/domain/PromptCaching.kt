package com.emm.mygame.ai.run.domain

enum class PromptCaching(val inputMultiplierNumerator: Long, val inputMultiplierDenominator: Long) {
    NONE(1, 1),
    FIVE_MINUTE_WRITE(5, 4),
    ONE_HOUR_WRITE(2, 1),
}
