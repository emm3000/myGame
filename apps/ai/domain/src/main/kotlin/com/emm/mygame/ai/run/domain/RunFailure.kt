package com.emm.mygame.ai.run.domain

sealed interface RunFailure {
    data class ModelNotPriced(val model: ModelId) : RunFailure

    data class OverCap(val mostItCanSpend: MicroDollars, val cap: MicroDollars) : RunFailure

    data object SpendOverflows : RunFailure

    data class CapReached(val most: MicroDollars, val left: MicroDollars) : RunFailure

    data class BilledAboveReservation(val reserved: MicroDollars, val billed: MicroDollars) : RunFailure

    data object ReservationAlreadySettled : RunFailure
}
