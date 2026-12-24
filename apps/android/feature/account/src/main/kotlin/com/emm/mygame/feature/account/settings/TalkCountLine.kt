package com.emm.mygame.feature.account.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.mygame.core.designsystem.text.MyGameText
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import com.emm.mygame.core.model.learning.talk.TalkPeriod
import com.emm.mygame.core.ui.CopyReader
import com.emm.mygame.core.ui.rememberPlayerCopy
import com.emm.mygame.feature.account.R
import java.time.LocalDate

@Composable
internal fun TalkCountLine(period: TalkPeriod, modifier: Modifier = Modifier) {
    MyGameText(
        text = rememberPlayerCopy().fixedCopy { talksIn(period) },
        style = MyGameTypography.body,
        color = MyGameTheme.colors.ink,
        modifier = modifier,
    )
}

private fun CopyReader.talksIn(period: TalkPeriod): String {
    val start: Pair<String, Any> = "start" to nameOf(period.firstDay)
    val end: Pair<String, Any> = "end" to nameOf(period.lastDay)
    val lastFinishedOn: LocalDate = period.lastFinishedOn ?: return text(R.string.settings_talks_none, start, end)
    return text(
        R.string.settings_talks,
        start,
        end,
        "count" to period.finishedOn.size.toString(),
        "day" to nameOf(lastFinishedOn),
    )
}

private fun CopyReader.nameOf(day: LocalDate): String = dayOf(day.atStartOfDay())
