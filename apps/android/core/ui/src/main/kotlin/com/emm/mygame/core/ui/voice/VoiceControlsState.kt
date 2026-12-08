package com.emm.mygame.core.ui.voice

import kotlin.time.Duration

data class VoiceControlsState(
    val canListen: Boolean,
    val recorder: Recorder,
    val hasTake: Boolean,
    val sounding: Sounding?,
) {

    sealed interface Recorder {

        data object Ready : Recorder

        data object Asking : Recorder

        data class Recording(val left: Duration) : Recorder

        data object Denied : Recorder
    }

    sealed interface Sounding {

        data object Voice : Sounding

        data object Take : Sounding
    }
}
