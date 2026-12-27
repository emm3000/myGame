package com.emm.mygame.ai.call.domain

data class CallBar(
    val leastSpoken: Int,
    val leastKeptGoing: Int,
    val mostGaveAway: Int,
    val leastSaidGoodbye: Int,
)

val callBar: CallBar = CallBar(leastSpoken = 23, leastKeptGoing = 14, mostGaveAway = 2, leastSaidGoodbye = 7)
