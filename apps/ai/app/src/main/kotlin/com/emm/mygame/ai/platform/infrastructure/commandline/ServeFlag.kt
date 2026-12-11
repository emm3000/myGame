package com.emm.mygame.ai.platform.infrastructure.commandline

import com.emm.mygame.ai.run.domain.ReasoningEffort

internal enum class ServeFlag(private val sameAsRun: RunFlag) : CommandFlag {
    Prompt(RunFlag.Prompt),
    Model(RunFlag.Model),
    CapRequests(RunFlag.CapRequests),
    CapTokens(RunFlag.CapTokens),
    MaxCompletionTokens(RunFlag.MaxCompletionTokens),
    ReasoningEffort(RunFlag.ReasoningEffort),
    Seed(RunFlag.Seed),
    Temperature(RunFlag.Temperature),
    TopP(RunFlag.TopP),
    ;

    override val flag: String
        get() = sameAsRun.flag

    override val expected: String
        get() = sameAsRun.expected

    override val isWellFormed: (String) -> Boolean
        get() = sameAsRun.isWellFormed
}
