package com.emm.mygame.feature.learning.talk

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.mygame.core.designsystem.control.MyGameTextLink
import com.emm.mygame.core.model.voice.KeptTalk
import com.emm.mygame.core.ui.rememberPlayerCopy
import com.emm.mygame.feature.learning.R
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.time.toJavaInstant

@Composable
internal fun LastTalkLink(last: KeptTalk, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val finishedAt: LocalDateTime =
        LocalDateTime.ofInstant(last.finishedAt.toJavaInstant(), ZoneId.systemDefault())
    MyGameTextLink(
        label = rememberPlayerCopy().fixedCopy { text(R.string.talk_kept_open, "day" to dayOf(finishedAt)) },
        onClick = onOpen,
        modifier = modifier,
    )
}
