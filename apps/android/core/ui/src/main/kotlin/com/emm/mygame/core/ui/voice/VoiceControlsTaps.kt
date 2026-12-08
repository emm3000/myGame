package com.emm.mygame.core.ui.voice

import androidx.compose.runtime.Immutable

@Immutable
data class VoiceControlsTaps(
    val onListen: () -> Unit,
    val onRecord: () -> Unit,
    val onStop: () -> Unit,
    val onTakePlay: () -> Unit,
    val onRecordSettingsOpen: () -> Unit,
)
