package com.emm.mygame.feature.learning.call

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.emm.mygame.core.designsystem.text.MyGameText
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import com.emm.mygame.core.model.learning.call.CallRefusal
import com.emm.mygame.core.projection.FinishClock
import com.emm.mygame.core.projection.finishClockOf
import com.emm.mygame.core.ui.PlayerCopy
import com.emm.mygame.core.ui.rememberPlayerCopy
import com.emm.mygame.feature.learning.R
import java.time.ZoneId
import kotlin.time.Duration
import kotlin.time.Instant

@Composable
internal fun CallRefusalLine(refusal: CallRefusal, serverNow: () -> Instant?, modifier: Modifier = Modifier) {
    val copy: PlayerCopy = rememberPlayerCopy()
    val refusedAt: Instant? = remember(refusal) { serverNow() }
    MyGameText(
        text = when (refusal) {
            CallRefusal.TooFewPhrases -> copy.fixedCopy(R.string.call_too_few_phrases)
            is CallRefusal.BudgetSpent -> copy.budgetSpentLineOf(refusal.nextAt, refusedAt)
        },
        style = MyGameTypography.gloss,
        color = MyGameTheme.colors.ink,
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}

private fun PlayerCopy.budgetSpentLineOf(nextAt: Instant, refusedAt: Instant?): String {
    val remaining: Duration = if (refusedAt == null) Duration.ZERO else nextAt - refusedAt
    val opens: FinishClock = finishClockOf(nextAt, remaining, ZoneId.systemDefault())
    return fixedCopy {
        text(
            R.string.call_budget_spent,
            "day" to if (opens.day == FinishClock.Day.Tomorrow) "tomorrow" else "other",
            "hour" to hourKeyOf(opens.at),
            "time" to timeOf(opens.at),
        )
    }
}
