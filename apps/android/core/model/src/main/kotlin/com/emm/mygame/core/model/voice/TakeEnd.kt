package com.emm.mygame.core.model.voice

import kotlin.time.Duration

sealed interface TakeEnd {

    data class Kept(val length: Duration) : TakeEnd

    data object Cut : TakeEnd
}
