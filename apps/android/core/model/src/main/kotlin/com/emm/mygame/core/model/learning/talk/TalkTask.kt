package com.emm.mygame.core.model.learning.talk

enum class TalkTask {
    DailyUpdate,
    Bug,
    Help,
    Change,
    Yourself,
    HardProblem,
}

fun taskAfter(lastFinished: TalkTask?): TalkTask {
    if (lastFinished == null) return TalkTask.entries.first()
    return TalkTask.entries[(lastFinished.ordinal + 1) % TalkTask.entries.size]
}
