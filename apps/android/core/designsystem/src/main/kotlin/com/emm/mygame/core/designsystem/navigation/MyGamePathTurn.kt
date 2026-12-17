package com.emm.mygame.core.designsystem.navigation

internal const val PATH_NODE_SHARE: Float = 0.82f

enum class MyGamePathTurn(internal val shareOfRoom: Float) {
    Start(shareOfRoom = 0f),
    Middle(shareOfRoom = 0.5f),
    End(shareOfRoom = 1f),
}

private val turns: List<MyGamePathTurn> =
    listOf(MyGamePathTurn.Start, MyGamePathTurn.Middle, MyGamePathTurn.End, MyGamePathTurn.Middle)

fun pathTurnOf(index: Int): MyGamePathTurn = turns[index % turns.size]
