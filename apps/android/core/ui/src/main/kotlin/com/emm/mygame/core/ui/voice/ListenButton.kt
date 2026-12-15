package com.emm.mygame.core.ui.voice

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.mygame.core.designsystem.control.MyGameOutlinedButton
import com.emm.mygame.core.designsystem.text.MyGameLabel
import com.emm.mygame.core.ui.R
import com.emm.mygame.core.ui.fixedLabel

@Composable
fun ListenButton(
    canListen: Boolean,
    isSounding: Boolean,
    busyDescription: MyGameLabel,
    onListen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    MyGameOutlinedButton(
        label = fixedLabel(R.string.ui_voice_listen),
        isBusy = false,
        busyDescription = busyDescription,
        onClick = onListen,
        modifier = modifier,
        blockedReason = if (canListen) null else fixedLabel(R.string.ui_voice_listen_blocked),
        sound = stoppableSound(isSounding = isSounding),
    )
}
