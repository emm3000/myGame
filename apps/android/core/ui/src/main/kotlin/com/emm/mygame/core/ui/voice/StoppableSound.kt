package com.emm.mygame.core.ui.voice

import androidx.compose.runtime.Composable
import com.emm.mygame.core.designsystem.control.MyGameButtonSound
import com.emm.mygame.core.ui.R
import com.emm.mygame.core.ui.fixedLabel

@Composable
internal fun stoppableSound(isSounding: Boolean): MyGameButtonSound = MyGameButtonSound(
    label = fixedLabel(R.string.ui_voice_record_stop),
    isRunning = isSounding,
    mark = MyGameButtonSound.Mark.Sounding,
)
