package com.emm.mygame.core.model.town

fun readAnswerOf(result: TownReadResult): ReadAnswer<TownSnapshot> = when (result) {
    is TownReadResult.Read -> ReadAnswer.Read(result.town)
    TownReadResult.NoTown -> ReadAnswer.Ended
    TownReadResult.Unreachable -> ReadAnswer.Unreachable
}
