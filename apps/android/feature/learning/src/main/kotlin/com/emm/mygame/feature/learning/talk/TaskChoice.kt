package com.emm.mygame.feature.learning.talk

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.semantics
import com.emm.mygame.core.designsystem.control.MyGameChoiceLook
import com.emm.mygame.core.designsystem.control.MyGameChoiceRow
import com.emm.mygame.core.designsystem.control.MyGameTextLink
import com.emm.mygame.core.designsystem.theme.MyGameSpacing
import com.emm.mygame.core.model.learning.talk.TalkTask
import com.emm.mygame.core.ui.fixedCopyResource
import com.emm.mygame.core.ui.rememberRevealOnce
import com.emm.mygame.feature.learning.R

@Composable
internal fun TaskChoice(taking: TalkUiState.Taking, onIntent: (TalkIntent) -> Unit, modifier: Modifier = Modifier) {
    Column(verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step2), modifier = modifier) {
        SomethingElseLink(isOpen = taking.isPickingTask, onTap = { onIntent(TalkIntent.SomethingElseTapped) })
        if (taking.isPickingTask) {
            Tasks(open = taking.task, onPick = { task: TalkTask -> onIntent(TalkIntent.TaskTapped(task)) })
        }
    }
}

@Composable
private fun SomethingElseLink(isOpen: Boolean, onTap: () -> Unit) {
    val toggle: () -> Boolean = {
        onTap()
        true
    }
    MyGameTextLink(
        label = fixedCopyResource(R.string.talk_another),
        onClick = onTap,
        modifier = Modifier.semantics { if (isOpen) collapse(action = toggle) else expand(action = toggle) },
    )
}

@Composable
private fun Tasks(open: TalkTask, onPick: (TalkTask) -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(MyGameSpacing.step2),
        modifier = Modifier.bringIntoViewRequester(rememberRevealOnce(Unit)).selectableGroup(),
    ) {
        TalkTask.entries.forEach { task: TalkTask ->
            MyGameChoiceRow(
                label = fixedCopyResource(copyOf(task).title),
                isChosen = task == open,
                isEnabled = true,
                onClick = { onPick(task) },
                look = MyGameChoiceLook.Setting,
            )
        }
    }
}
