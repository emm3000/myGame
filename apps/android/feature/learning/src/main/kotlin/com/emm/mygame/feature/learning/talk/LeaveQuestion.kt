package com.emm.mygame.feature.learning.talk

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.emm.mygame.core.designsystem.control.MyGameTextLink
import com.emm.mygame.core.designsystem.frame.MyGameSunkenCard
import com.emm.mygame.core.designsystem.text.MyGameText
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import com.emm.mygame.core.ui.fixedCopyResource
import com.emm.mygame.core.ui.fixedLabel
import com.emm.mygame.feature.learning.R

@Composable
internal fun LeaveQuestion(onIntent: (TalkIntent) -> Unit, modifier: Modifier = Modifier) {
    MyGameSunkenCard(modifier = modifier.padding(horizontal = MyGameSpacing.step4)) {
        MyGameText(
            text = fixedCopyResource(R.string.talk_leave),
            style = MyGameTypography.body,
            color = MyGameTheme.colors.ink,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(MyGameSpacing.step8)) {
            MyGameTextLink(label = fixedLabel(R.string.talk_leave_yes), onClick = { onIntent(TalkIntent.LeaveTapped) })
            MyGameTextLink(label = fixedLabel(R.string.talk_leave_no), onClick = { onIntent(TalkIntent.StayTapped) })
        }
    }
}
