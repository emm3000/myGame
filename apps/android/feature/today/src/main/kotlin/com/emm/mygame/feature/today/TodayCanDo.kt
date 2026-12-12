package com.emm.mygame.feature.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.mygame.core.designsystem.control.MyGameGoOutlinedButton
import com.emm.mygame.core.designsystem.control.MyGameInlineAlert
import com.emm.mygame.core.designsystem.frame.MyGameSunkenCard
import com.emm.mygame.core.designsystem.text.MyGameLabel
import com.emm.mygame.core.designsystem.text.MyGameSectionTitle
import com.emm.mygame.core.designsystem.text.MyGameText
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.designsystem.theme.MyGameTheme
import com.emm.mygame.core.designsystem.theme.MyGameTypography
import com.emm.mygame.core.model.town.building.TownBuildingKind
import com.emm.mygame.core.projection.town.building.NextLevelLine
import com.emm.mygame.core.projection.town.building.StartStatus
import com.emm.mygame.core.ui.PlayerCopy
import com.emm.mygame.core.ui.chromeResource
import com.emm.mygame.core.ui.fixedLabel
import com.emm.mygame.core.ui.rememberPlayerCopy

@Composable
internal fun TodayCanDo(
    town: TodayUiState.TownRows?,
    onIntent: (TodayIntent) -> Unit,
    placement: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step4), modifier = modifier) {
        if (town != null && town.canDo.isNotEmpty()) CanDoRows(town = town, onIntent = onIntent)
        placement()
    }
}

@Composable
private fun CanDoRows(town: TodayUiState.TownRows, onIntent: (TodayIntent) -> Unit, modifier: Modifier = Modifier) {
    Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step4), modifier = modifier) {
        MyGameSectionTitle(label = chromeResource(R.string.today_can_do_now))
        town.canDo.forEach { row: TodayUiState.CanDo ->
            NextLevelRow(
                building = row.building,
                next = row.next,
                reason = null,
                build = town.build,
                onIntent = onIntent,
            )
        }
    }
}

@Composable
internal fun TodayLocked(
    town: TodayUiState.TownRows,
    onIntent: (TodayIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val copy: PlayerCopy = rememberPlayerCopy()
    Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step4), modifier = modifier) {
        MyGameSectionTitle(label = fixedLabel(copy.fixedCopy(R.string.today_locked)))
        town.locked.forEach { row: TodayUiState.Locked ->
            NextLevelRow(
                building = row.building,
                next = row.next,
                reason = copy.blockLineOf(row.block),
                build = town.build,
                onIntent = onIntent,
            )
        }
    }
}

@Composable
private fun NextLevelRow(
    building: TownBuildingKind,
    next: NextLevelLine,
    reason: MyGameLabel?,
    build: StartStatus,
    onIntent: (TodayIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val copy: PlayerCopy = rememberPlayerCopy()
    MyGameSunkenCard(modifier = modifier) {
        MyGameText(
            label = copy.nextLevelTitleOf(building, next),
            style = MyGameTypography.body,
            color = MyGameTheme.colors.ink,
        )
        MyGameGoOutlinedButton(
            label = copy.buildLabelOf(next),
            isBusy = build == StartStatus.Waiting(building),
            busyDescription = copy.chrome(R.string.today_waiting),
            onClick = { onIntent(TodayIntent.BuildTapped(building)) },
            blockedReason = reason,
        )
        copy.buildRefusalOf(build, building)?.let { refusal: String -> MyGameInlineAlert(message = refusal) }
    }
}
